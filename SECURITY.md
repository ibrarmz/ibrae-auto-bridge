# Seguridad

## Reportar una vulnerabilidad

**No abras un issue público.** Usa el reporte privado de GitHub:
[Reportar una vulnerabilidad](https://github.com/ibrarmz/ibrae-auto-bridge/security/advisories/new).

Incluye qué versión o commit usaste, los pasos para reproducirlo y qué puede hacer alguien que lo
aproveche. Si adjuntas registros, quita antes la dirección Bluetooth y los identificadores de tu coche.
Responderé en cuanto pueda; este es un proyecto de una sola persona, sin plazos garantizados.

Solo se corrige la versión más reciente (la rama `main`).

## Qué protege IBRAE Link y qué no

**Protege:**

- **Sin red externa.** La app no abre ninguna conexión fuera del teléfono. El permiso `INTERNET` existe
  solo porque Android lo exige para hablar con Android Auto en `127.0.0.1`.
- **Autenticación de Android Auto.** El certificado del otro extremo debe estar firmado por la CA
  «Google Automotive Link» (SHA-256 `49:E5:2E:FC:13:AD:2E:D0:9F:20:4C:3B:10:69:8B:D8:4B:B7:10:5F:51:05:58:AA:14:B8:11:9A:5C:4A:D1:7F`).
  Una app que se haga pasar por el servidor de Android Auto no recibe micrófono, toques ni video.
- **Cadena de suministro.** Gradle y todas las dependencias se verifican por SHA-256; las acciones de CI
  están fijadas por commit.
- **La pausa de seguridad solo se quita estando detenido.** Con la opción activada, IBRAE Link le dice a
  Android Auto que el coche está parado solo después de 5 s por debajo de 3.6 km/h según el GPS, y vuelve a
  restringir en cuanto pasa de 7.2 km/h o el GPS deja de responder. Nunca lo hace mientras te mueves.
- **Registros locales y acotados.** Como máximo 5 archivos de 4 MiB en la carpeta privada de la app; sin
  copia a Descargas desactivada por defecto; sin número de serie del accesorio USB.

**No protege:**

- **Contra quien extraiga la llave de Android Auto.** La llave del certificado de Android Auto viene en
  cada instalación de Android Auto; alguien con acceso a ella podría pasar la comprobación.
- **El certificado de unidad principal es público.** `assets/aa/headunit.*` es la credencial que
  distribuye aasdk ([PROVENANCE.md](app/src/main/assets/aa/PROVENANCE.md)). No es un secreto: Android Auto
  la exige. Google podría revocarla.
- **Las builds debug no son para uso diario.** Se firman con una clave pública (`app/debug.keystore`, a
  propósito, para que la CI y las compilaciones locales coincidan) y llevan otro identificador
  (`mx.ibrae.autobridge.debug`). Usa una build release firmada con tu propia clave ([BUILDING.md](BUILDING.md)).

## Estado de la auditoría

IBRAE Link parte de una auditoría de seguridad de AA Bridge 1.3.0 (commit `dcc80da`). Detalle de cada
cambio en [CHANGES-IBRAE.md](CHANGES-IBRAE.md).

| Hallazgo | Severidad | Estado |
|---|---|---|
| V-01 Sesión TLS con Android Auto sin autenticar al otro extremo | Media | **Corregido:** el certificado debe estar firmado por Google Automotive Link |
| V-02 Actualizador sin verificación propia de integridad ni firma | Media | **Eliminado:** ya no hay actualizador ni permiso para instalar apps |
| V-03 Keystore de depuración público | Media (condicional) | **Mitigado:** las builds debug tienen otro identificador; las release se firman con tu clave |
| V-04 Ganchos de depuración en la actividad exportada | Baja | **Corregido:** solo existen en builds debug y solo escuchan en `127.0.0.1` |
| V-05 Receptor exportado de «descarga completada» | Baja | **Eliminado** con el actualizador |
| V-06 Registros sin límite, con identificadores, copiados a Descargas | Baja | **Corregido:** límite de 5 archivos, copia a Descargas desactivada por defecto, sin número de serie |
| V-07 Seguimiento de ubicación innecesario | Baja | **Corregido:** ubicación aproximada opcional para el modo noche. La precisa solo se pide si activas *Quitar la pausa de seguridad al estar detenido*, se usa solo durante la conexión y solo para saber si el coche está parado; nunca se guarda ni se registra |
| V-08 Servidores Wi-Fi Direct en todas las interfaces | Baja | **Eliminado:** no hay conexión inalámbrica |
| I-01 Permisos sobrantes | Info | **Corregido** |
| I-02 Clave de unidad principal embebida | Info | **Aceptado:** es pública y Android Auto la exige |
| I-03 Mantener la duplicación activa cuando el coche la vigila | Info | **Aceptado:** sin esto el coche corta la imagen |
| I-04 Avisos de donación del original | Info | **Eliminado** |
| I-05 Cadena de suministro | Info | **Corregido:** SHA-256 de Gradle y dependencias, acciones fijadas |
| I-06 Consulta de actualizaciones con metadatos del teléfono | Info | **Eliminado** |
| I-07 Robustez de los analizadores | Info | Positivo: tamaños de trama acotados |
| I-08 Registros del autor original en el historial de git | Info | Heredado de AA Bridge; no contiene secretos ni datos de usuarios de IBRAE Link |
