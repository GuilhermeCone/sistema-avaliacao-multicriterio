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
