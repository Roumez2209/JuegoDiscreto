# Reglas globales de la sesión

`GameSession` conserva la fase de la ronda y el estado global por separado. El registro de mesas completadas cambia al liquidar una ronda con resultado válido. Ganar, perder o empatar en Ruleta, Póker y Blackjack cuenta para abrir el Oráculo. El requisito se evalúa junto con la conexión y el coste del grafo. El conjunto del estado público es una copia inmutable y un lazo de repetición agrega el mismo vértice al conjunto.

| Evento | Transición |
| --- | --- |
| Movimiento voluntario aceptado | De `NONE` o `FINISHED` a `READY`. Se cobra la entrada y se conserva un punto de restauración. |
| Inicio de ronda | De `READY` a `ACTIVE`. La mesa recibe la entrada ya pagada y una semilla. |
| Acción rechazada | La fase, el saldo y la vista previa se conservan. |
| Resolución aceptada | Se acredita el premio bruto una vez y se cierra la ronda. Si la política interna autoriza SLOT, la sesión queda en `READY` para ese bonus. |
| Error técnico | Se descarta la mesa y se restaura el punto inmediatamente anterior a la entrada en esa mesa. |
| Victoria del Oráculo | `GameStatus.WON`, con prioridad sobre la evaluación de derrota. |
| Sin rutas voluntarias legales y pagables | `GameStatus.LOST` cuando la sesión está estable. |

## SLOT

**Dependencia pendiente:** la condición oficial de activación se definirá en una tarea posterior. La política de producción permanece desactivada. Mostrar las aristas del bonus en el modo Matemático no activa el evento.

La política inyectable dentro del dominio se consulta una vez después de liquidar una ronda de Ruleta, Póker o Blackjack. Su valor predeterminado desactiva el evento hasta que se defina una regla oficial de activación. La política y la fábrica se pueden controlar en pruebas. SLOT sigue siendo un destino excluido de las operaciones de movimiento voluntario.

Tras autorizar el bonus, se conserva `bonusOrigin` y se entra a SLOT con coste cero. El resultado de la acción que terminó la ronda principal aún contiene la vista final de esa ronda. La siguiente consulta de sesión indica SLOT en `READY`, y `startRound()` abre el bonus. Las fases `READY` y `ACTIVE` bloquean los desplazamientos. Al terminar, se acredita el premio bruto del bonus y se regresa al vértice de origen en `FINISHED`. La vista final corresponde al bonus y `bonusOrigin` se limpia. La racha conserva el resultado de la ronda principal.

Si falla la preparación, la sesión conserva la liquidación principal y evalúa el final de la partida en el origen. Si falla el inicio o la ejecución de SLOT, el punto de restauración corresponde a la ronda principal ya liquidada. El reembolso de ese punto es cero. El estado vuelve a la mesa y a la vista de esa ronda.

## Economía y final de partida

Para una ronda liquidada, `saldoFinal = saldoInicial − entrada + premioBruto`. Entrar cobra una vez, iniciar y actuar durante la ronda conservan el saldo, y la resolución aplica únicamente el premio bruto. Un premio negativo o que desborde el saldo causa un error técnico y activa la restauración. Durante la recuperación normal se devuelve solo la entrada actual. Una derrota legítima cierra la ronda sin devolución adicional.

La evaluación de derrota usa las mismas reglas de ruta que el movimiento. Cuenta lazos legales pagables y excluye SLOT. Se ejecuta al crear la sesión, al terminar una ronda y al restaurar una entrada fallida. Se difiere durante una ronda pendiente o activa, incluidos los bonus. Los estados terminales rechazan operaciones que reabran rondas y permiten consultas del estado final. Tras una derrota, las opciones del mapa conservan los motivos de bloqueo y ninguna queda habilitada.
