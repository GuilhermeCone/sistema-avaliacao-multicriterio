# Sistema de Avaliação Multicritério (AHP-TOPSIS): UI, navegação e E2E — Plano de Implementação

> **Para agentes:** SUB-SKILL OBRIGATÓRIA: use superpowers:subagent-driven-development (recomendado) ou superpowers:executing-plans para executar este plano task a task. Os passos usam checkbox (`- [ ]`).

**Objetivo:** Implementar as telas Jetpack Compose (Material 3), o tema roxo/Inter, a navegação (Navigation Compose) e os testes de tela e E2E sobre os ViewModels já prontos, entregando o fluxo completo Splash → Categorias → Seleção → Matriz AHP → Avaliação → Resumo → Ranking → Detalhes → Nova avaliação.

**Arquitetura:** UI → ViewModel → Domínio ∥ Dados (já existentes). Cada tela é dividida em um composable **sem estado** (`XxxScreen(estado, ações)`, testável com estado fixo) e um *route* fino que liga ao ViewModel. A raiz `CompareAiApp(fonte: DecisionDataSource, splashMs)` recebe a fonte de dados por parâmetro, então os E2E rodam com `FakeDecisionDataSource` sem tocar na `MainActivity`. A UI não calcula nada: só formata e delega ao `DecisionViewModel`.

**Tech Stack:** Kotlin 2.2, Compose BOM 2026.02.01 + Material 3, Navigation Compose 2.9.0, `lifecycle-runtime-compose`, `ui-text-google-fonts` (Inter), `material-icons-extended`, JUnit4 (JVM) e `ui-test-junit4` (instrumentado).

**Spec:** `docs/ProjetoDisciplina_PDM20262v2.md` (enunciado), `docs/latex/main.tex` §10 (protótipo, paleta) e os PNG `docs/latex/proto_*.png` (splash, categorias, selecao, comparacao, avaliacao, resumo, ranking), `AGENTS.md`, `docs/roadmap/plano-implementacao.md` (ViewModels, já concluído). Onde o relatório e o código divergem, **vale o código**.

## Estado de partida (o que já existe — não recriar)

- `viewmodel/`: `UiState` (`Idle|Loading|Success|Error`), `CategoryViewModel(fonte)`, `ProductDetailViewModel(fonte)`, `DecisionViewModel(fonte, dispatcherPadrao)` com `sessao: StateFlow<UiState<SessaoDecisao>>`, `resultado: StateFlow<UiState<ResultadoDecisao>>`, `mensagens: SharedFlow<String>` e as ações `iniciarSessao`, `alternarProduto`, `definirJulgamento(i,j,valor)`, `redefinirJulgamentos`, `definirValor(produtoId, criterioId, valor)`, `proximoCriterio`, `criterioAnterior`, `processar`, `novaAvaliacao`.
- `SessaoDecisao`: `categoria`, `criterios` (por `ordem`), `produtosDisponiveis`, `idsSelecionados`, `julgamentos` (n×n), `ahp: ResultadoAhp(pesos, lambdaMax, ci, ri, rc, consistente)`, `valores` (produtoId → criterioId → Double), `indiceCriterio`, `produtosSelecionados`, `podeComecarAvaliacao`, `podeAvancarDaMatriz`. `ResultadoDecisao`: `ranking: List<DecisionResult(produto, distanciaIdeal, distanciaAntiIdeal, coeficienteProximidade, posicao)>`, `ahp`, `topsis: ResultadoTopsis(matrizNormalizada, matrizPonderada, idealPositivo, idealNegativo, distanciaPositiva, distanciaNegativa, proximidade)`, `criterios`, `produtos`.
- Testes: `src/test/.../{TestData, FakeDecisionDataSource, MainDispatcherRule}.kt`; `androidx-navigation-testing` já no catalog (`navigation = "2.9.0"`), `lifecycle-viewmodel-compose` e `ui-test-junit4` já nas dependências.
- UI existente: só o tema padrão do Android Studio (`ui/theme/{Color,Theme,Type}.kt`, com *dynamic color* e roxo `0xFF6650a4`) e `MainActivity` com `Greeting` e **código temporário** de validação do Firestore (`FIREBASE_VALIDACAO`); `data/remote/FirestoreTest.kt` sem uso. O `FirestoreSeeder.popularBancoSeNecessario()` precisa continuar rodando na inicialização.
- Dados reais do seeder: categorias `notebooks` e `smartphones`; 5 critérios cada (unidades `pontos`, `R$`, `Wh`, `kg`, `nota (1-10)`, `mAh`, `GB`); 6 produtos por categoria (nomes longos, ex.: "Lenovo IdeaPad Slim 3i Gen 10", "Xiaomi Redmi Note 14 Pro 5G").

## Global Constraints

- Kotlin + Jetpack Compose (Material 3), pacote `br.ufu.sistemaavaliacao`; arquivos de UI em `ui/` (subpacotes por tela). Textos exibidos ao usuário em **português**; nomes de membros em português, como o resto do código.
- **UI sem cálculo e sem acesso a dados:** a UI nunca importa `domain.ahp.AhpEngine`, `domain.topsis.TopsisEngine` nem `data.repository.*` (exceto a interface `DecisionDataSource` em `CompareAiApp` e as fábricas de ViewModel). Só o `DecisionViewModel` conversa com os motores.
- Paleta (amostrada dos PNG do protótipo): roxo escuro `0xFF3E1E5C` (principal: botões, títulos), lilás claro `0xFFE6D9EC` (cartões), roxo acinzentado `0xFF9F8FB0` (barra inferior/realces), fundo branco `0xFFFFFFFF`. Fonte Inter. Ícones de traço fino. **Uma ação principal por tela.** Só tema claro; *dynamic color* desligado.
- Splash de 2 s (`splashMs = 2_000`) e **fora do histórico** (`popUpTo(Splash) { inclusive = true }`).
- Navegação (`NavHost`): Splash → Categorias → [grafo aninhado `decisao/{categoriaId}`: Seleção → Matriz AHP → Avaliação → Resumo → Ranking → Detalhes]. O `DecisionViewModel` é escopado ao grafo (`navController.getBackStackEntry(GRAFO_DECISAO)`) e descartado em "Nova avaliação" (`popBackStack(Categorias, inclusive = false)` + `novaAvaliacao()`). *Desvio do `AGENTS.md`:* o grafo começa na **Seleção**, porque a seleção de produtos vive na sessão do `DecisionViewModel`.
- **RC ≤ 0,10 bloqueia:** com `!podeAvancarDaMatriz` o botão "Avaliar produtos" fica desabilitado e há alerta visível. ≥ 2 produtos selecionados para começar a avaliação.
- Formatação pt-BR (vírgula decimal); afinidade = CCi × 100 arredondado ("56% de afinidade"); vencedor com destaque (cartão em destaque, troféu).
- **Testes junto com o código** (ver `AGENTS.md`): lógica pura → JUnit na JVM; telas → `createComposeRule()` com estado fixo (instrumentado, `src/androidTest/`); E2E → `createComposeRule { CompareAiApp(fonteFake, splashMs = 0) }`. Antes de cada commit: `./gradlew testDebugUnitTest assembleDebug assembleDebugAndroidTest` (garante que os testes instrumentados ao menos compilam sem emulador). Com emulador/dispositivo: `./gradlew connectedDebugAndroidTest`. Nunca remover ou ignorar teste para passar.
- Git: 4 PRs (ver "Divisão em PRs"), um commit por task, credenciais git do autor, **sem** `Co-Authored-By`. Documentação (`README.md`/`AGENTS.md` "Estado atual") atualizada no mesmo PR.

## Review Focus

1. **Voltar do Ranking para o Resumo não pode navegar de novo sozinho:** `resultado` continua `Success`; a navegação só ocorre após o clique em "Calcular ranking" (Task 8).
2. **Sessão perdida** (processo morto ou rota aberta sem `iniciarSessao`): telas do grafo com `sessao == Idle` redirecionam para Categorias sem crash (Task 5).
3. **Entrada numérica inválida na avaliação:** campo vazio, texto, negativo, `NaN`, vírgula decimal pt-BR; "−" nunca leva abaixo de 0 e a mensagem do ViewModel aparece num `Snackbar` (Task 7).
4. **Rede indisponível ou banco vazio** (primeira execução, seeder ainda gravando): Categorias e Seleção mostram erro/estado vazio com "Tentar novamente", sem crash nem tela branca (Tasks 4 e 5).
5. **Nomes longos e fonte grande:** nomes como "Xiaomi Redmi Note 14 Pro 5G" e títulos de critério não quebram o layout (`maxLines` + reticências) e a tela rola em telas pequenas (Tasks 4 a 8).

## Estrutura de arquivos (novos, salvo indicação)

```
gradle/libs.versions.toml · app/build.gradle.kts                      # modificar (Task 1)
app/src/sharedTest/java/br/ufu/sistemaavaliacao/{TestData,FakeDecisionDataSource}.kt   # movidos de src/test (Task 1)
app/src/main/java/br/ufu/sistemaavaliacao/
  MainActivity.kt                                                      # modificar (Task 2)
  domain/ahp/DiagnosticoInconsistencia.kt                              # Task 3
  viewmodel/DecisionViewModel.kt                                       # modificar: SessaoDecisao.parMaisInconsistente (Task 3)
  ui/theme/{Color,Theme,Type}.kt                                       # modificar (Task 1)
  ui/componentes/{Cartao,Botoes,Cabecalho,EstadosDeTela}.kt            # Task 1
  ui/{CompareAiApp,Rotas,Fabricas}.kt · ui/splash/SplashScreen.kt      # Task 2
  ui/formatacao/{Formatadores,PassoDoCriterio}.kt · ui/matriz/EscalaSaaty.kt   # Task 3
  ui/categorias/CategoriasScreen.kt                                    # Task 4
  ui/selecao/SelecaoScreen.kt · ui/decisao/{GrafoDecisao,SessaoGuard}.kt   # Task 5
  ui/matriz/MatrizAhpScreen.kt                                         # Task 6
  ui/avaliacao/AvaliacaoScreen.kt                                      # Task 7
  ui/resumo/ResumoScreen.kt · ui/ranking/{RankingScreen,DetalhesAnaliseScreen}.kt   # Task 8
app/src/test/.../{domain/ahp/DiagnosticoInconsistenciaTest, ui/formatacao/*Test, ui/matriz/EscalaSaatyTest}.kt
app/src/androidTest/.../ui/<tela>/*ScreenTest.kt · e2e/{FluxoPrincipalE2ETest,BloqueiosE2ETest}.kt
```

## Divisão em PRs

| PR | Tasks | Conteúdo | Depende de |
|---|---|---|---|
| UI-1 | 1 + 2 + 3 | Fundação: dependências, tema, componentes, `CompareAiApp`/Splash, lógica de apresentação testável | n/a |
| UI-2 | 4 + 5 | Categorias, grafo de decisão, Seleção de produtos | UI-1 |
| UI-3 | 6 + 7 | Matriz AHP (10 sliders) e Avaliação por critério | UI-2 |
| UI-4 | 8 + 9 | Resumo, Ranking, Detalhes, Nova avaliação, E2E e limpeza | UI-3 |

Os PRs são sequenciais (cada tela ancora no grafo do anterior). Um commit por task; a documentação entra no último task de cada PR.

---

### Task 1: Dependências, tema e componentes base

**Files:**
- Modify: `gradle/libs.versions.toml`, `app/build.gradle.kts`, `ui/theme/{Color,Theme,Type}.kt`
- Create: `ui/componentes/{Cartao,Botoes,Cabecalho,EstadosDeTela}.kt`, `app/src/main/res/values/font_certs.xml` (certificados do provedor de fontes do Google, conforme a documentação oficial de *Downloadable Fonts*)
- Move: `src/test/.../{TestData,FakeDecisionDataSource}.kt` → `src/sharedTest/java/br/ufu/sistemaavaliacao/` (via `git mv`)
- Test: `app/src/androidTest/.../ui/componentes/EstadosDeTelaTest.kt`

**Interfaces:** Produces:

```kotlin
// ui/theme: SistemaAvaliacaoTheme(content) — tema claro, sem dynamic color, Inter com fallback SansSerif.
// ui/componentes
@Composable fun CartaoLilas(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit)
@Composable fun BotaoPrincipal(texto: String, onClick: () -> Unit, modifier: Modifier = Modifier, habilitado: Boolean = true, carregando: Boolean = false)
@Composable fun Cabecalho(titulo: String, subtitulo: String? = null, onVoltar: (() -> Unit)? = null)
@Composable fun EstadoCarregando()
@Composable fun EstadoErro(mensagem: String, onTentarNovamente: () -> Unit)    // botão "Tentar novamente"
@Composable fun <T> ConteudoDoEstado(estado: UiState<T>, onTentarNovamente: () -> Unit, conteudo: @Composable (T) -> Unit)  // Idle/Loading → EstadoCarregando; Error → EstadoErro
```

- [ ] **Step 1: Dependências.** No catalog: `androidx-navigation-compose` (`androidx.navigation:navigation-compose`, `version.ref = "navigation"`), `androidx-lifecycle-runtime-compose` (`version.ref = "lifecycleRuntimeKtx"`), `androidx-compose-ui-text-google-fonts` e `androidx-compose-material-icons-extended` (ambos sem versão, pelo BOM). Adicionar como `implementation` em `app/build.gradle.kts`.
- [ ] **Step 2: Fonte compartilhada de testes.** `git mv` de `TestData.kt` e `FakeDecisionDataSource.kt` para `app/src/sharedTest/java/br/ufu/sistemaavaliacao/` e declarar essa pasta como `java.srcDir` dos source sets `test` e `androidTest` (conferir a sintaxe do DSL do AGP 9.3). Ampliar os helpers para os testes de UI: `TestData.categorias: List<Categoria>` (= `listOf(notebooks.categoria, smartphones.categoria)`); `FakeDecisionDataSource(…, falhasCategorias: Int = 0, falhasDadosCategoria: Int = 0)` que faz as primeiras N chamadas de `carregarCategorias` / `carregarDadosCategoria` devolverem `Result.failure` e as seguintes funcionarem (para testar "Tentar novamente"); e `FakeDecisionDataSource.padrao()` com as 2 categorias e os dados de `notebooks` e `smartphones` do `TestData`. Run: `./gradlew testDebugUnitTest assembleDebugAndroidTest`. Expected: `BUILD SUCCESSFUL`, suíte atual ainda verde (`FakeDecisionDataSource` mantém compatibilidade: os novos parâmetros têm default 0).
- [ ] **Step 3: Teste dos estados (falhando).** `EstadosDeTelaTest` (`createComposeRule`): `ConteudoDoEstado(Loading)` mostra `EstadoCarregando` (tag `carregando`); `Error("x")` mostra "x" e o botão "Tentar novamente", e o clique chama o callback; `Success(7)` renderiza o `conteudo` com 7. Run: `./gradlew assembleDebugAndroidTest` → FAIL (símbolos inexistentes).
- [ ] **Step 4: Tema.** `Color.kt` com `RoxoEscuro 0xFF3E1E5C`, `LilasClaro 0xFFE6D9EC`, `RoxoAcinzentado 0xFF9F8FB0`, `Branco`; `Theme.kt` com `lightColorScheme` (primary = RoxoEscuro, surface/background = Branco, secondaryContainer = LilasClaro), **sem** `dynamicColor` e sem esquema escuro; `Type.kt` com `FontFamily` Inter via `GoogleFont.Provider` e fallback `FontFamily.SansSerif`.
- [ ] **Step 5: Componentes** com as assinaturas acima (cartão lilás com cantos arredondados, botão preenchido roxo de largura total, cabeçalho com seta de voltar de traço fino). Mensagens padrão em português.
- [ ] **Step 6: Verificar.** Run: `./gradlew testDebugUnitTest assembleDebug assembleDebugAndroidTest` → `BUILD SUCCESSFUL`; com emulador: `./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.ufu.sistemaavaliacao.ui.componentes.EstadosDeTelaTest` → PASS.
- [ ] **Step 7: Commit** — `git commit -m "feat(ui): dependências, tema roxo/Inter e componentes base"`.

---

### Task 2: Navegação, composição raiz e Splash

**Files:**
- Create: `ui/{CompareAiApp,Rotas,Fabricas}.kt`, `ui/splash/SplashScreen.kt`
- Modify: `MainActivity.kt` (remove `Greeting`, `GreetingPreview` e o bloco de validação `FIREBASE_VALIDACAO`; **mantém** `FirestoreSeeder.popularBancoSeNecessario()` em `lifecycleScope`)
- Delete: `data/remote/FirestoreTest.kt`
- Test: `app/src/androidTest/.../ui/NavegacaoTest.kt`

**Interfaces:** Consumes: Task 1. Produces:

```kotlin
object Rotas { const val SPLASH = "splash"; const val CATEGORIAS = "categorias"
    const val GRAFO_DECISAO = "decisao/{categoriaId}"; const val SELECAO = "selecao"; const val MATRIZ = "matriz"
    const val AVALIACAO = "avaliacao"; const val RESUMO = "resumo"; const val RANKING = "ranking"; const val DETALHES = "detalhes"
    fun grafoDecisao(categoriaId: String): String }
@Composable fun CompareAiApp(fonte: DecisionDataSource, splashMs: Long = 2_000L)   // aplica SistemaAvaliacaoTheme + NavHost
@Composable fun SplashScreen(splashMs: Long, onConcluido: () -> Unit)             // "YHGF TECHNOLOGY" em texto + "Decida com clareza."
// Fabricas.kt: fun fabricaCategory(fonte): ViewModelProvider.Factory; fun fabricaDecision(fonte): ViewModelProvider.Factory
```

- [ ] **Step 1: Teste (falhando)** — `NavegacaoTest` com `FakeDecisionDataSource.padrao()`: com `splashMs = 0`, aparece o texto "O que você quer avaliar hoje?" (placeholder até a Task 4: `Text` com esse título na rota Categorias); com `splashMs = 2_000` o Splash mostra "Decida com clareza." e depois de `mainClock.advanceTimeBy(2_100)` a tela de Categorias; **voltar** em Categorias não retorna ao Splash (back stack sem a rota `splash`, usando `TestNavHostController` ou `Espresso.pressBack` e `assertDoesNotExist` do texto do Splash).
- [ ] **Step 2: Rodar e ver falhar.** `./gradlew assembleDebugAndroidTest` → FAIL.
- [ ] **Step 3: Implementar** `Rotas`, `CompareAiApp` (tema + `rememberNavController` + `NavHost(startDestination = SPLASH)`; no Splash `navigate(CATEGORIAS) { popUpTo(SPLASH) { inclusive = true } }`), `SplashScreen` (`LaunchedEffect(Unit) { delay(splashMs); onConcluido() }`, `splashMs = 0` conclui na hora), `Fabricas` (`viewModelFactory { initializer { … } }`) e `MainActivity` (`setContent { CompareAiApp(fonte = remember { DecisionRepository() }) }`). Categorias provisória só com o título; a Task 4 a substitui.
- [ ] **Step 4: Rodar e ver passar** (`NavegacaoTest`) e `./gradlew assembleDebug`.
- [ ] **Step 5: Commit** — `git commit -m "feat(ui): CompareAiApp, rotas e Splash"`.

---

### Task 3: Lógica de apresentação testável (JVM)

**Files:**
- Create: `domain/ahp/DiagnosticoInconsistencia.kt`, `ui/formatacao/{Formatadores,PassoDoCriterio}.kt`, `ui/matriz/EscalaSaaty.kt`
- Modify: `viewmodel/DecisionViewModel.kt` (`SessaoDecisao.parMaisInconsistente`)
- Test: `.../domain/ahp/DiagnosticoInconsistenciaTest.kt`, `.../ui/formatacao/FormatadoresTest.kt`, `.../ui/formatacao/PassoDoCriterioTest.kt`, `.../ui/matriz/EscalaSaatyTest.kt`, e novo caso em `.../viewmodel/DecisionViewModelAhpTest.kt`

**Interfaces:** Produces (todas puras, sem `android.*`):

```kotlin
object DiagnosticoInconsistencia {   // domain.ahp
    /** Par (i<j) cujo julgamento mais destoa de w_i/w_j (maior |ln(a_ij) − ln(w_i/w_j)|); null se n < 2. */
    fun parMaisInconsistente(julgamentos: List<List<Double>>, pesos: List<Double>): Pair<Int, Int>?
}
// SessaoDecisao ganha: val parMaisInconsistente: Pair<Int, Int>?   // null quando ahp.consistente; senão DiagnosticoInconsistencia(...)
object EscalaSaaty {   // ui.matriz — posição discreta do slider 0..16, centro 8 = igual importância
    const val POSICOES = 17; const val CENTRO = 8
    fun valorDePosicao(posicao: Int): Double      // 0→9.0 … 7→2.0, 8→1.0, 9→1/2 … 16→1/9  (esquerda: 1º critério mais importante)
    fun posicaoDeValor(valor: Double): Int        // inversa, tolerância 1e-9
    fun rotulo(valor: Double): String             // "Igual", "3 (pouco melhor)", "5 (melhor)", "9 (extremamente melhor)"…; para valor < 1 usa o inverso
}
object Formatadores {   // Locale pt-BR fixo, sem NBSP nos resultados
    fun valorComUnidade(valor: Double, unidade: String): String   // 4575.0,"R$"→"R$ 4.575"; 1.2,"kg"→"1,2 kg"; 8.5,"nota (1-10)"→"8,5/10"; 5000.0,"mAh"→"5.000 mAh"
    fun percentual(fracao: Double): String                        // 0.3175→"32%"
    fun afinidade(cci: Double): String                            // 0.5577→"56% de afinidade"
    fun indice(valor: Double): String                             // 0.5577→"0,56"
    fun razaoConsistencia(rc: Double): String                     // 0.0149→"0,01"
}
fun passoDoCriterio(unidade: String, valoresIniciais: List<Double>): Double   // "nota (1-10)"→0.5; senão 5% do maior valor inicial arredondado a 1 algarismo significativo; mínimo 0.1; lista vazia→1.0
```

- [ ] **Step 1: Testes (falhando).**
  - `EscalaSaatyTest`: `valorDePosicao(0)==9.0`, `(7)==2.0`, `(8)==1.0`, `(9)≈0.5`, `(16)≈1/9`; `posicaoDeValor` é inversa para as 17 posições; `rotulo(3.0)=="3 (pouco melhor)"`, `rotulo(5.0)=="5 (melhor)"`, `rotulo(1.0)=="Igual"`, `rotulo(1/3.0)=="3 (pouco melhor)"`; posição fora de 0..16 lança `IllegalArgumentException`.
  - `FormatadoresTest`: os exemplos da assinatura acima, mais `percentual(1.0)=="100%"`, `percentual(0.0)=="0%"` e `valorComUnidade(Double.NaN, "R$")` sem lançar (devolve `"—"`).
  - `PassoDoCriterioTest`: `("nota (1-10)", …)==0.5`; `("R$", [4575.0, 9247.0, …])==500.0`; `("kg", [1.2, 1.7])==0.1`; lista vazia ⇒ `1.0`.
  - `DiagnosticoInconsistenciaTest`: igual importância ⇒ qualquer par com desvio 0 (retorna o primeiro `(0,1)`); com a matriz inconsistente 5×5 do `plano-implementacao.md` (Task 2) devolve um par `i<j` cujo desvio é o máximo (assert contra o cálculo manual do teste); `n=1` ⇒ `null`.
  - Caso em `DecisionViewModelAhpTest`: com os 10 julgamentos inconsistentes, `sessao.parMaisInconsistente != null`; com igual importância, `null`.
- [ ] **Step 2: Rodar e ver falhar.** `./gradlew testDebugUnitTest` → FAIL (símbolos inexistentes).
- [ ] **Step 3: Implementar** as cinco unidades acima. `Formatadores` usa `DecimalFormat` com `DecimalFormatSymbols(Locale.forLanguageTag("pt-BR"))` e troca `NBSP` por espaço comum; `passoDoCriterio` com `10^floor(log10(x))` para o algarismo significativo. `SessaoDecisao.parMaisInconsistente` é propriedade calculada (data class do app, não do Firestore).
- [ ] **Step 4: Rodar e ver passar.** `./gradlew testDebugUnitTest` → PASS, suíte completa verde.
- [ ] **Step 5: Documentação (último task do PR UI-1).** `AGENTS.md` "Estado atual": tema, navegação base, Splash e helpers de apresentação prontos; corrigir o item de navegação (grafo começa na Seleção).
- [ ] **Step 6: Commit** — `git commit -m "feat(ui): escala de Saaty, formatadores, passo do critério e diagnóstico de inconsistência"`.

---

### Task 4: Tela de Categorias

**Files:**
- Create: `ui/categorias/CategoriasScreen.kt`
- Modify: `ui/CompareAiApp.kt` (substitui a Categorias provisória)
- Test: `app/src/androidTest/.../ui/categorias/CategoriasScreenTest.kt`

**Interfaces:** Consumes: `CategoryViewModel`, `ConteudoDoEstado`, `CartaoLilas`, `Cabecalho`. Produces:

```kotlin
@Composable fun CategoriasScreen(estado: UiState<List<Categoria>>, consulta: String, filtradas: List<Categoria>,
    onBuscar: (String) -> Unit, onSelecionar: (String) -> Unit, onTentarNovamente: () -> Unit)
@Composable fun CategoriasRoute(vm: CategoryViewModel, onSelecionar: (categoriaId: String) -> Unit)   // chama carregarCategorias() uma vez
```

- [ ] **Step 1: Testes (falhando)** com estado fixo: título "O que você quer avaliar hoje?" e subtítulo "Escolha uma categoria para começar."; `Success` com Notebooks e Smartphones mostra 2 cartões com nome e descrição; os **chips "Recomendados"** são as categorias do banco (máx. 3), clicar num chip ou cartão chama `onSelecionar("notebooks")`; digitar em "Buscar categoria" chama `onBuscar`; `filtradas` vazia com `consulta = "xyz"` mostra "Nenhuma categoria encontrada"; `Error` mostra mensagem + "Tentar novamente"; `Success(emptyList())` mostra estado vazio com "Tentar novamente" (**Review Focus 4**); nomes longos (`"A".repeat(80)`) não quebram a linha (assert de que o nó existe com reticências, sem exceção).
- [ ] **Step 2: Rodar e ver falhar.** `./gradlew assembleDebugAndroidTest` → FAIL.
- [ ] **Step 3: Implementar** `CategoriasScreen`/`CategoriasRoute` (`collectAsStateWithLifecycle`, `LazyColumn`, cartões lilás com seta à direita). Sem barra inferior ("Histórico"/"Configurações" estão fora de escopo) e sem o chip "Carros". `CompareAiApp` liga `onSelecionar` a `navigate(Rotas.grafoDecisao(id))`.
- [ ] **Step 4: Rodar e ver passar** (`connectedDebugAndroidTest` filtrado em `CategoriasScreenTest`) e `./gradlew assembleDebug`.
- [ ] **Step 5: Commit** — `git commit -m "feat(ui): tela de Categorias com busca e chips"`.

---

### Task 5: Grafo de decisão e Seleção de produtos

**Files:**
- Create: `ui/decisao/{GrafoDecisao,SessaoGuard}.kt`, `ui/selecao/SelecaoScreen.kt`
- Modify: `ui/CompareAiApp.kt` (registra o grafo aninhado)
- Test: `app/src/androidTest/.../ui/selecao/SelecaoScreenTest.kt`, `.../ui/decisao/GrafoDecisaoTest.kt`

**Interfaces:** Consumes: `DecisionViewModel`, Task 4. Produces:

```kotlin
fun NavGraphBuilder.grafoDecisao(navController: NavHostController, fonte: DecisionDataSource)   // route GRAFO_DECISAO, start = SELECAO
@Composable fun SelecaoScreen(sessao: SessaoDecisao, onAlternar: (produtoId: String) -> Unit, onComecar: () -> Unit, onVoltar: () -> Unit)
@Composable fun SessaoGuard(estado: UiState<SessaoDecisao>, onSemSessao: () -> Unit, onTentarNovamente: () -> Unit, conteudo: @Composable (SessaoDecisao) -> Unit)
// SessaoGuard: Idle → chama onSemSessao() (redireciona p/ Categorias); Loading → EstadoCarregando; Error → EstadoErro; Success → conteudo
// Host de Snackbar do grafo coleta DecisionViewModel.mensagens e exibe cada texto.
```

- [ ] **Step 1: Testes (falhando).**
  - `SelecaoScreenTest` (estado fixo, `TestData.notebooks` com os 6 selecionados): título "Escolha as opções" e "Quais produtos você quer comparar?"; 6 itens com nome e `modelo`; clicar num item chama `onAlternar(id)`; com 1 selecionado "Começar avaliação" **desabilitado** e o aviso "Selecione pelo menos 2 opções para comparar." visível; com 2 habilitado e o clique chama `onComecar`; **não existe** o botão "Adicionar opção" (`onNodeWithText("Adicionar opção").assertDoesNotExist()`); nome de 80 caracteres não quebra.
  - `GrafoDecisaoTest` (`createComposeRule` + `CompareAiApp(fonteFake, 0)`): tocar em "Notebooks" abre a Seleção com 6 produtos; **sessão perdida** (Review Focus 2): abrir a rota `selecao` sem passar pelo grafo (via `TestNavHostController`) volta para Categorias sem crash; fonte com `falhasDadosCategoria = 1` ⇒ Seleção mostra erro e "Tentar novamente" refaz `iniciarSessao` e depois mostra os produtos.
- [ ] **Step 2: Rodar e ver falhar.** `./gradlew assembleDebugAndroidTest` → FAIL.
- [ ] **Step 3: Implementar.** `grafoDecisao` cria o `DecisionViewModel` escopado à entrada `GRAFO_DECISAO` e chama `iniciarSessao(categoriaId)` uma única vez; `SelecaoScreen` com cartões selecionáveis (ícone de produto, nome, modelo; sem menu de reordenar), botão "Começar avaliação" com ícone play que leva a `MATRIZ`. `Snackbar` para `mensagens`.
- [ ] **Step 4: Rodar e ver passar** e `./gradlew testDebugUnitTest assembleDebug`.
- [ ] **Step 5: Documentação (último task do PR UI-2).** `AGENTS.md` "Estado atual": Categorias e Seleção prontas.
- [ ] **Step 6: Commit** — `git commit -m "feat(ui): grafo de decisão e Seleção de produtos"`.

---

### Task 6: Tela da Matriz AHP (10 sliders)

**Files:**
- Create: `ui/matriz/MatrizAhpScreen.kt`
- Modify: `ui/decisao/GrafoDecisao.kt` (rota `MATRIZ`)
- Test: `app/src/androidTest/.../ui/matriz/MatrizAhpScreenTest.kt`

**Interfaces:** Consumes: `EscalaSaaty`, `Formatadores`, `SessaoDecisao.parMaisInconsistente`, `SessaoGuard`. Produces:

```kotlin
@Composable fun ComparacaoCard(nomeA: String, nomeB: String, posicao: Int, destacado: Boolean, onPosicao: (Int) -> Unit)  // testTag "par_{i}_{j}"; slider de 17 posições, texto central = EscalaSaaty.rotulo
@Composable fun MatrizAhpScreen(sessao: SessaoDecisao, onJulgamento: (i: Int, j: Int, valor: Double) -> Unit,
    onRedefinir: () -> Unit, onAvaliar: () -> Unit, onVoltar: () -> Unit)
```

- [ ] **Step 1: Testes (falhando)** (estado fixo, 5 critérios de notebooks): título "Comparação de critérios" e "Compare dois a dois, em escala de 1 a 9"; existem exatamente **10** `ComparacaoCard` (n·(n−1)/2) com os nomes dos critérios; igual importância ⇒ cartão "Razão de consistência" com "0,00" e "Dentro do limite", barras de "Pesos calculados" a "20%" cada e "Avaliar produtos" **habilitado**; mover o slider do par (0,1) para a posição 0 chama `onJulgamento(0, 1, 9.0)` e para a 16 chama `onJulgamento(0, 1, 1/9.0)` (via `performSemanticsAction(SemanticsActions.SetProgress)`); com a sessão inconsistente (10 julgamentos da matriz 5×5 do `plano-implementacao.md`) aparece o alerta "Julgamentos inconsistentes (RC > 0,10). Revise a comparação." e "Avaliar produtos" fica **desabilitado**, e o cartão do `parMaisInconsistente` fica `destacado`; "Redefinir" chama `onRedefinir`; sessão com 1 critério mostra 0 sliders e RC "0,00" sem crash.
- [ ] **Step 2: Rodar e ver falhar.** `./gradlew assembleDebugAndroidTest` → FAIL.
- [ ] **Step 3: Implementar.** Pares `i<j` em ordem; posição inicial = `EscalaSaaty.posicaoDeValor(julgamentos[i][j])`; esquerda = critério da esquerda (A) mais importante ⇒ `valor = valorDePosicao(pos)`; `onJulgamento(i, j, valor)`. Lista rolável (`LazyColumn`) com o cartão de RC e as barras de pesos no fim. "Avaliar produtos" → `AVALIACAO`.
- [ ] **Step 4: Rodar e ver passar** e `./gradlew testDebugUnitTest assembleDebug`.
- [ ] **Step 5: Commit** — `git commit -m "feat(ui): tela da Matriz AHP com 10 sliders e bloqueio por RC"`.

---

### Task 7: Avaliação por critério

**Files:**
- Create: `ui/avaliacao/AvaliacaoScreen.kt`
- Modify: `ui/decisao/GrafoDecisao.kt` (rota `AVALIACAO`)
- Test: `app/src/androidTest/.../ui/avaliacao/AvaliacaoScreenTest.kt`

**Interfaces:** Consumes: `passoDoCriterio`, `Formatadores`. Produces:

```kotlin
@Composable fun AvaliacaoScreen(sessao: SessaoDecisao, onValor: (produtoId: String, criterioId: String, valor: Double) -> Unit,
    onProximo: () -> Unit, onAnterior: () -> Unit, onVoltar: () -> Unit, onConcluir: () -> Unit)
// Campo numérico por produto com −/+ (tags "valor_{produtoId}", "mais_{produtoId}", "menos_{produtoId}"); texto "Critério k de n" e "X% concluído"; barra segmentada com n segmentos.
```

- [ ] **Step 1: Testes (falhando)**: com `indiceCriterio = 0`: título "Avaliação dos produtos", "Critério 1 de 5", "20% concluído" e os 6 produtos selecionados (só os selecionados) com o valor formatado (`valorComUnidade`); "+" chama `onValor(id, criterio, valor + passo)` e "−" chama com `valor − passo`; **"−" em 0 não chama com negativo** (clamp em 0); digitar "12,5" (vírgula pt-BR) chama `onValor(..., 12.5)`; digitar "" ou "abc" não chama `onValor` e mantém o valor antigo (**Review Focus 3**); "Próximo critério" chama `onProximo`; no último critério o botão vira "Ver resumo" e chama `onConcluir`; voltar no critério 2 chama `onAnterior`, no critério 1 chama `onVoltar`; nome longo de produto não quebra.
- [ ] **Step 2: Rodar e ver falhar.** `./gradlew assembleDebugAndroidTest` → FAIL.
- [ ] **Step 3: Implementar.** O campo guarda o texto em edição localmente e só emite `onValor` quando o texto é número finito ≥ 0 (aceita vírgula); `+`/`−` usam `passoDoCriterio(criterio.unidade, valoresIniciais do critério)`; mostra a unidade e o tipo (Benefício/Custo) do critério e `resumoSpecs` do produto como subtítulo.
- [ ] **Step 4: Rodar e ver passar** e `./gradlew testDebugUnitTest assembleDebug`.
- [ ] **Step 5: Documentação (último task do PR UI-3).** `AGENTS.md` "Estado atual": Matriz AHP e Avaliação prontas.
- [ ] **Step 6: Commit** — `git commit -m "feat(ui): tela de Avaliação por critério"`.

---

### Task 8: Resumo, Ranking, Detalhes e Nova avaliação

**Files:**
- Create: `ui/resumo/ResumoScreen.kt`, `ui/ranking/{RankingScreen,DetalhesAnaliseScreen}.kt`
- Modify: `ui/decisao/GrafoDecisao.kt` (rotas `RESUMO`, `RANKING`, `DETALHES`)
- Test: `app/src/androidTest/.../ui/resumo/ResumoScreenTest.kt`, `.../ui/ranking/RankingScreenTest.kt`, `.../ui/ranking/DetalhesAnaliseScreenTest.kt`

**Interfaces:** Produces:

```kotlin
@Composable fun ResumoScreen(sessao: SessaoDecisao, resultado: UiState<ResultadoDecisao>, aguardando: Boolean,
    onCalcular: () -> Unit, onVoltar: () -> Unit)     // "Calcular ranking" (loading enquanto Loading); Error → mensagem do VM
@Composable fun RankingScreen(resultado: ResultadoDecisao, onDetalhes: () -> Unit, onNovaAvaliacao: () -> Unit, onVoltar: () -> Unit)
@Composable fun DetalhesAnaliseScreen(resultado: ResultadoDecisao, onVoltar: () -> Unit)
```

- [ ] **Step 1: Testes (falhando).**
  - `ResumoScreenTest`: "Resumo da avaliação" / "Confira antes de calcular o ranking"; barras de "Peso dos critérios" com `percentual(pesos[i])`; tabela "Matriz de decisão" com uma linha por produto **selecionado** e uma coluna por critério com `valorComUnidade`; chip "RC 0,00"; "Calcular ranking" chama `onCalcular`; com `resultado = Error("…RC > 0,10…")` mostra a mensagem; com `Loading` o botão mostra progresso e fica desabilitado.
  - `RankingScreenTest` (resultado de `TestData.notebooks` com igual importância): "Seu ranking"; cartão **"Melhor opção"** com o 1º colocado (`nb_ideapad_slim_3i`), troféu (tag `trofeu`), `afinidade(0.5577)`=="56% de afinidade" e "Índice de proximidade 0,56"; "Outras opções" lista as posições 2 a 6 em ordem decrescente de índice; "Ver detalhes da análise" e "Nova avaliação" chamam seus callbacks; "Alta consistência" aparece quando `ahp.consistente`.
  - `DetalhesAnaliseScreenTest`: mostra "Matriz normalizada", "Matriz ponderada", "Solução ideal (A+)", "Anti-ideal (A−)" e, por produto, distâncias e proximidade; tela rolável com 6×5 valores sem crash.
  - Navegação (no `GrafoDecisaoTest`): **voltar do Ranking ao Resumo não navega de novo** (Review Focus 1); "Nova avaliação" volta a Categorias e uma nova entrada em "Notebooks" começa com os 6 produtos selecionados e matriz de igual importância (sessão descartada).
- [ ] **Step 2: Rodar e ver falhar.** `./gradlew assembleDebugAndroidTest` → FAIL.
- [ ] **Step 3: Implementar.** No route do Resumo, `onCalcular` marca `aguardando = true` e chama `processar()`; um `LaunchedEffect(resultado, aguardando)` só navega para `RANKING` quando `aguardando && resultado is Success`, e zera o flag ao navegar. "Nova avaliação": `viewModel.novaAvaliacao()` e `navController.popBackStack(Rotas.CATEGORIAS, inclusive = false)`. Vencedor com cartão de borda destacada e troféu; "Alta consistência" quando `ahp.consistente`.
- [ ] **Step 4: Rodar e ver passar** e `./gradlew testDebugUnitTest assembleDebug`.
- [ ] **Step 5: Commit** — `git commit -m "feat(ui): Resumo, Ranking, Detalhes da análise e Nova avaliação"`.

---

### Task 9: E2E do fluxo principal, limpeza e documentação

**Files:**
- Create: `app/src/androidTest/.../e2e/{FluxoPrincipalE2ETest,BloqueiosE2ETest,E2ETestSupport}.kt`
- Modify: `AGENTS.md`, `README.md`, `docs/roadmap/plano-implementacao.md` (Task 10, Step 3b)

**Interfaces:** Consumes: tudo acima. `E2ETestSupport` expõe `fun ComposeContentTestRule.abrirApp(fonte: DecisionDataSource = FakeDecisionDataSource.padrao())` (`setContent { CompareAiApp(fonte, splashMs = 0) }`).

- [ ] **Step 1: E2E (falhando)** — `createComposeRule()` + `FakeDecisionDataSource.padrao()` (e `falhasCategorias = 1` no cenário 5), sem Firestore:
  1. `fluxoCompletoAteORanking` (`FluxoPrincipalE2ETest`): Categorias → "Notebooks" → mantém os 6 → "Começar avaliação" → Matriz (igual importância, "Dentro do limite") → "Avaliar produtos" → percorre "Critério 1 de 5" a "Critério 5 de 5" → "Ver resumo" → "Calcular ranking" → Ranking: 1º é `nb_ideapad_slim_3i`, "56% de afinidade", troféu visível, 6 itens em ordem decrescente.
  2. `menosDeDoisProdutosBloqueiaAvaliacao` (`BloqueiosE2ETest`): desmarca até restar 1 ⇒ "Começar avaliação" desabilitado; marca outro ⇒ habilitado.
  3. `matrizInconsistenteBloqueiaAvanco` (`BloqueiosE2ETest`): aplica os 10 julgamentos inconsistentes ⇒ alerta de RC > 0,10 e "Avaliar produtos" desabilitado; "Redefinir" ⇒ alerta some e habilita.
  4. `novaAvaliacaoDescartaASessao` (`FluxoPrincipalE2ETest`): no Ranking, "Nova avaliação" ⇒ Categorias; reabrir Notebooks ⇒ 6 selecionados e matriz de igual importância.
  5. `falhaNaRedeMostraErroERetry` (`BloqueiosE2ETest`): fake falha na 1ª chamada ⇒ erro + "Tentar novamente"; ao tocar, lista as 2 categorias.
- [ ] **Step 2: Rodar.** Com emulador/dispositivo: `./gradlew connectedDebugAndroidTest`. Expected: 5 E2E + testes de tela passam. Sem emulador: `./gradlew assembleDebugAndroidTest` (compila) e **registrar no PR** que a execução ficou pendente.
- [ ] **Step 3: Conferência manual com Firebase** (precisa de `app/google-services.json`): `./gradlew installDebug`, abrir o app e percorrer o fluxo com dados reais de Notebooks e Smartphones (inclui a primeira execução com banco vazio, Review Focus 4).
- [ ] **Step 4: Documentação.** `AGENTS.md`: "Estado atual" = fluxo completo pronto (falta apenas o acabamento visual com o design final); corrigir a regra de E2E para `createComposeRule { CompareAiApp(fonteFake, splashMs = 0) }`; remover o aviso do `FirestoreTest.kt` e do bloco de validação. `README.md`: como rodar testes de tela/E2E. `docs/roadmap/plano-implementacao.md`: marcar o Step 3b da Task 10 como **substituído por este plano** e trocar "afinidade ≈ 55,8 %" por "56% de afinidade"; retirar o pré-requisito "MainActivity aceitando DecisionDataSource injetado".
- [ ] **Step 5: Commit** — `git commit -m "test(e2e): fluxo principal, bloqueios e documentação final da UI"`.

---

## Decisões abertas (defaults adotados; confirmar com o grupo)

1. **Design no Figma:** o arquivo `SiElY9rQQJitXIr9q64mBf` não pôde ser lido pelas ferramentas (exige acesso de edição). As cores foram amostradas dos PNG do protótipo e o logo é só texto ("YHGF TECHNOLOGY"). Para o acabamento final: exportar o logo (SVG) para `res/drawable`, dar acesso ao arquivo ou colar os valores exatos de cores, raios e espaçamentos.
2. **Slider de comparação:** 10 pares (um cartão por par), não os 3 do protótipo; posição 0 = critério da esquerda muito mais importante, 16 = o da direita.
3. **"Adicionar opção" e menu de reordenar do protótipo:** fora do escopo (a tela só escolhe entre os 6 produtos do banco e não edita nomes).
4. **Passo do +/−** da Avaliação: 5% do maior valor inicial (1 algarismo significativo; 0,5 para notas 1–10). Alternativa: só o campo numérico.
5. **Barra inferior** (Início/Histórico/Configurações), chip "Carros", tela de detalhes do produto e modo escuro: fora do escopo.
6. **Fonte Inter** por *Downloadable Fonts* (precisa do Google Play Services; offline cai para `SansSerif`). Alternativa: embutir o `.ttf` em `res/font`.
7. **Grafo aninhado começa na Seleção** (e não na Matriz, como diz o `AGENTS.md`), porque a seleção de produtos vive na sessão do `DecisionViewModel`.
8. **`ProductDetailViewModel` e `CategoryViewModel.selecionarCategoria`** continuam sem uso pela UI (o `DecisionViewModel` carrega os dados da categoria).

## Auto-revisão

- **Cobertura:** RF01/RF02 (Task 4), seleção ≥ 2 (Task 5), RF03/RF04/RF05 e bloqueio por RC (Task 6), RF06 (Task 7), RF07/RF08/RF10 e "Ver detalhes da análise" (Task 8), Splash e navegação (Task 2), testes de tela e E2E (Tasks 4 a 9).
- **Consistência de tipos:** `SessaoDecisao.parMaisInconsistente` (Task 3) é consumido na Task 6; `EscalaSaaty`, `Formatadores` e `passoDoCriterio` (Task 3) nas Tasks 6, 7 e 8; `SessaoGuard`/`grafoDecisao` (Task 5) nas Tasks 6 a 8; `CompareAiApp(fonte, splashMs)` (Task 2) nos testes de rota e nos E2E.
- **Valores numéricos** dos E2E vêm do `plano-implementacao.md` (Task 9 daquele plano): ranking dos 6 notebooks com proximidades `[0.5577, 0.5432, 0.5125, 0.4725, 0.4648, 0.4296]`; matriz inconsistente 5×5 da Task 2 (RC ≈ 1,63).
