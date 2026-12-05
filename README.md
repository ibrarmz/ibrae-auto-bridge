# IBRAE Auto Bridge

Android Auto en coches cuya pantalla solo admite duplicación **QDLink** (Neusoft), por **cable USB**.
Probado como objetivo: Samsung Galaxy S24+ con Geely Emgrand 2026.

IBRAE Auto Bridge es una versión reducida y endurecida de
[AA Bridge](https://github.com/alimorgaan/AA-Bridge) (Ali Morgan), que a su vez se basa en
[CarAALink](https://github.com/JObersi10/CarAALink) (JObersi10). Se distribuye bajo la misma licencia,
GPL-3.0. Los cambios respecto al original están en [CHANGES-IBRAE.md](CHANGES-IBRAE.md).

Código fuente: https://github.com/ibrarmz/ibrae-auto-bridge

## Qué hace

La app se ejecuta en el teléfono. Hacia el coche se presenta como un teléfono QDLink; hacia el Android
Auto del propio teléfono se presenta como una unidad principal (el "servidor de unidad principal" de
desarrollador de Android Auto, en `127.0.0.1:5277`). El vídeo de Android Auto se envía al coche por el
cable y los toques en la pantalla del coche vuelven a Android Auto.

**Privacidad:** la app no se conecta a Internet. No tiene actualizador, analítica, telemetría ni
anuncios. El único tráfico de red es local, hacia Android Auto en `127.0.0.1`. Los logs se quedan en el
teléfono y solo salen si tú los compartes.

## Qué necesitas

- Un teléfono Android 10 o posterior con Android Auto.
- Un coche cuya pantalla tenga QDLink.
- Un cable USB de datos.

## Instalación

No hay APK precompilado: se compila desde el código y se firma con tu propia clave. Consulta
[BUILDING.md](BUILDING.md).

## Configuración (una sola vez)

1. Permite notificaciones y micrófono. La ubicación aproximada es opcional y solo sirve para el modo noche.
2. Activa el modo desarrollador de Android Auto: en los ajustes de Android Auto, toca *Versión* 10 veces.
3. Inicia el servidor de Android Auto: toca ⋮ y luego *Start head unit server*.
4. Conecta el teléfono al puerto USB del coche y elige **IBRAE Auto Bridge** y **Siempre**.

## Si algo falla

- **"Android Auto needs a tap":** el servidor de Android Auto se detiene al reiniciar el teléfono. Toca la
  notificación y luego ⋮ → *Start head unit server*.
- **Se queda en "Starting…":** Ajustes → Apps → Android Auto → Forzar detención, y vuelve a iniciar el servidor.
- **Se abre la app QDLink en lugar de esta:** Ajustes → Apps → QDLink → Abrir de forma predeterminada,
  borra la opción, vuelve a conectar y elige IBRAE Auto Bridge.

## Límites conocidos

- El modo desarrollador de Android Auto no es una función oficial: una actualización de Android Auto puede romperlo.
- Solo QDLink por cable. CarbitLink/EasyConnection y la conexión inalámbrica del original se eliminaron a propósito.

## Apoya el proyecto

IBRAE Auto Bridge es libre y gratuito. Si te resulta útil, puedes apoyar su mantenimiento:

- [GitHub Sponsors](https://github.com/sponsors/ibrarmz)

Las donaciones son voluntarias y no desbloquean nada: la app es igual para todos. Dentro de la app solo
aparecen como enlaces en *Acerca de*; no hay avisos, ni nada en la pantalla del coche.

## Créditos y licencia

- IBRAE Auto Bridge: modificaciones © 2026 ibrarmz (GPL-3.0).
- [AA Bridge](https://github.com/alimorgaan/AA-Bridge), de Ali Morgan (GPL-3.0).
- [CarAALink](https://github.com/JObersi10/CarAALink), de JObersi10.
- El certificado de unidad principal de Android Auto procede de [aasdk](https://github.com/opencardev/aasdk);
  ver [PROVENANCE.md](app/src/main/assets/aa/PROVENANCE.md).

GPL-3.0, ver [LICENSE](LICENSE). Si distribuyes el APK a otras personas, la GPL te obliga a ofrecerles
el código fuente correspondiente.

Android Auto es una marca de Google LLC. IBRAE Auto Bridge no está afiliado a Google, a Neusoft (QDLink)
ni al autor de AA Bridge.
