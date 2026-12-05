# Sistema de Avaliação Multicritério (AHP-TOPSIS): domínio, dados e ViewModels — Plano de Implementação

> **Para agentes:** SUB-SKILL OBRIGATÓRIA: use superpowers:subagent-driven-development (recomendado) ou superpowers:executing-plans para executar este plano task a task. Os passos usam checkbox (`- [ ]`).

**Objetivo:** Sobre o projeto Android já existente (`GuilhermeCone/sistema-avaliacao-multicriterio`), implementar, com testes, os motores `AhpEngine`/`TopsisEngine`, a abstração testável da camada de dados e os três ViewModels (`CategoryViewModel`, `ProductDetailViewModel`, `DecisionViewModel`).

**Arquitetura:** MVVM em 4 camadas (UI → ViewModel → Domínio/Engines ∥ Dados). Os modelos e repositórios Firestore **já existem** em `data/` e são reaproveitados. O domínio é Kotlin puro (sem `android.*`/`androidx.*`/`com.google.firebase.*`) e roda em testes JVM. Os ViewModels dependem de uma interface (`DecisionDataSource`), nunca do Firestore direto, e expõem `StateFlow<UiState<T>>`.

**Tech Stack:** Kotlin 2.2, AGP 9.3, Jetpack Compose + Material 3 (já configurados), Firebase BoM 35 + Firestore, Coroutines/StateFlow, JUnit4 + `kotlinx-coroutines-test` + Turbine (a adicionar).

**Spec:** `docs/ProjetoDisciplina_PDM20262v2.md` (enunciado), `docs/ProjetoDisciplina_PDM20262_AHP+TOPSIS.md` (fórmulas, simulação 5×8, referência Kotlin), `docs/latex/main.tex` (relatório Fase 1: RF01–RF10, arquitetura, ViewModels, navegação, protótipo §10) e imagens `docs/latex/*.png`. Onde o relatório e o código divergem, **vale o código** (ver "Estado do repositório").

**Fora de escopo (plano seguinte):** telas Compose, tema roxo/Inter, `NavHost`/Navigation Compose, Splash, testes de tela isolada (`createComposeRule`), relatório/vídeo da Fase 2. Os testes **E2E** do fluxo principal estão descritos na Task 10, mas só podem ser executados depois que a UI do plano seguinte existir.

## Estado do repositório (o que já existe — não recriar)

- Pacote/`applicationId`: `br.ufu.sistemaavaliacao`; `minSdk 24`, Java 11, AGP 9.3.3, Kotlin 2.2.10, Compose BOM 2026.02.01.
- `data/model`: `Categoria(id, nome, descricao)`, `Criterio(id, nome, descricao, tipo: String "BENEFICIO"|"CUSTO", unidade, ordem, categoriaId)`, `Produto(id, nome, modelo, fabricante, resumoSpecs, imagemUrl, categoriaId, valores: Map<String, Double>)`, `CategoryData(categoria, criterios, produtos)`.
- `data/remote`: `FirestoreProvider` (cache persistente), `FirestoreSeeder` (popula 2 categorias, 10 critérios, **12 produtos: 6 notebooks e 6 smartphones**), `FirestoreTest` (sem uso).
- `data/repository`: `DecisionRepository` (`carregarCategorias`, `carregarDadosCategoria`, `carregarProdutoPorId`, todos `Result<…>`), `CategoriaRepository`, `CriterioRepository` (ordena por `ordem`), `ProdutoRepository`.
- Firestore **plano**, em 3 coleções: `categorias`, `criterios` (filtro `categoriaId`), `produtos` (filtro `categoriaId`). (O `main.tex` §7 descreve documentos embutidos: está desatualizado.)
- **Armadilha de chaves:** os ids reais dos critérios são `nb_c1…nb_c5`/`sp_c1…sp_c5`, mas `Produto.valores` usa as chaves `"C1"…"C5"` = `"C" + criterio.ordem`. Toda ligação valor↔critério passa por `"C$ordem"`.
- Dados reais do seeder diferem do enunciado: Notebooks têm Bateria em **Wh** e **Qualidade da Tela** (nota 1–10) no C5; Smartphones têm bateria em **mAh**; há 6 produtos por categoria, e o usuário **escolhe ≥ 2** para comparar (tela "Escolha as opções").
- `MainActivity` tem código temporário de validação do Firestore (logs `FIREBASE_VALIDACAO`); `app/google-services.json` **não** é versionado e o plugin `google-services` está aplicado incondicionalmente (sem o arquivo o build falha).
- Diretório `data/` está como `Data/` no disco (pacote `data`): corrigir na Task 1.

## Global Constraints

- Kotlin + Jetpack Compose (Material 3); MVVM em 4 camadas: UI, ViewModel, Domínio/Engines, Dados.
- Pacote base `br.ufu.sistemaavaliacao`. Nomes de classe do domínio/ViewModel como nos diagramas (`AhpEngine`, `TopsisEngine`, `DecisionViewModel`, `CategoryViewModel`, `ProductDetailViewModel`, `DecisionResult`); membros, parâmetros e modelos em **português**, como o código existente. Textos de usuário em português.
- Pacotes novos: `domain/` (engines e utilitários puros), `viewmodel/` (ViewModels e `UiState`). Domínio pode importar `data.model.*` (classes simples), nunca Android/Firebase.
- Matriz de comparação: `a_ii = 1`, `a_ji = 1/a_ij`, tolerância `1e-6`; escala de Saaty 1–9 e recíprocos.
- Pesos AHP pela **média geométrica das linhas**, normalizada. `λmax = (1/n)·Σ((A·w)_i/w_i)`, `CI = (λmax − n)/(n − 1)`, `RC = CI/RI`; RI (n=1..10) = `0, 0, 0.58, 0.90, 1.12, 1.24, 1.32, 1.41, 1.45, 1.49`; `n > 10` ⇒ erro.
- **RC ≤ 0,10 é bloqueante:** RC > 0,10 ⇒ o ViewModel não calcula ranking (`Error`).
- TOPSIS: `r_ij = x_ij/√Σx_kj²`; `v_ij = r_ij·w_j`; Benefício: A+ = max, A− = min; Custo: invertido; `CCi = d−/(d+ + d−)`; ranking decrescente por CCi. O resultado expõe também as matrizes normalizada/ponderada e A+/A− (tela "Ver detalhes da análise").
- Estados: `Idle`, `Success`, `Error` (+ `Loading`, adição deliberada). Cálculos e IO fora da Main Thread (dispatcher injetado).
- ≥ 2 produtos selecionados para avaliar; mínimo de 2 categorias (Notebooks, Smartphones); base remota = Firestore.
- Splash sem ViewModel. `DecisionViewModel` é o único elo entre telas e engines; é descartado em "Nova avaliação".
- Git: o trabalho é entregue em 4 PRs (ver "Divisão em PRs"), com um commit por task dentro de cada PR. Nunca commitar `google-services.json`.
- **Documentação junto com o código:** cada PR atualiza o `README.md`/`AGENTS.md` ("Estado atual") no mesmo PR, para a documentação não ficar defasada em relação à `main`.
- **Testes junto com o código** (ver `AGENTS.md`): cada task entrega seus testes no mesmo commit; teste primeiro (ver falhar), depois implementação. Antes de cada commit rode a **suíte completa** (`./gradlew testDebugUnitTest`), não só os testes da task, para pegar regressão em tasks anteriores. Nunca remover ou ignorar teste para passar.

## Estratégia de testes

| Task | Testes unitários criados (JVM, `app/src/test/`) | Ferramentas |
|---|---|---|
| 1 | `InfraTestesTest` (smoke: `runTest` e Turbine resolvem e rodam) | JUnit4, `kotlinx-coroutines-test`, Turbine |
| 2 | `AhpEngineTest` (simulação 8×8, consistência, bordas) | JUnit4 |
| 3 | `MatrizComparacaoTest` | JUnit4 |
| 4 | `TopsisEngineTest`, `RankingBuilderTest` (simulação 5×8, custo/benefício, divisão por zero) | JUnit4 |
| 5 | `MatrizDecisaoTest` (+ helpers `TestData`, `FakeDecisionDataSource`) | JUnit4 |
| 6 | `CategoryViewModelTest` | Turbine, `MainDispatcherRule` |
| 7 | `ProductDetailViewModelTest` | Turbine, `MainDispatcherRule` |
| 8 | `DecisionViewModelAhpTest` | Turbine, `MainDispatcherRule` |
| 9 | `DecisionViewModelTopsisTest`, `DecisionFlowIntegrationTest` (motores reais) | Turbine, `MainDispatcherRule` |
| 10 | Suíte completa + **E2E do fluxo principal** (`app/src/androidTest/`, depende da UI) | `ui-test-junit4`, `navigation-testing`, emulador |

Pirâmide: a maior parte dos testes roda na JVM (Tasks 2–9); os E2E são poucos e cobrem só o fluxo principal e os bloqueios de regra de negócio. Dados remotos nunca são usados nos testes: sempre `FakeDecisionDataSource`.

## Divisão em PRs

| PR | Tasks | Conteúdo | Depende de | Documentação no PR |
|---|---|---|---|---|
| 1 | 1 | Infra de build e testes, rename `Data/` → `data/` | n/a | `README.md` (build, `google-services.json`, testes) e `AGENTS.md` |
| 2 | 2 + 3 + 4 | Domínio: `AhpEngine`, `MatrizComparacao`, `TopsisEngine`, `RankingBuilder`, `TipoCriterio` | PR 1 | `AGENTS.md` "Estado atual" (motores prontos) |
| 3 | 5 + 6 + 7 | Dados e ViewModels simples: `DecisionDataSource`, `MatrizDecisao`, helpers de teste, `UiState`, `CategoryViewModel`, `ProductDetailViewModel` | PR 1 | `AGENTS.md` "Estado atual" (dados e VMs simples) |
| 4 | 8 + 9 + 10 | `DecisionViewModel` completo, integração e verificação final | PRs 2 e 3 | `README.md` (estrutura de pacotes) e `AGENTS.md` (estado final) |

- PRs 2 e 3 são independentes e podem ser feitos em paralelo depois do PR 1 (pacotes diferentes; só a seção "Estado atual" do `AGENTS.md` pode dar conflito pequeno).
- PR 1 é pequeno e deve entrar logo, porque o rename `Data/` → `data/` conflita com qualquer trabalho em `data/`.
- Um commit por task dentro de cada PR, para revisar commit a commit. As Tasks 8 e 9 editam o mesmo arquivo (`DecisionViewModel.kt`); se o PR 4 ficar pesado, separar em dois PRs sequenciais (8, depois 9 + 10).
- A Task 7 é de baixa prioridade: se o prazo apertar, é a primeira a sair do PR 3.

## Review Focus

1. **Matriz inconsistente (RC > 0,10)** chegando ao `processar()` — `Error`, jamais ranking (Task 9).
2. **Colunas zeradas / alternativas idênticas / 1 alternativa** no TOPSIS — sem `NaN`/`Infinity` (Task 4).
3. **Dado malformado no Firestore:** produto sem `"C$ordem"` de algum critério, `tipo` desconhecido, lista de critérios vazia — `Error` amigável, não crash (Tasks 5, 8).
4. **Entrada inválida:** julgamento fora de Saaty ou na diagonal; valor `NaN`/negativo/infinito; menos de 2 produtos selecionados (Tasks 3, 8, 9).
5. **Firestore indisponível** e retry posterior: `Error` e depois `Success` (Tasks 6, 8).

## Estrutura de arquivos (novos, salvo indicação)

```
gradle/libs.versions.toml · app/build.gradle.kts · build.gradle.kts            # modificar (Task 1)
app/src/main/java/br/ufu/sistemaavaliacao/
  domain/TipoCriterio.kt · domain/MatrizDecisao.kt
  domain/ahp/{AhpEngine,MatrizComparacao}.kt
  domain/topsis/{TopsisEngine,RankingBuilder}.kt
  data/repository/{DecisionDataSource.kt (novo), DecisionRepository.kt (modificar)}
  data/model/CriterioExt.kt
  viewmodel/{UiState,CategoryViewModel,ProductDetailViewModel,DecisionViewModel}.kt
app/src/test/java/br/ufu/sistemaavaliacao/   # espelha os pacotes; + FakeDecisionDataSource.kt, MainDispatcherRule.kt, TestData.kt
```

---

### Task 1: Preparar build e dependências de teste

**Files:**
- Modify: `app/build.gradle.kts`, `build.gradle.kts`, `gradle/libs.versions.toml`
- Rename: `app/src/main/java/br/ufu/sistemaavaliacao/Data` → `data` (via `git mv`, em dois passos por ser troca só de caixa)
- Create: `local.properties` (não versionado)

**Interfaces:** Produces: `./gradlew testDebugUnitTest` roda sem `google-services.json`; libs de teste disponíveis (`kotlinx-coroutines-test`, `turbine`) e `androidx.lifecycle:lifecycle-viewmodel-ktx`.

- [ ] **Step 1:** Criar `local.properties` com `sdk.dir=/home/henrique/Android/Sdk` (ajustar por máquina).
- [ ] **Step 2: Rodar a linha de base.** Run: `./gradlew testDebugUnitTest`. Expected: FAIL por falta de `google-services.json` (confirma o problema).
- [ ] **Step 3: Tornar o plugin condicional.** Em `app/build.gradle.kts`, trocar `id("com.google.gms.google-services")` por `if (file("google-services.json").exists()) { apply(plugin = "com.google.gms.google-services") }` (o plugin segue declarado em `build.gradle.kts` com `apply false`). Sem o arquivo, o app compila e testes JVM rodam; o Firestore só funciona com o arquivo.
- [ ] **Step 4: Adicionar dependências** (catalog em `libs.versions.toml`): `testImplementation` de `org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2` (mesma versão do `play-services` já usado), `app.cash.turbine:turbine:1.2.1`; `implementation` de `androidx.lifecycle:lifecycle-viewmodel-ktx` com a versão `lifecycleRuntimeKtx` já no catalog; opcionalmente `lifecycle-viewmodel-compose` (usado só no plano de UI).
- [ ] **Step 5: Renomear `Data/` → `data/`:** `git mv .../Data .../data_tmp && git mv .../data_tmp .../data`.
- [ ] **Step 6: Teste de infraestrutura.** Criar `app/src/test/.../InfraTestesTest.kt` com um teste que usa `runTest` (`kotlinx-coroutines-test`) e `flowOf(1).test { assertEquals(1, awaitItem()); awaitComplete() }` (Turbine). Serve para provar que as libs de teste resolvem e rodam antes das Tasks 2–9. Pode ser apagado depois que `CategoryViewModelTest` (Task 6) cobrir o mesmo.
- [ ] **Step 7: Dependências de E2E (para a Task 10).** Em `androidTest`, adicionar `androidx.navigation:navigation-testing` ao catalog (versão alinhada à do Navigation Compose do plano de UI). `ui-test-junit4` e `ui-test-manifest` já existem.
- [ ] **Step 8: Verificar.** Run: `./gradlew testDebugUnitTest assembleDebug`. Expected: `BUILD SUCCESSFUL` (o `ExampleUnitTest` e o `InfraTestesTest` passam).
- [ ] **Step 9: Documentação (PR 1).** `README.md`: como compilar, onde colocar `google-services.json` (não versionado) e como rodar `./gradlew testDebugUnitTest`. `AGENTS.md`: registrar em "Estado atual" que o build funciona sem `google-services.json` e que a pasta agora é `data/`.
- [ ] **Step 10: Commit**

```bash
git add -A && git commit -m "chore: build sem google-services.json, libs de teste e pasta data/"
```

---

### Task 2: `AhpEngine`

**Files:**
- Create: `domain/ahp/AhpEngine.kt`
- Test: `app/src/test/java/br/ufu/sistemaavaliacao/domain/ahp/AhpEngineTest.kt`

**Interfaces:** Produces:

```kotlin
data class ResultadoAhp(val pesos: List<Double>, val lambdaMax: Double, val ci: Double,
                        val ri: Double, val rc: Double, val consistente: Boolean)
object AhpEngine {
    const val LIMITE_RC = 0.10
    val TABELA_RI: Map<Int, Double>
    fun ehConsistente(rc: Double): Boolean        // rc <= LIMITE_RC
    /** IllegalArgumentException: não quadrada, diagonal ≠ 1, entrada ≤ 0, não recíproca (tol 1e-6) ou n ∉ 1..10. */
    fun calcular(matriz: Array<DoubleArray>): ResultadoAhp
}
```

- [ ] **Step 1: Testes** (tol `1e-4` salvo indicação). Matriz 8×8 da simulação, **ordem Preço, Desempenho, RAM, Armazenamento, Bateria, Tela, Peso, Suporte**, linhas idênticas às de `main()` no documento de referência:
  - `simulacao 8x8 pesos`: `[0.1317, 0.2974, 0.1960, 0.1165, 0.0683, 0.1068, 0.0424, 0.0409]` (ordem da matriz; a tabela do documento está ordenada por peso), soma = 1.0 (±1e-9).
  - `simulacao 8x8 consistencia`: `lambdaMax=8.1467`, `ci=0.0210`, `ri=1.41`, `rc=0.0149`, `consistente=true`.
  - `igual importancia 5x5` (todos 1): pesos `0.2` cada, `lambdaMax=5.0`, `rc=0.0`.
  - `3x3 perfeitamente consistente` `[[1,2,4],[1/2,1,2],[1/4,1/2,1]]` → `rc` ≈ 0 (±1e-9).
  - `5x5 inconsistente`: `a01=9, a12=9, a02=1/9, a03=5, a04=3, a13=1/5, a14=7, a23=3, a24=1/3, a34=5` (recíprocos preenchidos) → `rc ≈ 1.63` (±0.01), `consistente=false`.
  - `limite do RC`: `ehConsistente(0.10)==true`, `ehConsistente(0.1000001)==false`.
  - `n=1 e n=2 retornam rc 0` (RI = 0, sem divisão por zero).
  - `rejeita` (cada uma `IllegalArgumentException`): não quadrada, não recíproca, diagonal ≠ 1, entrada negativa, `n = 11`.
- [ ] **Step 2: Rodar e ver falhar.** `./gradlew testDebugUnitTest --tests "*AhpEngineTest"` → FAIL (classe inexistente).
- [ ] **Step 3: Implementar** `AhpEngine.calcular` seguindo `calcularAHP` do documento de referência (média geométrica → normaliza → `A·w` → `λmax` → CI → RC); `ci = 0` se `n == 1`; `rc = 0` se `RI == 0`.
- [ ] **Step 4: Rodar e ver passar** → PASS.
- [ ] **Step 5: Commit** — `git add app/src && git commit -m "feat(domain): AhpEngine"`.

---

### Task 3: `MatrizComparacao` (julgamentos de Saaty)

**Files:**
- Create: `domain/ahp/MatrizComparacao.kt`
- Test: `.../domain/ahp/MatrizComparacaoTest.kt`

**Interfaces:** Produces:

```kotlin
object MatrizComparacao {
    val VALORES_SAATY: List<Double>      // 1/9..1/2, 1, 2..9
    fun igualImportancia(n: Int): Array<DoubleArray>   // todos 1.0
    /** Cópia com a_ij = valor e a_ji = 1/valor. IllegalArgumentException: i == j, índice fora do intervalo, valor ∉ VALORES_SAATY (tol 1e-9). */
    fun comJulgamento(matriz: Array<DoubleArray>, i: Int, j: Int, valor: Double): Array<DoubleArray>
}
```

- [ ] **Step 1: Testes:** `igualImportancia(3) e toda 1.0`; `comJulgamento define o reciproco` (`(0,1,5.0)` → `[0][1]==5.0`, `[1][0]==0.2`); `aceita 1/3 vindo da UI` (`0.3333333333`); `nao altera a matriz original`; `rejeita diagonal`, `rejeita 10.0`, `rejeita 0.0`, `rejeita NaN`, `rejeita indice 5 em 3x3`.
- [ ] **Step 2: Rodar e ver falhar** (`--tests "*MatrizComparacaoTest"`).
- [ ] **Step 3: Implementar** `MatrizComparacao`.
- [ ] **Step 4: Rodar e ver passar.**
- [ ] **Step 5: Commit** — `git commit -m "feat(domain): MatrizComparacao com escala de Saaty"`.

---

### Task 4: `TopsisEngine` e `RankingBuilder`

**Files:**
- Create: `domain/TipoCriterio.kt`, `domain/topsis/TopsisEngine.kt`, `domain/topsis/RankingBuilder.kt`
- Test: `.../domain/topsis/TopsisEngineTest.kt`, `.../domain/topsis/RankingBuilderTest.kt`

**Interfaces:** Consumes: `Produto` (`data.model`). Produces:

```kotlin
enum class TipoCriterio { BENEFICIO, CUSTO;
    companion object { fun de(texto: String): TipoCriterio }   // case-insensitive; IllegalArgumentException se desconhecido
}
data class ResultadoTopsis(val matrizNormalizada: List<List<Double>>, val matrizPonderada: List<List<Double>>,
    val idealPositivo: List<Double>, val idealNegativo: List<Double>,
    val distanciaPositiva: List<Double>, val distanciaNegativa: List<Double>, val proximidade: List<Double>)
object TopsisEngine {
    /** matriz m×n; pesos.size == tipos.size == n; IllegalArgumentException se vazia ou tamanhos incompatíveis. */
    fun calcular(matriz: Array<DoubleArray>, pesos: List<Double>, tipos: List<TipoCriterio>): ResultadoTopsis
}
data class DecisionResult(val produto: Produto, val distanciaIdeal: Double, val distanciaAntiIdeal: Double,
                          val coeficienteProximidade: Double, val posicao: Int)
object RankingBuilder {
    /** Ordem decrescente de CCi (empate: ordem original); posicao começa em 1. */
    fun montar(produtos: List<Produto>, resultado: ResultadoTopsis): List<DecisionResult>
}
```

- [ ] **Step 1: Testes do `TopsisEngine`** (tol `1e-4`). Simulação 5×8 (produtos A..E; `CUSTO` em Preço e Peso, resto `BENEFICIO`; pesos da Task 2):
  - `simulacao distancias`: `distanciaPositiva = [0.0884, 0.1419, 0.0266, 0.0972, 0.0878]`, `distanciaNegativa = [0.0607, 0.0264, 0.1418, 0.0506, 0.0680]`.
  - `simulacao proximidade`: `[0.4068, 0.1570, 0.8419, 0.3423, 0.4365]`.
  - `custo inverte ideais`: 2 alternativas, 1 critério `CUSTO`, valores `[10, 20]`, pesos `[1.0]` → proximidade `[1.0, 0.0]`; com `BENEFICIO` → `[0.0, 1.0]`.
  - `expoe intermediarios`: `matrizPonderada` e `idealPositivo` têm formato m×n e n; para a simulação `idealPositivo[1] ≈ ` maior valor ponderado de Desempenho (produto C).
  - `coluna zerada nao gera NaN`, `alternativas identicas dao proximidade 0 sem NaN`, `uma alternativa → proximidade [0.0]` (todos `isFinite()`).
  - `rejeita` matriz vazia, pesos ≠ n, tipos ≠ n, linhas de tamanhos diferentes.
  - `TipoCriterio.de("beneficio") == BENEFICIO`, `de("CUSTO") == CUSTO`, `de("XYZ")` lança.
- [ ] **Step 2: Testes do `RankingBuilder`:** com o resultado da simulação a ordem é `C, E, A, D, B` com `posicao = 1..5`; `empate mantem ordem original`; `numero de produtos ≠ tamanho do resultado` lança `IllegalArgumentException`.
- [ ] **Step 3: Rodar e ver falhar.** `./gradlew testDebugUnitTest --tests "*domain.topsis*"` → FAIL.
- [ ] **Step 4: Implementar** espelhando `calcularTOPSIS` do documento de referência, devolvendo também as matrizes/ideais. Guardas: norma da coluna 0 ⇒ coluna normalizada 0; `d+ + d− == 0` ⇒ CCi = 0.0. `RankingBuilder` usa `sortedByDescending` (estável).
- [ ] **Step 5: Rodar e ver passar.**
- [ ] **Step 6: Documentação (último task do PR 2).** `AGENTS.md`, seção "Estado atual": motores `AhpEngine` e `TopsisEngine` (e `MatrizComparacao`, `RankingBuilder`) prontos e testados.
- [ ] **Step 7: Commit** — `git commit -m "feat(domain): TopsisEngine, RankingBuilder e TipoCriterio"`.

---

### Task 5: Fronteira de dados testável e `MatrizDecisao`

**Files:**
- Create: `data/repository/DecisionDataSource.kt`, `data/model/CriterioExt.kt`, `domain/MatrizDecisao.kt`, `app/src/test/.../TestData.kt`, `app/src/test/.../FakeDecisionDataSource.kt`
- Modify: `data/repository/DecisionRepository.kt`
- Test: `.../domain/MatrizDecisaoTest.kt`

**Interfaces:** Consumes: modelos de `data.model`. Produces:

```kotlin
interface DecisionDataSource {
    suspend fun carregarCategorias(): Result<List<Categoria>>
    suspend fun carregarDadosCategoria(categoriaId: String): Result<CategoryData>
    suspend fun carregarProdutoPorId(produtoId: String): Result<Produto>
}
// DecisionRepository passa a implementar DecisionDataSource (override nas 3 funções) e usa `private val database by lazy { FirestoreProvider.database }`.

fun Criterio.chaveValor(): String          // "C$ordem"  (extensão: NÃO adicionar propriedade à data class, o Firestore serializaria getters)

object MatrizDecisao {
    /** produtoId → criterioId → valor, lendo produto.valores["C$ordem"]. IllegalArgumentException se faltar valor, NaN ou negativo, ou criterios vazio. */
    fun valoresIniciais(criterios: List<Criterio>, produtos: List<Produto>): Map<String, Map<String, Double>>
    /** Matriz m×n na ordem de `produtos` × `criterios` (criterios já ordenados por `ordem`). */
    fun montar(criterios: List<Criterio>, produtos: List<Produto>, valores: Map<String, Map<String, Double>>): Array<DoubleArray>
}
```

Helpers de teste: `TestData.notebooks: CategoryData` = os 6 notebooks e 5 critérios **exatamente como em `FirestoreSeeder`** (ids `nb_c1..`, chaves `"C1".."C5"`); `TestData.smartphones` idem; `FakeDecisionDataSource(categorias: Result<…>, dados: Map<String, Result<CategoryData>>)` com contador de chamadas.

- [ ] **Step 1: Testes do `MatrizDecisao`:**
  - `valoresIniciais mapeia C-ordem para o id do criterio` (notebook IdeaPad 1: `["nb_c1"] == 4575.0`, `["nb_c2"] == 2692.80`).
  - `montar segue ordem de produtos x criterios` (linha do Zenbook = `[9247.0, 12149.19, 72.0, 1.20, 9.5]`).
  - `montar usa valores editados` (alterar `nb_c1` de um produto → refletido).
  - `valoresIniciais rejeita produto sem a chave C3`, `rejeita NaN`, `rejeita negativo`, `rejeita criterios vazios` (`IllegalArgumentException`).
  - `chaveValor` de um critério com `ordem = 3` é `"C3"`.
- [ ] **Step 2: Rodar e ver falhar.** `--tests "*MatrizDecisaoTest"` → FAIL.
- [ ] **Step 3: Implementar** os itens acima e fazer `DecisionRepository` implementar `DecisionDataSource` sem alterar o comportamento.
- [ ] **Step 4: Rodar e ver passar**, e `./gradlew assembleDebug` (garante que `MainActivity` continua compilando com `DecisionRepository()`).
- [ ] **Step 5: Commit** — `git commit -m "feat(data): DecisionDataSource, chaveValor e MatrizDecisao"`.

---

### Task 6: `UiState` e `CategoryViewModel`

**Files:**
- Create: `viewmodel/UiState.kt`, `viewmodel/CategoryViewModel.kt`, `app/src/test/.../MainDispatcherRule.kt`
- Test: `.../viewmodel/CategoryViewModelTest.kt`

**Interfaces:** Consumes: `DecisionDataSource`, `FakeDecisionDataSource`, `TestData`. Produces:

```kotlin
sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val dados: T) : UiState<T>
    data class Error(val mensagem: String) : UiState<Nothing>
}
class MainDispatcherRule(val dispatcher: TestDispatcher = StandardTestDispatcher()) : TestWatcher()  // setMain/resetMain

class CategoryViewModel(private val fonte: DecisionDataSource) : ViewModel() {
    val categorias: StateFlow<UiState<List<Categoria>>>        // inicial Idle
    val consulta: StateFlow<String>                            // inicial ""
    val categoriasFiltradas: StateFlow<List<Categoria>>        // Success filtrado por consulta (case-insensitive, em nome ou descricao); lista vazia nos demais estados
    val categoriaSelecionada: StateFlow<UiState<CategoryData>> // inicial Idle
    fun carregarCategorias()                                   // Loading → Success | Error
    fun buscar(texto: String)
    fun selecionarCategoria(id: String)                        // Loading → Success | Error
}
```

- [ ] **Step 1: Testes** (Turbine + `MainDispatcherRule`):
  - `estado inicial e Idle`.
  - `carregarCategorias emite Loading e depois Success com 2 categorias` (ids `notebooks`, `smartphones`).
  - `carregarCategorias emite Error quando a fonte falha` com mensagem não vazia.
  - `retry apos erro funciona` (fake falha 1ª vez, ok na 2ª): `Error → Loading → Success`.
  - `buscar filtra por nome sem diferenciar maiusculas` (`"NOTE"` → só Notebooks), `buscar com texto vazio devolve todas`, `buscar sem resultado devolve lista vazia`.
  - `selecionarCategoria emite Success com 6 produtos e 5 criterios`; `id desconhecido emite Error`.
- [ ] **Step 2: Rodar e ver falhar.** `--tests "*CategoryViewModelTest"` → FAIL.
- [ ] **Step 3: Implementar** `UiState`, `MainDispatcherRule` (em `src/test`) e `CategoryViewModel` (`viewModelScope.launch`; `categoriasFiltradas` com `combine(...).stateIn`).
- [ ] **Step 4: Rodar e ver passar.**
- [ ] **Step 5: Commit** — `git commit -m "feat(viewmodel): UiState e CategoryViewModel"`.

---

### Task 7: `ProductDetailViewModel`

**Files:**
- Create: `viewmodel/ProductDetailViewModel.kt`
- Test: `.../viewmodel/ProductDetailViewModelTest.kt`

> Nota: o protótipo do relatório (§10) não tem tela "Detalhes do produto", mas o ViewModel está nos diagramas e no enunciado. Task pequena e de baixa prioridade; pode ser feita por último.

**Interfaces:** Consumes: `UiState`, `MainDispatcherRule`, `DecisionDataSource`. Produces:

```kotlin
data class DetalheProduto(val produto: Produto, val criterios: List<Criterio>)
class ProductDetailViewModel(private val fonte: DecisionDataSource) : ViewModel() {
    val detalhe: StateFlow<UiState<DetalheProduto>>             // inicial Idle
    fun carregar(categoriaId: String, produtoId: String)        // Loading → Success | Error
}
```

- [ ] **Step 1: Testes:** `estado inicial e Idle`; `carregar emite Success com o produto e os criterios da categoria`; `produto inexistente emite Error`; `categoria inexistente emite Error`; `falha da fonte emite Error`.
- [ ] **Step 2: Rodar e ver falhar.** `--tests "*ProductDetailViewModelTest"` → FAIL.
- [ ] **Step 3: Implementar** (usa `carregarDadosCategoria` e procura o produto em `produtos`).
- [ ] **Step 4: Rodar e ver passar.**
- [ ] **Step 5: Documentação (último task do PR 3).** `AGENTS.md`, seção "Estado atual": `DecisionDataSource`, `MatrizDecisao`, `UiState`, `CategoryViewModel` e `ProductDetailViewModel` prontos. Se o PR 2 já tiver sido mergeado, reconciliar a seção para listar também os motores (conflito esperado e pequeno).
- [ ] **Step 6: Commit** — `git commit -m "feat(viewmodel): ProductDetailViewModel"`.

---

### Task 8: `DecisionViewModel` — sessão, seleção de produtos e etapa AHP

**Files:**
- Create: `viewmodel/DecisionViewModel.kt`
- Test: `.../viewmodel/DecisionViewModelAhpTest.kt`

**Interfaces:** Consumes: `AhpEngine`, `MatrizComparacao` (Tasks 2–3), `MatrizDecisao`, `TipoCriterio` (Tasks 4–5), `UiState`, `MainDispatcherRule`. Produces (a Task 9 estende a mesma classe):

```kotlin
data class SessaoDecisao(
    val categoria: Categoria,
    val criterios: List<Criterio>,                 // ordenados por `ordem`
    val produtosDisponiveis: List<Produto>,
    val idsSelecionados: Set<String>,              // inicia com todos
    val julgamentos: List<List<Double>>,           // n×n de Saaty
    val ahp: ResultadoAhp,                         // recalculado a cada julgamento
    val valores: Map<String, Map<String, Double>>, // produtoId → criterioId → valor (editável)
    val indiceCriterio: Int,                       // 0 = "Critério 1 de n"
) {
    val produtosSelecionados: List<Produto>        // mantém a ordem de produtosDisponiveis
    val podeComecarAvaliacao: Boolean              // idsSelecionados.size >= 2
    val podeAvancarDaMatriz: Boolean               // ahp.consistente
}

class DecisionViewModel(
    private val fonte: DecisionDataSource,
    private val dispatcherPadrao: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {
    val sessao: StateFlow<UiState<SessaoDecisao>>  // inicial Idle
    val mensagens: SharedFlow<String>              // erros de entrada não fatais; MutableSharedFlow(extraBufferCapacity = 8)
    fun iniciarSessao(categoriaId: String)         // Loading → Success (igual importância, valores do seeder) | Error
    fun alternarProduto(produtoId: String)         // marca/desmarca; id inexistente → mensagem
    fun definirJulgamento(i: Int, j: Int, valor: Double)   // a_ij/a_ji + recálculo; inválido → mensagem, sessão intacta
    fun redefinirJulgamentos()
}
```

- [ ] **Step 1: Testes** (`MainDispatcherRule`; fake com `TestData.notebooks`):
  - `iniciarSessao emite Loading e depois Success com 6 produtos selecionados, matriz de igual importancia e rc 0`.
  - `iniciarSessao expoe valores do seeder` (`valores["nb_ideapad_1"]["nb_c2"] == 2692.80`).
  - `iniciarSessao com categoria inexistente emite Error`; `com falha da fonte emite Error`; **`com produto sem valor de criterio emite Error`** (fake com `valores` sem `"C3"`); `com tipo de criterio desconhecido emite Error`.
  - `definirJulgamento atualiza o reciproco e recalcula o ahp` (`(0,1,3.0)` → `julgamentos[1][0] ≈ 1/3`, pesos somam 1).
  - `matriz de igual importancia permite avancar` (`podeAvancarDaMatriz`).
  - **`julgamentos inconsistentes bloqueiam o avanco`:** aplicar os 10 julgamentos da matriz inconsistente 5×5 da Task 2 ⇒ `ahp.rc > 0.10` e `podeAvancarDaMatriz == false`.
  - `definirJulgamento na diagonal, fora de Saaty ou com indice invalido emite mensagem e nao altera a sessao`.
  - `definirJulgamento antes de iniciarSessao emite mensagem sem lancar`.
  - `redefinirJulgamentos volta a igual importancia`.
  - `alternarProduto desmarca e marca`; `desmarcar ate sobrar 1 deixa podeComecarAvaliacao falso`; `alternarProduto com id inexistente emite mensagem`.
- [ ] **Step 2: Rodar e ver falhar.** `--tests "*DecisionViewModelAhpTest"` → FAIL.
- [ ] **Step 3: Implementar** a parte AHP/seleção. Validar na entrada: critérios não vazios, `TipoCriterio.de(tipo)` e `MatrizDecisao.valoresIniciais` (qualquer `IllegalArgumentException` → `Error` com mensagem amigável). Recalcular `AhpEngine` de forma síncrona em `definirJulgamento` (≤ 5×5); capturar `IllegalArgumentException` e emitir em `mensagens`.
- [ ] **Step 4: Rodar e ver passar.**
- [ ] **Step 5: Commit** — `git commit -m "feat(viewmodel): DecisionViewModel — sessão, seleção e etapa AHP com bloqueio por RC"`.

---

### Task 9: `DecisionViewModel` — avaliação, processamento TOPSIS e reinício

**Files:**
- Modify: `viewmodel/DecisionViewModel.kt`
- Test: `.../viewmodel/DecisionViewModelTopsisTest.kt`, `.../viewmodel/DecisionFlowIntegrationTest.kt`

**Interfaces:** Consumes: tudo da Task 8; `TopsisEngine`, `RankingBuilder`, `DecisionResult`, `TipoCriterio` (Task 4). Produces:

```kotlin
data class ResultadoDecisao(
    val ranking: List<DecisionResult>,
    val ahp: ResultadoAhp,
    val topsis: ResultadoTopsis,          // matrizes, A+/A−, distâncias (tela "Ver detalhes da análise")
    val criterios: List<Criterio>,
    val produtos: List<Produto>,          // só os selecionados, na ordem das linhas de `topsis`
)
// adicionados a DecisionViewModel
val resultado: StateFlow<UiState<ResultadoDecisao>>        // inicial Idle
fun definirValor(produtoId: String, criterioId: String, valor: Double)  // finito e ≥ 0; senão mensagem, sessão intacta
fun proximoCriterio()                                      // limita a n−1
fun criterioAnterior()                                     // limita a 0
fun processar()    // exige sessão Success, ≥ 2 selecionados e ahp.consistente; roda em dispatcherPadrao: Loading → Success | Error
fun novaAvaliacao()   // sessao e resultado voltam a Idle
```

- [ ] **Step 1: Testes unitários** (`DecisionViewModelTopsisTest`):
  - `definirValor altera o valor e a sessao reflete`; `rejeita NaN, infinito e negativo` (mensagem, valor antigo mantido); `produto ou criterio desconhecido emite mensagem`.
  - `proximoCriterio e criterioAnterior respeitam os limites 0 e n-1`.
  - `processar antes de iniciarSessao emite Error sem lancar`.
  - **`processar com julgamentos inconsistentes emite Error e nunca Success`** (mensagem cita RC > 0,10).
  - `processar com menos de 2 produtos selecionados emite Error`.
  - `processar consistente emite Loading e depois Success`: ranking com `posicao` 1..6, `coeficienteProximidade` decrescente e em [0,1], `produtos.size == 6`, `topsis.matrizPonderada` 6×5.
  - `processar considera apenas os produtos selecionados` (desmarcar 2 ⇒ ranking com 4).
  - `processar usa valores editados` (elevar o desempenho do último colocado muda o 1º lugar, com pesos que favoreçam C1).
  - `processar roda em dispatcherPadrao` (com `StandardTestDispatcher` injetado, antes de `advanceUntilIdle()` o estado ainda é `Loading`).
  - `processar duas vezes gera o mesmo ranking`.
  - `novaAvaliacao volta sessao e resultado para Idle` e uma nova `iniciarSessao` recomeça com igual importância e valores do seeder.
- [ ] **Step 2: Teste de integração** (`DecisionFlowIntegrationTest`, engines reais, `TestData.notebooks`, igual importância ⇒ pesos 0,2): `iniciarSessao("notebooks")` → `processar()` ⇒ ordem dos produtos `nb_ideapad_slim_3i, nb_macbook_air_m5, nb_zenbook_s14, nb_aspire_5, nb_vivobook_go_15, nb_ideapad_1`, com proximidades `[0.5577, 0.5432, 0.5125, 0.4725, 0.4648, 0.4296]` (tol `1e-4`; valores recalculados fora do app com numpy), `idealPositivo ≈ [0.1446, 0.0272, 0.1117, 0.0640, 0.1239]`.
- [ ] **Step 3: Rodar e ver falhar.** `--tests "*DecisionViewModelTopsisTest" --tests "*DecisionFlowIntegrationTest"` → FAIL.
- [ ] **Step 4: Implementar.** `processar()`: `viewModelScope.launch { resultado.value = Loading; val r = withContext(dispatcherPadrao) { MatrizDecisao.montar → AhpEngine/pesos da sessão → TopsisEngine.calcular(matriz, ahp.pesos, criterios.map { TipoCriterio.de(it.tipo) }) → RankingBuilder.montar }; resultado.value = Success(r) }` com `try/catch` (relançar `CancellationException`) → `Error`. Checar `ahp.consistente` **antes** de qualquer cálculo.
- [ ] **Step 5: Rodar e ver passar.**
- [ ] **Step 6: Commit** — `git commit -m "feat(viewmodel): DecisionViewModel — avaliação, TOPSIS e nova avaliação"`.

---

### Task 10: Verificação final e documentação

**Files:** Modify: `README.md`, `AGENTS.md` (seção "Estado atual"); Create (depende da UI): `app/src/androidTest/java/br/ufu/sistemaavaliacao/e2e/{FluxoPrincipalE2ETest,BloqueiosE2ETest}.kt`, `.../e2e/E2ETestSupport.kt`

- [ ] **Step 1: Suíte completa.** Run: `./gradlew clean testDebugUnitTest assembleDebug`. Expected: `BUILD SUCCESSFUL`, 0 falhas.
- [ ] **Step 1b: Cobertura dos testes unitários.** Conferir contra a tabela "Estratégia de testes" que cada classe de `domain/` e `viewmodel/` tem sua classe de teste; classe sem teste bloqueia a conclusão da task.
- [ ] **Step 2: Pureza do domínio.** Run: `grep -rnE "import (android|androidx|com\.google\.firebase)" app/src/main/java/br/ufu/sistemaavaliacao/domain`. Expected: sem saída.
- [x] **Step 3: Conferência manual com Firebase** (CONCLUÍDO em 05/12/2026: app rodado em emulador com `app/google-services.json`; logs `FIREBASE_VALIDACAO` mostram Notebooks e Smartphones com 5 critérios e 6 produtos cada): rodar o app e confirmar nos logs `FIREBASE_VALIDACAO` as 2 categorias e 6 produtos cada.
- [ ] **Step 3b: Testes E2E do fluxo principal** (PENDENTE: ainda não existem UI nem NavHost, e a `MainActivity` não aceita `DecisionDataSource` injetado) (**pré-requisito:** UI e `NavHost` do plano seguinte prontos, e `MainActivity`/`NavHost` aceitando um `DecisionDataSource` injetado, para os testes usarem `FakeDecisionDataSource(TestData.notebooks)` em vez do Firestore). Em `app/src/androidTest/.../e2e/`, usando `createAndroidComposeRule<MainActivity>()`, `onNodeWithText`/`onNodeWithTag` e `waitUntil` para o Splash de 2 s. Dados determinísticos: `TestData.notebooks` (igual importância ⇒ ranking esperado da Task 9). Cenários:
  1. **`fluxoCompletoAteORanking`** (`FluxoPrincipalE2ETest`): Splash → Categorias → toca "Notebooks" → mantém os 6 produtos selecionados → Matriz AHP (igual importância, RC 0, "Avançar" habilitado) → Avaliação "Critério 1 de 5" até "Critério 5 de 5" → Resumo (pesos, matriz de decisão e RC visíveis) → Ranking. Verifica: 1º colocado é `nb_ideapad_slim_3i` com destaque (cartão/troféu) e afinidade ≈ 55,8 % (CCi × 100); 6 itens em ordem decrescente.
  2. **`menosDeDoisProdutosBloqueiaAvaliacao`** (`BloqueiosE2ETest`): na seleção, desmarca até restar 1 produto ⇒ botão de avançar desabilitado; marca outro ⇒ habilitado.
  3. **`matrizInconsistenteBloqueiaAvanco`** (`BloqueiosE2ETest`): na matriz AHP aplica os 10 julgamentos inconsistentes da Task 2 ⇒ alerta de RC > 0,10 visível e "Avançar" desabilitado; reajusta para igual importância ⇒ alerta some e habilita.
  4. **`novaAvaliacaoDescartaASessao`** (`FluxoPrincipalE2ETest`): do Ranking toca "Nova avaliação" ⇒ volta a Categorias; ao reabrir Notebooks a matriz AHP volta a igual importância e os 6 produtos a selecionados (sessão descartada).
  5. **`falhaNaRedeMostraErroERetry`** (`BloqueiosE2ETest`): fake falha na 1ª chamada ⇒ Categorias mostra mensagem de erro e "Tentar novamente"; ao tocar, lista as 2 categorias.
  - `E2ETestSupport.kt` concentra o helper que monta a Activity com o fake e o `waitUntil` do Splash; o `FakeDecisionDataSource`/`TestData` de `src/test` são compartilhados com `androidTest` via `sourceSets["androidTest"].java.srcDir("src/test/java")` restrito a esses dois arquivos (ou movidos para `src/sharedTest`).
  - Run (emulador/dispositivo ligado): `./gradlew connectedDebugAndroidTest`. Expected: 5 testes passam. Se a UI ainda não existir, marcar este step como **pendente** (não pular silenciosamente) e registrá-lo no plano de UI.
- [ ] **Step 4: Documentação final (PR 4).** A documentação de build/testes (PR 1) e de motores/dados (PRs 2 e 3) já foi atualizada junto com cada PR. Aqui: `README.md` ganha a estrutura de pacotes; `AGENTS.md` "Estado atual" passa a dizer "domínio, dados e ViewModels prontos; falta UI/navegação".
- [ ] **Step 5: Commit** — `git commit -m "docs: README e AGENTS após camada de ViewModels"`.

---

## Decisões abertas (defaults adotados; confirmar com o grupo)

1. **Pesos AHP:** média geométrica (fórmulas + referência) × "normalização de colunas e média das linhas" (enunciado v2). O plano usa média geométrica.
2. **Plugin `google-services` condicional** (Task 1), para build/testes sem o arquivo secreto.
3. **Seleção de produtos:** subconjunto de ≥ 2 dos 6 produtos da categoria. O botão "Adicionar opção" do protótipo (produto digitado pelo usuário) **não** está no plano.
4. **Comparação de critérios:** o protótipo mostra 3 sliders (pares adjacentes) de 9↔1↔9; uma matriz 5×5 precisa dos **10 pares**. A direção do slider (qual critério é mais importante) vira `valor` ou `1/valor` na chamada de `definirJulgamento` (decisão de UI).
5. **Matriz inicial** = igual importância (o diagrama de fluxo cita "matriz base", o `main.tex` §6 removeu `pairwiseMatrix`).
6. **Itens do protótipo sem requisito:** abas "Histórico" e "Configurações" da barra inferior, chip "Carros" (não há categoria no banco) e tela de Detalhes do produto.
7. **`Loading`** adicionado aos estados `Idle/Success/Error`.
8. **Docs divergentes do código:** `main.tex` §5–§7 (critérios do Notebook, JSON embutido, coleção única) estão desatualizados frente ao `FirestoreSeeder`; atualizar o relatório ou tratar o código como fonte de verdade.

## Auto-revisão

- **Cobertura:** RF03–RF05 (Tasks 2, 3, 8), RF06 (9, critério atual + valores), RF07–RF08 (4, 9, com intermediários para "detalhes da análise"), RF01/RF02 (6), RF09 (existente + 5, 6), RF10 (a sessão guarda tudo para o Resumo), seleção ≥ 2 (8), busca de categorias (6), RNF02–RNF04 (estrutura + Task 10).
- **Consistência de tipos:** `ResultadoAhp.pesos: List<Double>` (Tasks 2, 8, 9); matriz do engine `Array<DoubleArray>` e na sessão `List<List<Double>>` (conversão na Task 8); `TipoCriterio.de(String)` consumido nas Tasks 8–9; `valores` sempre `produtoId → criterioId → Double` (Tasks 5, 8, 9).
- **Valores numéricos** (Tasks 2, 4, 9) recalculados independentemente com numpy: simulação 5×8, RC ≈ 1,63 da matriz inconsistente e ranking dos 6 notebooks do seeder.
