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
./gradlew testDebugUnitTest        # testes JVM (não precisam de google-services.json)
./gradlew connectedDebugAndroidTest  # instrumentados (precisam de emulador/dispositivo)
```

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
- `ui/theme/`: tema Material 3. As telas e a navegação ainda não foram implementadas.
