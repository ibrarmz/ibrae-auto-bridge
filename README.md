<p align="center">
  <img src="docs/social-preview.png" alt="IBRAE Link: Android Auto por cable en pantallas QDLink" width="860">
</p>

<p align="center">
  <a href="https://github.com/ibrarmz/ibrae-auto-bridge/actions/workflows/android-ci.yml"><img src="https://github.com/ibrarmz/ibrae-auto-bridge/actions/workflows/android-ci.yml/badge.svg?branch=main" alt="Compilación y pruebas"></a>
  <a href="https://github.com/ibrarmz/ibrae-auto-bridge/releases"><img src="https://img.shields.io/github/v/release/ibrarmz/ibrae-auto-bridge?include_prereleases&label=versi%C3%B3n&color=172133" alt="Última versión"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/licencia-GPL--3.0-172133" alt="Licencia GPL-3.0"></a>
  <img src="https://img.shields.io/badge/Android-10%2B-172133" alt="Android 10 o posterior">
  <img src="https://img.shields.io/badge/Internet-ninguna_conexi%C3%B3n-172133" alt="Sin conexiones a Internet">
</p>

# IBRAE Link

IBRAE Link lleva **Android Auto** a coches cuya pantalla solo ofrece duplicación **QDLink** (Neusoft),
usando el **cable USB**. La app se instala en el teléfono: el coche cree que habla con la app QDLink y el
Android Auto del teléfono cree que está conectado a un estéreo compatible.

Probado en un **Samsung Galaxy S24+** con un **Geely Emgrand 2026**, en 1080p a 60 fps.

<p align="center">
  <img src="docs/screenshots/inicio.png" alt="Pantalla de inicio: Listo, con la ruta teléfono, Android Auto y coche" width="250">
  &nbsp;
  <img src="docs/screenshots/ajustes.png" alt="Ajustes: pantalla del coche, conexión y audio" width="250">
  &nbsp;
  <img src="docs/screenshots/ayuda-abrir.png" alt="Ayuda con el botón Abrir Android Auto" width="250">
</p>

## Por qué puedes confiar en ella

- **No se conecta a Internet.** No tiene actualizador, analítica, telemetría, anuncios ni cuentas. El
  único tráfico de red es local, hacia el Android Auto del propio teléfono en `127.0.0.1`.
- **Pocos permisos, todos explicados.** Micrófono (para el Asistente y las llamadas en Android Auto) y
  notificaciones. Opcionales: ubicación aproximada para el modo noche, y ubicación precisa solo si activas
  *Quitar la pausa de seguridad al estar detenido*. Nada de contactos, almacenamiento ni instalación de
  apps.
- **Autentica a Android Auto.** La sesión solo continúa si el certificado de Android Auto está firmado por
  la CA de Google Automotive Link; si no, se corta antes de enviar micrófono, toques o video.
- **Compilación verificable.** La distribución de Gradle y las 410 dependencias están fijadas por SHA-256.
  La CI compila desde cero en cada cambio, corre las pruebas y publica el SHA-256 del APK.
- **Código abierto y auditado.** Nació de una auditoría de seguridad de AA Bridge: todo lo que no hacía
  falta para QDLink por cable se quitó. Cada cambio está en [CHANGES-IBRAE.md](CHANGES-IBRAE.md) y el
  estado de cada hallazgo en [SECURITY.md](SECURITY.md).
- **Tus registros no salen del teléfono.** Se guardan en la carpeta privada de la app, con límite de
  tamaño, y solo se comparten si tú tocas *Enviar registros*.

## Cómo funciona

```
 Android Auto  ──TLS, 127.0.0.1:5277──▶  IBRAE Link  ──H.264 por USB (QDLink)──▶  pantalla del coche
 (teléfono)    ◀──────── toques ───────   (teléfono)   ◀──────── toques ────────
```

IBRAE Link se conecta al «servidor de unidad principal» que Android Auto trae para desarrolladores, recibe
el video de Android Auto, lo codifica en H.264 al tamaño que pide el coche y lo manda por el cable con el
protocolo QDLink. Los toques en la pantalla del coche hacen el camino de vuelta. El audio va por el
Bluetooth del teléfono hacia el coche.

## Qué necesitas

- Un teléfono con **Android 10 o posterior** y la app **Android Auto**.
- Un coche cuya pantalla tenga **QDLink** (la duplicación de Neusoft; suele aparecer como «QDLink» o
  «QDriveLink»).
- Un **cable USB de datos** (los de solo carga no sirven).
- El teléfono emparejado por **Bluetooth** con el coche, para el sonido.

## Instalación

Descarga el APK de la [última versión](https://github.com/ibrarmz/ibrae-auto-bridge/releases) y
ábrelo en el teléfono. Cada versión trae su SHA-256 y la huella del certificado de firma, que es la misma
en todas las versiones.

Los APK los compila y firma GitHub Actions desde el código de este repo, con una atestación de
procedencia que puedes comprobar:

```bash
gh attestation verify IBRAE-Link-<versión>.apk --repo ibrarmz/ibrae-auto-bridge
```

¿Prefieres compilarla tú? Sigue [BUILDING.md](BUILDING.md) y fírmala con tu propia clave. No podrás
instalarla encima de la versión oficial (tienen firmas distintas), solo en su lugar.

## Configuración (una sola vez)

La app te guía en el teléfono. Los pasos son:

1. Permite **notificaciones** y **micrófono**. La ubicación aproximada es opcional (solo modo noche).
2. Abre **Android Auto** con el botón *Abrir Android Auto* de la app. En los teléfonos nuevos no tiene
   ícono: vive en *Ajustes → Dispositivos conectados → Android Auto*.
3. Activa sus opciones de desarrollador: baja hasta *Acerca de* y toca **10 veces** *Información de la versión y
   los permisos* (en versiones anteriores de Android Auto se llama solo *Versión*).
4. Toca los tres puntos (⋮) y elige **Iniciar servidor unidad princ.** (en inglés, *Start head unit
   server*).
5. Conecta el teléfono al USB del coche y elige **IBRAE Link** y **Siempre**.

## Si algo falla

| Qué pasa | Qué hacer |
|---|---|
| La app dice que **falta un toque** | Android Auto pausa su servidor al reiniciar el teléfono. Toca la notificación y luego ⋮ → *Iniciar servidor unidad princ.* |
| Se queda en **«Iniciando…»** o Android Auto no responde | En Android Auto: ⋮ → *Detener serv. unidad principal* y luego *Iniciar servidor unidad princ.* Si sigue igual: *Ajustes → Apps → Android Auto → Forzar detención*. |
| **El coche no muestra nada** al conectar | Conecta el teléfono cuando la pantalla del coche ya esté encendida: si el coche arranca con el teléfono conectado, casi nunca responde. Si pasa, a los 20 s el teléfono te avisa con sonido: desconecta el cable del teléfono y vuelve a conectarlo. |
| «**Pausa de seguridad, vuelve en breve**» al buscar en Spotify u otra app | Es el límite de Android Auto mientras manejas. Usa la voz («Hey Google, pon…»), o activa *Ajustes → Quitar la pausa de seguridad al estar detenido* para que se quite cuando el GPS ve el coche parado. |
| Se abre la **app QDLink** en lugar de esta | *Ajustes → Apps → QDLink → Abrir de forma predeterminada*, borra la opción, reconecta y elige IBRAE Link. |
| **No hay sonido** o se pausa solo | Comprueba que el teléfono ya esté conectado por Bluetooth al coche antes de dar play. |

En la app, *Ayuda* tiene estas respuestas con un botón directo a Android Auto.

## Límites conocidos

- Usa el modo desarrollador de Android Auto, que **no es una función oficial**: una actualización de
  Android Auto podría romperlo.
- **Solo QDLink por cable.** CarbitLink, EasyConnection y la conexión inalámbrica del proyecto original se
  quitaron a propósito.
- Probado a fondo en un solo teléfono y un solo coche. Si lo pruebas en otro, cuéntanos cómo te fue (ver
  abajo).

## Coches probados

| Marca | Modelo | Año | Teléfono | Android | IBRAE Link | Resultado |
|---|---|---|---|---|---|---|
| Geely | Emgrand | 2026 | Samsung Galaxy S24+ | 17 | 1.0.0-beta.4 | Funciona: video, toque, audio y micrófono |

¿Lo probaste en otro coche o teléfono? Cuéntanos cómo te fue, aunque no haya funcionado:

- **[Formulario de 2 minutos](https://forms.gle/e39B912mC5NH6uZJA)**, sin cuenta ni datos personales.
- O en el hilo **[¿Funciona en tu coche?](https://github.com/ibrarmz/ibrae-auto-bridge/discussions/1)** de
  GitHub Discussions.

Con tu permiso, tu coche se suma a esta tabla (sin tu nombre).

## Contribuir

Los reportes de coches y teléfonos probados valen tanto como el código. Lee
[CONTRIBUTING.md](CONTRIBUTING.md) antes de abrir un issue o un pull request, y **nunca publiques tus
registros sin revisarlos**: contienen la dirección Bluetooth y los identificadores de tu coche.

Para vulnerabilidades, usa el reporte privado que se describe en [SECURITY.md](SECURITY.md).

## Apoya el proyecto

IBRAE Link es libre y gratuito. Si te sirve, puedes apoyar su mantenimiento:

- [GitHub Sponsors](https://github.com/sponsors/ibrarmz)
- [Mercado Pago](https://link.mercadopago.com.mx/ibraelink) (México)

Las donaciones no desbloquean nada: la app es igual
para todos y nunca te las pide en el coche.

## Créditos y licencia

- **IBRAE Link:** modificaciones © 2026 ibrarmz.
- **[AA Bridge](https://github.com/alimorgaan/AA-Bridge)**, de Ali Morgan. IBRAE Link es una versión
  reducida y endurecida de AA Bridge.
- **[CarAALink](https://github.com/JObersi10/CarAALink)**, de JObersi10, en el que se basa AA Bridge.
- El certificado de unidad principal de Android Auto procede de
  [aasdk](https://github.com/opencardev/aasdk); ver [PROVENANCE.md](app/src/main/assets/aa/PROVENANCE.md).
- Tipografía [Archivo](https://github.com/Omnibus-Type/Archivo), con licencia SIL Open Font License,
  incluida en la app.

Distribuido bajo la [GPL-3.0](LICENSE). Si compartes el APK con otras personas, la GPL te obliga a
ofrecerles también el código fuente.

Android Auto es una marca de Google LLC. IBRAE Link no está afiliado a Google, a Neusoft (QDLink), a Geely
ni al autor de AA Bridge.

---

<details>
<summary><b>In English</b></summary>

IBRAE Link is an Android app that brings **Android Auto** to cars whose head unit only supports
**QDLink** (Neusoft) mirroring, over a **USB cable**. It is a stripped-down, security-hardened fork of
[AA Bridge](https://github.com/alimorgaan/AA-Bridge): no internet connections, no updater, no analytics,
an authenticated Android Auto peer and a verifiable build. Tested on a Galaxy S24+ with a Geely Emgrand
2026. The app is in Spanish and English. Build instructions: [BUILDING.md](BUILDING.md) (Spanish).
Licence: GPL-3.0.

Tried it in another car? Tell us how it went, even if it failed: [2-minute form](https://forms.gle/e39B912mC5NH6uZJA)
or the [Does it work in your car?](https://github.com/ibrarmz/ibrae-auto-bridge/discussions/1) thread.

</details>
