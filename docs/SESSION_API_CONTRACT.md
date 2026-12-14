# Contrato Java de sesión — S1-06

Los tipos de sesión están en `com.graphsyndicate.domain`. `core` consume el dominio mediante `implementation project(':domain')`. El lanzador `lwjgl3` depende de `core` y recibe el dominio al ejecutar la aplicación.

| Tipo | Responsabilidad |
| --- | --- |
| `GameApi` | Punto de entrada para consultar el mapa y el saldo, moverse, iniciar una ronda y enviar acciones desde LibGDX. |
| `GameSession` | Implementa `GameApi`. Valida el movimiento y la fase, administra el cobro y la devolución, genera semillas y recupera la sesión ante fallos. |
| `TableFactory` | Crea una nueva instancia de `InspectableTable` para cada entrada aceptada o devuelve `null` si el tipo está indisponible. |
| `Table` | Ejecuta las reglas del minijuego, valida las acciones y comunica la finalización y el premio bruto. |
| `InspectableTable` | Extiende `Table` con `view()`, que publica los datos visibles y las opciones de acción para la pantalla. |

## API para LibGDX

| Firma | Resultado y uso |
| --- | --- |
| `GameState getState()` | Instantánea del vértice, saldo, mesas completadas, origen del bonus y racha. El conjunto de mesas es inmutable. |
| `GameStatus getGameStatus()` | Devuelve `IN_PROGRESS` en S1-06. `WON` y `LOST` quedan reservados para las reglas de fin de partida. |
| `List<MoveOption> getAvailableMoves()` | Lista inmutable de aristas voluntarias desde el vértice actual, incluidas las bloqueadas. Cada opción trae `destination()`, `cost()` en tokens, `enabled()` y `reason()` como `MoveStatus`. |
| `MoveResult moveTo(Vertex destination)` | Valida el destino y crea la mesa antes de cobrar el peso de la arista. Un lazo permite repetir la mesa con una entrada nueva. |
| `RoundPhase getRoundPhase()` | Devuelve `NONE`, `READY`, `ACTIVE` o `FINISHED`. |
| `StartResult startRound()` | Arranca la mesa del vértice actual con el importe ya pagado y la semilla que obtiene la sesión. |
| `ActionResult playAction(PlayerAction action)` | Delega el objeto de acción a la mesa activa. Si la acción cierra la ronda, registra la mesa y acredita la devolución bruta que informa `Table.payout()`. |
| `RoundView getRoundView()` | Devuelve la vista de la ronda activa o la última vista finalizada. Devuelve `null` en `NONE` y `READY`. |

## Fases y economía

| Fase | Transición |
| --- | --- |
| `NONE` | En `START`, un movimiento válido cobra la entrada y pasa a `READY`. |
| `READY` | `startRound()` pide una semilla, inicia la mesa que se creó durante el movimiento y pasa a `ACTIVE`. Se conserva el saldo posterior al movimiento. |
| `ACTIVE` | `playAction(action)` actualiza la vista al aceptar la acción. La aceptación de una acción final liquida la ronda y pasa a `FINISHED`. |
| `FINISHED` | La vista final queda disponible. Un movimiento válido prepara otra ronda y limpia la vista anterior. |

La sesión rechaza movimientos voluntarios mientras hay una ronda pendiente o activa. `SLOT` usa el código específico `BONUS_NOT_ALLOWED` y queda fuera de las opciones del mapa. El bonus conserva su lugar en el grafo y su integración por evento y retorno queda para la tarea del bonus.

La liquidación suma el premio **bruto** al saldo reducido por la entrada. Una ronda terminada cuenta en `playedTables()` incluso con devolución cero. Se habilita el acceso a Oráculo al completar Ruleta, Póker y Blackjack, y se aplican también la arista y el saldo exigidos por el grafo. La racha sube si la mesa declara `RoundOutcome.WON` y vuelve a cero con los demás resultados finales. La sesión serializa las operaciones sobre una misma instancia para que dos acciones de cierre acrediten, como máximo, una devolución.

## Resultados tipados

Usa `status()` para decidir qué hace la pantalla. Usa `message()` para mostrar el motivo. Un rechazo normal conserva saldo, lugar, fase y vista.

| Resultado | Códigos que devuelve la sesión |
| --- | --- |
| `MoveResult(status, message)` | `SUCCESS`, `INVALID_DESTINATION` para `null`, `BONUS_NOT_ALLOWED`, `ROUND_NOT_STARTED`, `ROUND_IN_PROGRESS`, `NO_EDGE`, `INSUFFICIENT_TOKENS`, `ORACLE_LOCKED`, `TABLE_UNAVAILABLE`, `TABLE_ERROR`. `success()` corresponde a `SUCCESS`. |
| `StartResult(status, message, round)` | `STARTED`, `NOT_AT_TABLE`, `ROUND_ALREADY_ACTIVE`, `ROUND_ALREADY_FINISHED`, `TABLE_ERROR`. `success()` corresponde a `STARTED`. |
| `ActionResult(status, message, finished, paidOut, round)` | `ACCEPTED`, `NO_ACTIVE_ROUND`, `INVALID_ACTION` para `null` en fase activa, `REJECTED_BY_TABLE`, `TABLE_ERROR`. `accepted()` corresponde a `ACCEPTED`. |

El movimiento evalúa destino nulo, prohibición de SLOT, fase de ronda, existencia de arista, saldo y desbloqueo del Oráculo en ese orden. Después comprueba la disponibilidad de la mesa. `getAvailableMoves()` y `canMoveTo()` consultan las reglas de movimiento sin crear mesas. Una ruta habilitada puede fallar al intentar crear la mesa. La disponibilidad de una fábrica inyectada se confirma en `moveTo()`. El constructor sin fábrica marca las rutas elegibles con `TABLE_UNAVAILABLE`.

`StartResult.round()` y `ActionResult.round()` contienen la vista disponible después de la solicitud, incluida la vista anterior en un rechazo. `moveTo()` devuelve `TABLE_UNAVAILABLE` cuando la fábrica carece de la mesa. Si falla la creación o la comprobación del tipo, devuelve `TABLE_ERROR`. Ambos resultados conservan el saldo, la posición, la fase y la vista porque ocurren antes del cobro. `StartStatus.TABLE_UNAVAILABLE` sigue declarado en el enum, pero `startRound()` ya recibe una mesa preparada y devuelve los códigos de la tabla.

`ActionResult.finished()` indica si **esa acción** terminó la ronda. `paidOut()` indica los tokens acreditados por la acción. Vale cero si la acción se rechaza, deja la ronda activa o la mesa informa devolución cero.

## Recuperación ante un fallo de mesa

Antes de cobrar, la sesión guarda el vértice, la fase y la vista anteriores en un checkpoint. Si una mesa falla al iniciar, procesar una acción, producir su vista o calcular el premio, la sesión registra la causa, descarta la mesa, devuelve la entrada una sola vez y restaura esos tres datos. Se mantienen la racha y las mesas completadas. El resultado es `TABLE_ERROR` y su `round()` contiene la vista restaurada o `null` si se vuelve a `START`.

En un `ActionResult` con `TABLE_ERROR`, `finished()` es `false` y `paidOut()` es cero. `RoundView.finished()` describe la ronda que muestra esa vista. Si Póker falla tras una ronda completada de Ruleta, `result.finished()` es `false` y `result.round().finished()` es `true` porque la vista restaurada corresponde a Ruleta. La entrada devuelta ya aparece en `getState().tokens()`. Para reintentar, el jugador puede volver a elegir una ruta y crear una mesa nueva mediante `moveTo()`.

## Semillas de ronda

Cada sesión normal obtiene las semillas de su propio `Random`. Un intento de inicio solo solicita una semilla en `READY`. Las pruebas del paquete de dominio pueden pasar un `LongSupplier` conocido al constructor de `GameSession`. La mesa sigue recibiendo su semilla en `Table.start(int stake, long seed)`.

Si falla el proveedor, `startRound()` devuelve `TABLE_ERROR` y se recupera la entrada. Si la mesa ya recibió una semilla y luego falla, un nuevo inicio manual solicita el siguiente valor del proveedor.

## Vistas y acciones

- `RoundView` contiene `table()`, `title()`, `message()`, `finished()`, `outcome()`, `items()` y `actions()`. La sesión actualiza la vista al aceptar una transición o al recuperar el estado anterior tras un fallo.
- `ViewItem(id, label, value, kind)` contiene campos listos para dibujar. `ViewKind` ofrece `TEXT`, `CARD`, `NUMBER`, `SYMBOL` y `LOGIC`. `value()` es texto de presentación. Una carta oculta se representa con `HIDDEN` y su reverso.
- `ActionOption(action, label)` trae la etiqueta del botón y el objeto inmutable `PlayerAction`. El controlador del botón envía `option.action()` a `playAction()`. La mesa ofrece las acciones que corresponden a su estado.
- `RoundOutcome` publica `PENDING` durante la ronda y un resultado final de la mesa al cierre. El demo usa `DEMO`. Las mesas reales podrán informar `WON`, `LOST`, `DRAW` o `FOLD`.

## Implementar un minijuego

`TableFactory.create(TableType type)` devuelve una instancia nueva de `InspectableTable` para cada ronda, o `null` si la mesa todavía está indisponible. La sesión registra una excepción de la fábrica o un fallo al verificar el tipo y devuelve `TABLE_ERROR` antes de cobrar la entrada. El constructor `GameSession(Graph)` usa una fábrica sin mesas. Para jugar se inyecta `GameSession(Graph, TableFactory)`.

`InspectableTable extends Table` añade `RoundView view()` al contrato existente.

```java
TableType type();
void start(int stake, long seed);
boolean isFinished();
int payout();
TurnResult act(PlayerAction action);
```

- `start` recibe la entrada ya pagada y deja una ronda activa con una vista inicial. La finalización ocurre a través de una acción aceptada.
- `act` valida y procesa acciones del minijuego. Si devuelve `accepted() == false`, conserva su estado y la ronda sigue abierta. Para una acción aceptada, `TurnResult.finished()`, `isFinished()` y `view().finished()` coinciden.
- `payout()` devuelve una cantidad bruta no negativa al finalizar. La suma con el saldo debe caber en `int`. Una fábrica con tipo incorrecto, banderas de fin inconsistentes o una devolución fuera de rango se trata como error de implementación.
- `view()` publica únicamente datos visibles y acciones inmutables. La mesa conserva internamente la baraja, el generador de azar, la solución y demás información privada. Una vista final ofrece una lista de acciones vacía.

## Alcance actual

- `DemoTableFactory` entrega mesas temporales con datos fijos. Una acción válida termina la ronda con resultado `DEMO` y devuelve la entrada completa. Sus acciones y campos visibles sirven para prototipar las pantallas.
- `RouletteRules` ya implementa las reglas de Ruleta y su catálogo de 49 apuestas. La adaptación de esas reglas a una `RouletteTable` real sigue pendiente. Las mesas reales definirán sus propias acciones y datos visibles mediante `RoundView`.
- SLOT utiliza una mesa real con entrada gratuita y un solo giro. La sesión puede preparar el bonus mediante una política interna y devuelve al jugador a su origen. La política predeterminada queda desactivada mientras se define la regla oficial. Consulta las [transiciones y reglas terminales](SESSION_ENDGAME.md).

La [guía para Claude](CLAUDE_FRONTEND_HANDOFF.md) muestra el flujo de LibGDX de principio a fin.
