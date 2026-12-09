# sistema-avaliacao-multicriterio
Aplicativo Android de avaliação multicritério utilizando AHP e TOPSIS.

## Como compilar

Pré-requisitos: JDK 21 e Android SDK. Crie `local.properties` na raiz (não versionado) com o caminho do SDK:

```properties
sdk.dir=/caminho/para/Android/Sdk
```

```bash
./gradlew assembleDebug   # compila o app
```

### `google-services.json`

O acesso ao Cloud Firestore exige `app/google-services.json` (do projeto Firebase; **não é versionado**, peça ao líder da equipe). Sem o arquivo o app compila e os testes JVM rodam, mas o Firestore não funciona.

## Testes

```bash
./gradlew testDebugUnitTest          # testes JVM (não precisam de google-services.json)
./gradlew assembleDebugAndroidTest   # compila os testes instrumentados, sem emulador
./gradlew connectedDebugAndroidTest  # testes de tela e E2E (precisam de emulador/dispositivo)
```

Os testes instrumentados ficam em `app/src/androidTest/`: um por tela (`ui/`, com estado fixo) e os E2E do app inteiro (`e2e/`, com dados falsos, sem Firestore). Para rodar só os E2E:

```bash
./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.package=br.ufu.sistemaavaliacao.e2e
```

Os helpers usados pelos testes JVM e instrumentados (`TestData`, `FakeDecisionDataSource`) ficam em `app/src/sharedTest/`. Ao terminar, o `connectedDebugAndroidTest` desinstala o app do dispositivo (use `./gradlew installDebug` para reinstalar).

## Estrutura de pacotes

Pacote base `br.ufu.sistemaavaliacao` (`app/src/main/java/...`):

- `domain/`: Kotlin puro (sem Android/Firebase). `MatrizDecisao`, `TipoCriterio`.
  - `domain/ahp/`: `AhpEngine` (pesos, λmax, CI, RC) e `MatrizComparacao`.
  - `domain/topsis/`: `TopsisEngine` e `RankingBuilder`.
- `data/`: acesso a dados.
  - `data/model/`: modelos do Firestore (`Categoria`, `Criterio`, `Produto`).
  - `data/remote/`: `FirestoreProvider` e `FirestoreSeeder`.
  - `data/repository/`: `DecisionDataSource` (interface) e `DecisionRepository` (Firestore).
- `viewmodel/`: `UiState`, `CategoryViewModel`, `ProductDetailViewModel` e `DecisionViewModel`.
- `ui/`: interface em Compose (Material 3). `CompareAiApp` e `Rotas` definem a navegação.
  - Telas: `splash/`, `categorias/`, `selecao/`, `matriz/`, `avaliacao/`, `resumo/` e `ranking/` (ranking e detalhes da análise).
  - `decisao/`: grafo aninhado da avaliação; `componentes/`, `formatacao/` e `theme/`: apoio visual.
