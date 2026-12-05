# Contribuir a IBRAE Link

Gracias por ayudar. Lo que más sirve, en orden:

1. **Reportar tu coche y tu teléfono**, funcione o no. Usa la plantilla *Reporte de compatibilidad*.
2. **Reportar fallos** con pasos claros. Usa la plantilla *Algo no funciona*.
3. **Pull requests** pequeños y con una sola idea.

## Antes de compartir registros

Los registros (*Ayuda → Enviar registros*) contienen la **dirección Bluetooth** del coche, sus
identificadores y el modelo de tu teléfono. Antes de adjuntarlos a un issue público, ábrelos y reemplaza
esos datos, o pide por el issue otra forma de enviarlos.

## Reglas del código

- **Nada de red externa.** La app no se conecta a Internet y así debe seguir. Un PR que añada una
  conexión, analítica, anuncios o un actualizador no se acepta.
- **Solo QDLink por cable.** CarbitLink y la conexión inalámbrica se quitaron a propósito.
- **Protocolo con evidencia.** Cada dato del protocolo QDLink o de Android Auto debe venir de una captura,
  un log o el código de aasdk, citado en un comentario. Lo que no esté confirmado se marca `UNKNOWN`.
- **Lógica comprobable.** Las decisiones van en funciones puras con pruebas JVM (`app/src/test`), como en
  `ui/AppState.kt` o `LinkPolicyTest`.
- **Licencia.** Todo el código es GPL-3.0. Marca tus cambios en archivos heredados con un comentario
  `IBRAE Link (fecha): …` y añade una fila a [CHANGES-IBRAE.md](CHANGES-IBRAE.md).
- **Dependencias.** Si cambias alguna, regenera `gradle/verification-metadata.xml` con
  `./gradlew --write-verification-metadata sha256` y revisa la diferencia en el PR.
- **Textos.** Cortos y claros, en inglés (`values`) y español (`values-es`).

## Compilar y probar

Sigue [BUILDING.md](BUILDING.md). Antes de abrir el PR:

```bash
./gradlew testDebugUnitTest assembleDebug
```

Los mensajes de commit son una frase en imperativo que describe el comportamiento, por ejemplo
*«Release the USB link once when the car never starts video»*.

## Seguridad

Las vulnerabilidades no van en issues públicos: ver [SECURITY.md](SECURITY.md).
