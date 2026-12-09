# AGENTS.md

Guia para agentes de IA que trabalham neste repositório.

## Estado atual

Projeto Android criado (Gradle + Compose, `applicationId`/pacote `br.ufu.sistemaavaliacao`, `minSdk 24`, AGP 9.3, Kotlin 2.2, Java 11). O build funciona sem `google-services.json` (o plugin `google-services` só é aplicado se o arquivo existir; o Firestore, porém, exige o arquivo), as dependências de teste (`kotlinx-coroutines-test`, Turbine) já estão no projeto e a pasta é `data/`. **Domínio, dados e ViewModels estão prontos e testados**: integração com o **Cloud Firestore**, modelos (`data/model`), repositórios (`data/repository`, com a interface `DecisionDataSource` e fake nos testes), seeder (`data/remote/FirestoreSeeder`), domínio (`AhpEngine`, `MatrizComparacao`, `TipoCriterio`, `TopsisEngine`, `RankingBuilder`, `MatrizDecisao`) e ViewModels (`UiState`, `CategoryViewModel`, `ProductDetailViewModel`, `DecisionViewModel`). O domínio foi conferido como Kotlin puro. Em `ui/` já existem o tema roxo/Inter, componentes base, `CompareAiApp` com as rotas e a Splash, além dos helpers de apresentação testados na JVM (`ui/matriz/EscalaSaaty`, `ui/formatacao/Formatadores`, `passoDoCriterio` e `domain/ahp/DiagnosticoInconsistencia`). **O fluxo completo está pronto**: telas Categorias, Seleção, Matriz AHP, Avaliação, Resumo, Ranking, Detalhes da análise e Nova avaliação (`ui/categorias`, `ui/selecao`, `ui/matriz`, `ui/avaliacao`, `ui/resumo`, `ui/ranking`), com o grafo aninhado `decisao/{categoriaId}` em `ui/decisao` (`grafoDecisao`, `SessaoGuard`, `DecisionViewModel` escopado ao grafo, Snackbar de `mensagens`). Há testes de tela e 5 testes E2E (`app/src/androidTest/.../e2e/`, com dados falsos).

**Falta:** apenas o acabamento visual com o design final. **Verificação:** o Step 3b da Task 10 do `plano-implementacao.md` (E2E) foi substituído pela Task 9 do `plano-ui.md`; em 09/12/2026 o `connectedDebugAndroidTest` passou no emulador (70 testes) e o fluxo foi conferido à mão com o Firebase real para Notebooks e Smartphones. **Pendente:** conferir a primeira execução com o banco vazio (seeder gravando), o que exigiria apagar dados do Firestore compartilhado. Os roteiros estão em `docs/roadmap/plano-implementacao.md` (domínio, dados e ViewModels) e `docs/roadmap/plano-ui.md` (UI); leia antes de codar e atualize esta seção ao concluir cada etapa.

Comandos (Linux/macOS; no Windows use `gradlew.bat`):

```bash
./gradlew assembleDebug                      # compila o app
./gradlew testDebugUnitTest                  # testes JVM
./gradlew testDebugUnitTest --tests "br.ufu.sistemaavaliacao.domain.ahp.AhpEngineTest"   # uma classe
./gradlew assembleDebugAndroidTest           # só compila os instrumentados (sem emulador)
./gradlew connectedDebugAndroidTest          # testes de tela e E2E (precisa de emulador/dispositivo)
```

Pré-requisitos locais: JDK 21 (o toolchain é resolvido pelo foojay), Android SDK (`local.properties` com `sdk.dir=...`, não versionado) e `app/google-services.json` do projeto Firebase (não versionado, peça ao líder). Sem esse arquivo o app compila e os testes JVM rodam, mas não acessa o Firestore.

## Contexto do projeto

Trabalho da disciplina FACOM32503 (Programação para Dispositivos Móveis, UFU, Prof. Cláudio C. Rodrigues): app Android em **Kotlin + Jetpack Compose (Material 3)**, arquitetura **MVVM**, que avalia produtos com o método híbrido **AHP + TOPSIS**. O app chama-se "CompareAI" no protótipo Figma; a identidade visual é da equipe (YHGF Technology). Equipe: Guilherme Conegundes Pereira (líder), Flávio Luciano da Silva Santos Filho, Yan Souza Rezende, Pedro Henrique Gomes e Ferreira.

Documentos de referência em `docs/` (português; leia antes de decidir escopo ou matemática):

- `docs/ProjetoDisciplina_PDM20262v2.md`: enunciado oficial (escopo, requisitos, telas, categorias, cronograma).
- `docs/ProjetoDisciplina_PDM20262_AHP+TOPSIS.md`: fórmulas passo a passo, simulação numérica 5×8 (caso de teste) e implementação de referência em Kotlin.
- `docs/latex/main.tex`: relatório da Fase 1 (RF01–RF10, RNF01–RNF07, arquitetura, ViewModels, navegação, protótipo e paleta, cronograma). Imagens ao lado: diagramas `01…03`, ER `diagrama_relacionamentos.png` e telas `proto_*.png`. Os SVG editáveis dos diagramas estão em `docs/diagramas/`.
- `docs/roadmap/plano-implementacao.md`: plano de implementação (domínio, dados e ViewModels).
- `docs/roadmap/plano-ui.md`: plano da interface (telas, navegação e testes E2E).

Se o relatório e o código divergirem, **vale o código** (o `main.tex` §5–§7 descreve um JSON embutido e critérios que o seeder não usa mais).

### Fases

**Fase 1 (entrega 03/11/2026):** requisitos e modelagem (relatório, diagramas, protótipo). **Fase 2 (entrega 11/12/2026):** implementação, base remota e testes, com apresentação do app funcionando.

## Arquitetura (4 camadas)

1. **UI** (`ui/`, Compose + Material 3): telas reativas, sem cálculo e sem acesso a dados.
2. **ViewModel** (`viewmodel/`): `CategoryViewModel` (categorias, busca, produtos da categoria), `ProductDetailViewModel` (produto selecionado) e `DecisionViewModel` (sessão de avaliação: produtos escolhidos, matriz de Saaty, pesos, valores, ranking). Cada um expõe `StateFlow<UiState<T>>` com `Idle`, `Loading`, `Success`, `Error`. Cálculo e IO rodam fora da Main Thread (dispatcher injetado). Só o `DecisionViewModel` conversa com os motores.
3. **Domínio** (`domain/`): `AhpEngine` (pesos, λmax, CI, RC) e `TopsisEngine` (normalização, ponderação, A+/A−, d+/d−, CCi), mais `MatrizComparacao`, `MatrizDecisao`, `RankingBuilder`. **Kotlin puro**: nenhum import de `android.*`, `androidx.*` ou `com.google.firebase.*`. Pode importar `data.model`.
4. **Dados** (`data/`): `DecisionRepository` (Firestore, via `FirestoreProvider`) atrás da interface `DecisionDataSource`, que é o que os ViewModels recebem (permite fakes em testes JVM).

Navegação (`NavHost`, Navigation Compose): Splash (2 s, não entra no histórico) → Categorias → grafo aninhado `decisao/{categoriaId}`: Seleção de produtos → Matriz AHP → Avaliação por critério → Resumo → Ranking → (detalhes da análise) → Nova avaliação (volta a Categorias). O grafo começa na Seleção, porque a escolha de produtos vive na sessão do `DecisionViewModel`, que todas essas telas compartilham, descartado em "Nova avaliação".

## Convenções de código

- Pacote base `br.ufu.sistemaavaliacao`. Classes de domínio/ViewModel com os nomes dos diagramas (`AhpEngine`, `DecisionViewModel`, …); membros, parâmetros e modelos em **português** (`carregarCategorias`, `pesos`, `Produto`). Textos exibidos ao usuário em português.
- Os diretórios seguem o pacote em minúsculas (`data/`, não `Data/`).
- Nunca commitar `google-services.json` nem `local.properties`.
- Commits **não** podem conter trailers de co-autoria (`Co-Authored-By`) nem créditos a agentes de IA. Todo commit deve ser feito com as credenciais git (`user.name`/`user.email`) do próprio autor humano; agentes não alteram a configuração de autoria.
- **Testes junto com o código:** toda classe ou função de lógica nova (motores, ViewModels, repositórios, mapeamentos) é entregue com seus testes no mesmo commit e PR, sem deixar para depois. Priorize TDD nos motores: escreva o teste, veja falhar, depois implemente.
  - Domínio (`AhpEngine`, `TopsisEngine`): JUnit na JVM, usando a simulação 5×8 de `docs/` como caso de referência, mais bordas (coluna zerada, d+ + d− = 0, RC > 0,10, matriz não recíproca).
  - ViewModels: `kotlinx-coroutines-test` + Turbine, com fake de `DecisionDataSource` e dispatcher injetado. Não use o Firestore real.
  - Telas Compose: `createComposeRule()` com estado fixo, uma tela por vez. E2E em `app/src/androidTest/.../e2e/`, com `createComposeRule()` montando `CompareAiApp(fonteFake, splashMs = 0)` (helper `abrirApp` em `E2ETestSupport`), sem Firestore.
  - Antes de commitar, rode `./gradlew testDebugUnitTest`. Se um teste falhar, corrija o código ou o teste; nunca remova ou ignore o teste para passar.
  
## Regras de domínio que o código precisa respeitar

- Matriz de comparação recíproca (`a_ii = 1`, `a_ji = 1/a_ij`), tolerância 1e-6; escala de Saaty 1–9 e recíprocos.
- Pesos pela **média geométrica das linhas**, normalizada. O enunciado v2 fala em "normalização das colunas e média das linhas", mas o documento de fórmulas e a referência usam média geométrica: combine com o grupo antes de trocar.
- `RC = CI / RI`, RI de Saaty para n = 1..10 (0, 0, 0.58, 0.90, 1.12, 1.24, 1.32, 1.41, 1.45, 1.49).
- **RC ≤ 0,10 é bloqueante:** com RC > 0,10 a UI mostra alerta e não deixa avançar; o `DecisionViewModel` recusa `processar()`.
- TOPSIS: Benefício usa A+ = max e A− = min; Custo inverte. Ranking decrescente por CCi. Proteja contra divisão por zero (coluna zerada, d+ + d− = 0).
- O vencedor tem destaque visual (cartão em destaque, troféu/estrela, "% de afinidade" = CCi × 100).
- É preciso escolher **pelo menos 2 produtos** para avaliar.

## Dados (Firestore)

Três coleções planas: `categorias`, `criterios` (campo `categoriaId`, `ordem` 1–5) e `produtos` (campo `categoriaId`). O seeder grava 2 categorias (Notebooks, Smartphones), 10 critérios e 12 produtos (6 por categoria). `Criterio.tipo` é `"BENEFICIO"` ou `"CUSTO"`.

**Armadilha:** os ids dos critérios são `nb_c1…nb_c5` / `sp_c1…sp_c5`, mas `Produto.valores` usa as chaves `"C1"…"C5"`, isto é, `"C" + criterio.ordem` (extensão `Criterio.chaveValor()`). Não adicione propriedades calculadas às data classes do Firestore (o SDK serializaria os getters); use extensões.

## Design (Fase 1, `main.tex` §10)

Cores: roxo escuro (principal), lilás claro (cartões), roxo acinzentado (barra inferior), fundo branco. Fonte Inter. Ícones de traço fino. Uma ação principal por tela. Protótipo Figma navegável: link no `main.tex` §10. Telas: Splash, Categorias (busca, chips, cartões), Seleção de opções, Comparação de critérios (sliders 1–9), Avaliação dos produtos (+/−, "Critério k de n"), Resumo (pesos + matriz de decisão + RC), Ranking final.

## Observações sobre os documentos

- Os `.md` em `docs/` foram convertidos de PDF; há trechos de OCR corrompidos nas "picture text" e blocos de código quebrados. Em caso de dúvida sobre fórmulas, confie no texto, não nas imagens.
- O enunciado é inconsistente quanto ao tamanho da equipe (8 alunos em um ponto, "até 6" em outro) e tem restos do template "Álbum de Figurinhas". Isso não afeta o código.
