# Cambios de IBRAE Link respecto a AA Bridge

Aviso de modificación conforme a la sección 5(a) de la GPL-3.0.

- **Obra original:** AA Bridge 1.3.0, de Ali Morgan — https://github.com/alimorgaan/AA-Bridge, commit `dcc80da`.
- **Obra derivada:** IBRAE Link 1.0.0-beta.3 (antes «IBRAE Auto Bridge»), de ibrarmz — https://github.com/ibrarmz/ibrae-auto-bridge,
  modificada a partir del 2026-12-05.
- **Motivo:** reducir la superficie de ataque y eliminar las comunicaciones externas tras la auditoría de
  seguridad (resumen y estado de cada hallazgo en [SECURITY.md](SECURITY.md)), manteniendo Android Auto sobre QDLink por cable.

Se conservan sin cambios funcionales la pila de Android Auto (`aa/`, incluido `assets/aa/headunit.*`), el
transporte QDLink (`link/QdTransport.kt`), la cadena de vídeo (`video/`) y la lógica de reconexión por cable.

## Eliminado

| Qué | Por qué | Hallazgo de la auditoría |
|---|---|---|
| Actualizador desde GitHub Releases (`update/UpdateChecker.kt`), permiso `REQUEST_INSTALL_PACKAGES`, ruta `updates/` del FileProvider y ajustes asociados | Descargaba e instalaba APKs sin verificación propia; era la única conexión a Internet | V-02, V-05, I-06 |
| Avisos de donación del autor original (`support/`, `ui/SupportDialog.kt`, página semanal en la pantalla del coche, códigos QR, recursos de InstaPay/PayPal, `.github/FUNDING.yml`) | Decisión del usuario; además se dejan de leer el país de la SIM y de la red | I-04 |
| CarbitLink por USB (`AdbTransport`), canal PXC, canales de duplicación CarbitLink, respuestas GPS al coche (`CarFeatures`) | Alcance: solo QDLink | V-07 |
| Wi-Fi Direct (`wireless/`, `SocketTransport`, pantalla de coches cercanos, estados inalámbricos) y permisos `ACCESS_WIFI_STATE`, `CHANGE_WIFI_STATE`, `NEARBY_WIFI_DEVICES`, `FOREGROUND_SERVICE_LOCATION` | Alcance: solo cable | V-08, I-01 |
| `ACCESS_FINE_LOCATION`, `ACCESS_NETWORK_STATE`, `BLUETOOTH_CONNECT` | Sin uso tras lo anterior (o sin uso desde el principio) | I-01 |
| Diagnósticos de CarbitLink (`AdbHandshakeProbe`, `UsbSnifferDiagnostic`) | Solo servían para CarbitLink | — |
| Entrada `Carbit/CarbitDriverOversea` del filtro de accesorios USB | Solo QDLink | — |
| `docs/CarbitLink-Protocol.md` y las especificaciones de los avisos de donación | Documentaban código eliminado | — |

## Modificado

| Archivo | Cambio | Hallazgo |
|---|---|---|
| `app/build.gradle.kts` | `applicationId` propio `mx.ibrae.autobridge` (nunca se instala encima de AA Bridge ni recibe sus actualizaciones). Las builds debug llevan el sufijo `.debug`, porque la clave debug es pública. Versión `1.0.0-beta.3` (antes `1.0.0-ibrae (AA Bridge 1.3.0)`). | V-03 |
| `MainActivity.kt` | Los ganchos de Intent de depuración solo existen si `BuildConfig.DEBUG` y siempre escuchan en `127.0.0.1` (antes aceptaban cualquier host). | V-04 |
| `diagnostics/DiagnosticLogger.kt` | Se conservan como máximo 5 archivos de log (20 MiB); antes crecían sin límite. Las exportaciones se llaman `IBRAE-*`. | V-06 |
| `settings/AppSettings.kt`, `res/xml/root_preferences.xml` | "Guardar el log en Descargas al fallar" queda **desactivado** por defecto. | V-06 |
| `link/QdTransport.kt` | Ya no se registra el número de serie del accesorio USB. Protocolo sin cambios. | V-06 |
| `ui/SetupScreen.kt` | La ubicación (solo aproximada) es opcional: la configuración se completa con notificaciones y micrófono. | V-07 |
| `link/CarSession.kt`, `service/UsbLinkForegroundService.kt`, `connection/`, `ui/` | Simplificados a una única ruta: QDLink por cable. Un accesorio que no sea QDLink se rechaza. | — |
| `link/MirrorChannels.kt` → `link/MirrorTypes.kt` | Solo quedan los tipos que usa QDLink. | — |
| `ui/AboutScreen.kt`, `.github/FUNDING.yml` | Enlaces al código fuente de este repo (GPL §6) y donaciones propias (GitHub Sponsors; Mercado Pago opcional). Solo abren el navegador al tocarlos: sin avisos, sin red en la app y sin nada en la pantalla del coche. | — |
| `ui/` (todas las pantallas), `ui/theme/Theme.kt`, `MainActivity.kt` | Rediseño completo ("el cable"): fondo claro, tinta azul asfalto, estado en una palabra y la ruta teléfono → Android Auto → coche. Ajustes principales en la propia app; el resto sigue en Opciones avanzadas. Botón Detener (usa la acción de parada ya existente del servicio). Se eliminaron `DashParts.kt` y `MenuHint.kt`. | — |
| `res/font/archivo.ttf`, `assets/licenses/Archivo-OFL.txt` (nuevos) | Fuente Archivo (SIL OFL 1.1, de github.com/google/fonts), empaquetada para no descargar nada. SHA-256 `0e094a7d3c7c4c25cf1310c4b30014f1dae9332220b1c2c88f4fa996f0b05053`. | — |
| `aa/AaAudioPlayer.kt`, `aa/AudioHealth.kt` (nuevo) | Audio reproducido por la app (opción experimental): búfer de 250 ms en lugar de unos pocos ms, arranque con 100 ms de colchón, se reconstruye la pista si acumula cortes (5 en 3 s) o si el sistema la da por muerta, y no se fija el Bluetooth si ya es la salida por defecto. Motivo: en la prueba del 2026-12-05 la pista se recreaba cada 40–100 ms (Spotify entrecortado). | — |
| `settings/CarProfiles.kt`, `res/values*/arrays.xml` | Los perfiles de coche ya no guardan ni cambian la salida de audio. Opciones de audio renombradas y reordenadas: «Por el Bluetooth del teléfono (recomendado)» primero. | — |
| `settings/AppSettings.kt`, `CarAALinkApplication.kt`, `res/xml/root_preferences.xml` | Valores por defecto en HD: 1080p a 60 fps (una sola vez en instalaciones existentes, en lugar del paso a 720p/30 del original) y DPI automático de 160 por cada 720 líneas (240 en 1080p) en lugar de 213. Probado en el coche el 2026-12-05. | — |
| `res/values*/strings.xml`, `README.md`, `BUILDING.md`, CI, `FUNDING.yml` | Nombre visible cambiado a «IBRAE Link» (antes «IBRAE Auto Bridge»). El `applicationId` `mx.ibrae.autobridge` y el nombre de unidad que se anuncia a Android Auto no cambian. | — |
| `service/UsbLinkForegroundService.kt` | Primer conectado: si el coche no pide video (`VIDEO_CTRL`) 20 s después de conectar, la app suelta el USB una vez (igual que Detener) y el coche se vuelve a conectar solo. Evidencia: en los 3 viajes del 2026-12-05 el primer conectado nunca recibió `VIDEO_CTRL` y Detener lo resolvió en 5–7 s; reabrir el accesorio viejo devolvía `null`. Primero se probó con 8 s y el coche no se reconectó (aún no terminaba de enlazar el Bluetooth); Detener a mano a los ~21 s sí funcionaba. Máximo una vez cada 2 minutos. También se registran (solo en el log local) las salidas de audio del teléfono y a dónde va la música, para diagnosticar cuando no hay sonido. | — |
| `aa/AaPeerCheck.kt` (nuevo), `aa/AaIdentity.kt`, `aa/AaSessionProbe.kt` | La sesión con Android Auto ahora autentica al otro extremo: su certificado debe estar firmado por la CA «Google Automotive Link» que ya venía en `assets/aa/headunit.crt` (SHA-256 `49:E5:2E:FC…D1:7F`, la misma que presentó Android Auto en todas las sesiones del 2026-12-05). Si no, la sesión se rechaza antes de enviar micrófono, toques o video, y el log lo dice (`REFUSED the peer…`). Límite: la llave del certificado de Android Auto viene en cada instalación de Android Auto, así que no detiene a un atacante que la extraiga. | V-01 |
| `ui/SettingsScreen.kt`, `ui/HelpScreen.kt`, `res/values*/strings.xml` | «Abrir Android Auto» siempre a la mano: fila en Ajustes, pregunta nueva «¿Dónde está Android Auto?» y botón dentro de las respuestas de la Ayuda que mandan a Android Auto (en los teléfonos nuevos no tiene ícono). La ayuda para «no responde» ahora dice primero reiniciar el servidor de Android Auto, que fue lo que funcionó en la prueba del 2026-12-05. Las opciones del menú de Android Auto ahora se nombran en español en un teléfono en español («Iniciar servidor unidad princ.», «Detener serv. unidad principal», tal como aparecen en el Galaxy S24+); antes la app las decía en inglés. | — |
| `res/drawable/ic_launcher_foreground.xml`, `res/drawable/ic_stat_bridge.xml`, `res/values/colors.xml` | Ícono propio en lugar del puente de AA Bridge: la ruta teléfono → Android Auto → coche de la pantalla de inicio, en tinta azul asfalto con el coche en ámbar. Mismo dibujo en la barra de notificaciones. | — |
| `ui/Parts.kt` | En Ajustes, un valor largo (como «Por el Bluetooth del teléfono») va debajo del nombre en vez de partir la fila en dos líneas. | — |
| `app/build.gradle.kts` | La versión muestra el commit aunque el entorno de compilación no tenga `git` (lo lee de `.git`); antes decía «(unknown)». | — |
| `README.md`, `SECURITY.md`, `CONTRIBUTING.md` (nuevos), `.github/ISSUE_TEMPLATE/`, `.github/pull_request_template.md`, `docs/` | README nuevo con capturas de la app actual, estado de la auditoría, reporte privado de vulnerabilidades, guía para contribuir y plantillas de issues. Se quitaron el logo y las capturas de AA Bridge. | — |
| `.github/workflows/release.yml` (nuevo), `docs/releases/` | Releases firmadas: al subir una etiqueta `v<versión>`, GitHub Actions corre las pruebas, compila y firma el APK con la clave guardada en el environment protegido `release`, verifica la firma y el paquete, registra una atestación de procedencia y crea un Release en borrador con el SHA-256 y la huella del certificado. | — |
| `aa/ParkedDetector.kt`, `aa/ParkedSensor.kt` (nuevos), `aa/AaSessionProbe.kt`, `ui/SettingsScreen.kt`, `settings/AppSettings.kt`, `AndroidManifest.xml` | Opción *Quitar la pausa de seguridad al estar detenido* (desactivada por defecto): con ubicación precisa, el GPS del teléfono decide si el coche está parado (5 s por debajo de 3.6 km/h) y entonces se le manda a Android Auto `driving_status=UNRESTRICTED`; en cuanto pasa de 7.2 km/h o el GPS calla 10 s, `NO_VIDEO\|NO_KEYBOARD_INPUT\|NO_CONFIG\|LIMIT_MESSAGE_LEN` (la voz sigue permitida). Formato según aasdk (`SensorBatch` campo 13). Sin la opción, no se manda nada, como antes. Permisos nuevos: `ACCESS_FINE_LOCATION` y `FOREGROUND_SERVICE_LOCATION`, solo usados con la opción activa. | V-07 |
| `service/UsbLinkForegroundService.kt`, `res/values*/strings.xml` | Si el coche no pide video a los 20 s, además de soltar el USB, el teléfono avisa con sonido «El coche no respondió: desconecta el cable del teléfono y vuelve a conectarlo». En las pruebas del 2026-12-05, con el teléfono conectado antes de encender el coche, solo funcionó reconectar el cable. La Ayuda y el README ahora dicen que conviene conectar con la pantalla del coche ya encendida. | — |
| `res/values-es/` (nuevo) | Traducción al español de toda la app y de las opciones de Ajustes. | — |
| `res/values*/strings.xml` | Nombre de la app, textos de solo cable, atribución "Based on AA Bridge by Ali Morgan". Las traducciones árabes de los textos que cambiaron se eliminaron (se muestra el inglés). | — |
| `gradle/wrapper/gradle-wrapper.properties` | `distributionSha256Sum` fijado al SHA-256 oficial de Gradle 8.9. | I-05 |
| `gradle/verification-metadata.xml` (nuevo) | SHA-256 de las 410 dependencias; Gradle rechaza cualquier artefacto que cambie. | I-05 |
| `.github/workflows/android-ci.yml` | Acciones fijadas por SHA de commit; compila también la release sin firmar y publica su SHA-256. | I-05 |

## Pendiente (no incluido en esta versión)

- **Actualización de dependencias y de `targetSdk`:** en una iteración posterior, con pruebas en el coche.
