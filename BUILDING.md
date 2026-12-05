# Compilar IBRAE Link de forma segura

Procedimiento verificado el 2026-12-05 en Bazzite, dentro de un distrobox.

## 1. Entorno aislado (una sola vez)

```bash
distrobox create --name ibrae-build --image registry.fedoraproject.org/fedora:44
distrobox enter ibrae-build

# Fedora 44 ya no trae JDK 17: se usa Temurin 17 del repositorio oficial de Adoptium (firmado con GPG).
sudo dnf install -y adoptium-temurin-java-repository
sudo sed -i 's/^enabled=0/enabled=1/' /etc/yum.repos.d/adoptium-temurin-java-repository.repo
sudo dnf install -y temurin-17-jdk
java -version        # debe decir Temurin 17

# El Android SDK vive en el host (~/Android/Sdk) y se comparte por el home.
export ANDROID_HOME=$HOME/Android/Sdk
$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager "platforms;android-34" "build-tools;34.0.0"
```

## 2. Comprobar el wrapper antes de ejecutar `./gradlew`

```bash
sha256sum gradle/wrapper/gradle-wrapper.jar
# esperado: 498495120a03b9a6ab5d155f5de3c8f0d986a449153702fb80fc80e134484f17
# (oficial: https://services.gradle.org/distributions/gradle-8.9-wrapper.jar.sha256)
```

La distribución de Gradle (`distributionSha256Sum`) y todas las dependencias (`gradle/verification-metadata.xml`)
están fijadas por SHA-256: si algún artefacto descargado cambia, la compilación falla.

## 3. Tu clave de firma (una sola vez)

Guárdala **fuera** del repositorio y haz copia de seguridad: sin ella no podrás instalar actualizaciones
encima de la versión instalada.

```bash
mkdir -p ~/keys && chmod 700 ~/keys
keytool -genkeypair -v -keystore ~/keys/ibrae-release.jks -alias ibrae \
        -keyalg RSA -keysize 4096 -validity 10000
```

Crea `keystore.properties` en la raíz del proyecto. Ya está en `.gitignore`: **no lo subas nunca**.

```properties
storeFile=/var/home/<usuario>/keys/ibrae-release.jks
storePassword=...
keyAlias=ibrae
keyPassword=...
```

Sin este archivo, la release sale **sin firmar** (`app-release-unsigned.apk`) y no se puede instalar.

## 4. Compilar y testear

```bash
export ANDROID_HOME=$HOME/Android/Sdk
./gradlew --no-daemon clean testDebugUnitTest assembleRelease
```

## 5. Verificar antes de instalar

```bash
APK=app/build/outputs/apk/release/app-release.apk
BT=$ANDROID_HOME/build-tools/34.0.0

# La firma debe ser la TUYA:
$BT/apksigner verify --verbose --print-certs "$APK" | grep -E "Verified|SHA-256"
keytool -list -v -keystore ~/keys/ibrae-release.jks -alias ibrae | grep SHA256

# Identidad y permisos del APK:
$BT/aapt2 dump badging "$APK" | grep -E "^package|uses-permission"
#   package: mx.ibrae.autobridge, y solo estos permisos: FOREGROUND_SERVICE(+_CONNECTED_DEVICE,
#   +_MICROPHONE), RECORD_AUDIO, WAKE_LOCK, INTERNET (solo bucle local), ACCESS_COARSE_LOCATION,
#   POST_NOTIFICATIONS y el permiso interno DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION de AndroidX.

# Hash del artefacto, para registrarlo:
sha256sum "$APK" | tee "$APK.sha256"
```

## 6. Instalar

Con depuración USB activada en el teléfono:

```bash
adb install app/build/outputs/apk/release/app-release.apk
```

Las builds **debug** (`assembleDebug`) se instalan como `mx.ibrae.autobridge.debug` y se firman con la
clave debug **pública** del repositorio. Úsalas solo para pruebas, nunca como instalación permanente.

## Publicar una versión oficial (mantenedor)

Las versiones oficiales las firma GitHub Actions (`.github/workflows/release.yml`) con la clave guardada
en el environment `release` del repositorio. Solo las etiquetas `v*` pueden usarlo.

**Una sola vez: crear la clave y guardarla en GitHub.** Hazlo tú; nadie más debe ver la contraseña.

```bash
mkdir -p ~/keys && chmod 700 ~/keys
distrobox enter ibrae-build -- keytool -genkeypair -v -keystore ~/keys/ibrae-release.jks \
        -storetype PKCS12 -alias ibrae -keyalg RSA -keysize 4096 -validity 10000

base64 -w0 ~/keys/ibrae-release.jks | gh secret set IBRAE_KEYSTORE_B64 --env release -R ibrarmz/ibrae-auto-bridge
gh secret set IBRAE_KEY_PASSWORD --env release -R ibrarmz/ibrae-auto-bridge   # la pide sin mostrarla
gh secret set IBRAE_KEY_ALIAS --env release -R ibrarmz/ibrae-auto-bridge --body ibrae
```

Haz **copia de seguridad** de `~/keys/ibrae-release.jks` y de su contraseña (por ejemplo, en tu gestor de
contraseñas). Si se pierden, ninguna versión futura podrá instalarse encima de las publicadas.

**Cada versión:**

1. Sube `versionCode` y cambia `versionName` en `app/build.gradle.kts`.
2. Escribe las notas en `docs/releases/v<versionName>.md`.
3. Commit, push y etiqueta: `git tag -a v<versionName> -m "IBRAE Link <versionName>" && git push origin v<versionName>`.
4. GitHub crea un Release en **borrador** con el APK firmado. Descárgalo, pruébalo en el coche y
   publícalo desde la página de Releases. Una etiqueta con guion (`v1.0.0-beta.1`) se marca como versión
   preliminar.

## Reproducibilidad

Dos compilaciones **limpias** (`clean assembleRelease`) del mismo commit con este entorno producen un APK sin
firmar idéntico byte a byte (verificado). Para comprobarlo en otra máquina, compara el SHA-256 de
`app-release-unsigned.apk` (lo publica también el CI). La firma, lógicamente, siempre diferirá.

## Cambiar dependencias

Si actualizas una dependencia o un plugin, regenera los hashes y **revisa el diff** antes de confirmarlo:

```bash
./gradlew --no-daemon --write-verification-metadata sha256 testDebugUnitTest assembleDebug assembleRelease
git diff gradle/verification-metadata.xml
```

Los hashes actuales se registraron el 2026-12-05 a partir de artefactos descargados por HTTPS de Google
Maven y Maven Central (confianza en el primer uso).
