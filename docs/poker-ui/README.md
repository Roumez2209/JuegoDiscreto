# Mesa de Póker

La pantalla utiliza el recorrido habitual de Graph Syndicate. Desde el mapa, entra en Ruleta, resuelve la ronda y selecciona Póker cuando el saldo permita el viaje. Para revisar directamente el tablero y las decisiones de presentación, el lanzador de pruebas de escritorio llega a la mesa con la fábrica demo existente.

## Revisar en Windows

Abre el worktree de la rama `poker-front` y configura `JAVA_HOME` con un JDK 21. Desde su raíz:

```powershell
.\gradlew.bat :lwjgl3:run
```

Para repetir la validación y generar las capturas locales con OpenGL:

```powershell
.\gradlew.bat build
.\tools\poker-visual-test\run.ps1
```

Las capturas provienen de `TableScreen` y de su skin real. El lanzador dibuja a un framebuffer en seis tamaños, activa el botón de retirada de Scene2D y comprueba el regreso al mapa. Los doce PNG quedan en `build/poker-captures`. El audio del lanzador está desactivado.

![Mesa activa a 1280 por 720](mesa.png)

![Premio oficial de la demostración y regreso al mapa](resultado-demo.png)

## Responsabilidades

- `PokerCardActor` presenta el rango y dibuja el palo con regiones del skin compartido. Los valores ocultos o desconocidos se representan con el reverso del atlas. Solo se crean actores para posiciones publicadas.
- `PokerRoundRenderer` dispone los tres grupos de cartas, recibe las opciones de la vista y entrega el mismo objeto elegido a la pantalla. La animación usa acciones de Scene2D. Con movimiento reducido habilita las opciones y entrega el resultado inmediatamente.
- `TableScreen` llama a `SessionController.act` una vez por decisión, rehabilita los botones tras un rechazo normal y utiliza el manejo existente de errores y navegación. La presentación final usa el pago de la sesión, su saldo y sus reacciones. Los datos de una casa oculta siguen cubiertos incluso con una ronda terminada.
- `GraphSyndicateGame` registra el renderer para Póker. `GameApiFactories.casinoTables()` continúa proporcionando la mesa demo para este tipo en la base del PR #17.

## Acuerdo pendiente con el backend

La demo publica `player.card.0 = AS`, `player.card.1 = 7H`, `house.card.0 = HIDDEN` y las opciones Continuar y Retirarse. Su resultado es DEMO y devuelve la entrada incluso al retirarse. Una posición vacía en la captura significa que la vista no publicó una carta para ella.

| Momento | Datos que debe publicar la futura mesa |
| --- | --- |
| Inicio | Dos cartas visibles del jugador, dos posiciones ocultas de la casa, dos comunitarias visibles y las opciones permitidas. |
| Continuación | La tercera carta de cada grupo y la visibilidad autorizada de las privadas. Para mostrar la mejor mano, publicar su descripción visible en un elemento de texto. |
| Retirada | Resultado FOLD y visibilidad individual de cada carta según las reglas acordadas. |
| Liquidación | La sesión devuelve `paidOut` en el resultado oficial. La UI utiliza el importe recibido, incluso cuando es cero. |

**Convención propuesta para acordar con el equipo:** extender los identificadores de la demo con índices 0–2 y `community.card.N`. La vista debe usar `ViewKind.CARD`; el valor visible se presenta con rango y palo (S, H, D, C). `HIDDEN` representa una carta ya repartida. La categoría de la mejor mano puede publicarse como texto; señalar tres cartas concretas requeriría identificar esas posiciones en la vista. Confirmar estos detalles al integrar la fábrica real de Póker. La UI no depende de las clases de baraja o evaluación.

## Validación de esta rama

Build de Java 21 completado. Pasaron 91 pruebas de dominio y 51 de core. Las comprobaciones de escritorio adicionales ejercitan la identidad de la opción enviada, el bloqueo del doble envío, la rehabilitación de los controles, el ritmo de movimiento reducido, las caras confirmadas y la privacidad tras retirada. Se renderizaron ronda activa y resultado demo a 1024×768, 1280×720, 1366×768, 1920×1080, 1920×1200 y 2560×1440.

Los estados de continuación con cartas comunitarias y revelación se ejercitaron con vistas de prueba. Quedan pendientes la partida de extremo a extremo con la futura mesa real, su catálogo definitivo de datos visibles y la escucha de efectos de audio en una sesión interactiva.
