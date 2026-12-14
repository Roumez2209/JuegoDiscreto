# Texas Hold’em mano a mano

La mesa de Póker del escritorio usa `HoldemTable`. El contrato antiguo de tres cartas permanece disponible para sus consumidores y pruebas históricos. `GameSession` conserva el saldo global, descuenta la entrada de 25 fichas y acredita el premio bruto una sola vez. Una mano con error técnico sigue el mecanismo de restauración de la sesión.

## Mano y apuestas

Cada participante recibe dos cartas privadas de una baraja estándar de 52 cartas. La ciega pequeña es 1 ficha, la grande es 2. El botón paga la ciega pequeña y actúa primero preflop. El otro asiento actúa primero tras revelar el flop. El botón alterna al liquidar cada mano de la misma sesión.

La mesa quema una carta antes de revelar el flop, el turn y el river. Las rondas cierran cuando ambos participantes han actuado desde la última subida y sus aportes están igualados. La apuesta inicial mínima es de 2 fichas y la subida mínima usa el incremento completo anterior. La interfaz ofrece solo los importes y acciones publicados por la mesa. Si una mano queda sin más apuestas posibles, el dominio revela las calles restantes y resuelve el showdown.

Cada jugador comienza con 25 fichas internas. Al cerrar la mano se devuelven los excedentes sin igualar y se adjudica el bote igualado o se divide en caso de empate. El stack restante del jugador es el premio bruto que recibe la sesión. Una retirada conserva las fichas que el jugador no comprometió. El total interno de ambos stacks y el bote es 50 fichas durante la mano. Esta liquidación sustituye al premio fijo de la mesa anterior.

## Evaluación y rival

El evaluador compara las 21 combinaciones de cinco cartas entre las siete disponibles. Ordena primero por categoría y luego por rangos decisivos y kickers. Trata A-2-3-4-5 como escalera de cinco alto y distingue la escalera real al presentar una escalera de color al as. Una mano puede estar formada enteramente por cartas comunitarias.

Los perfiles conservador, agresivo, calculador e impredecible alteran el umbral de pago, el tamaño de apuesta y la frecuencia de farol. El rival usa diez muestras acotadas de cartas desconocidas para aproximar su equidad y la compara con el precio de igualar. Recibe solo sus dos cartas, las comunitarias reveladas, el bote, el precio, su stack y el historial público. Su generador es reproducible e independiente del mazo real. Los perfiles representan estilos heurísticos de juego.

## Pantalla

El tablero usa el fieltro y los dorsos ya disponibles. Al avanzar una calle se reparten únicamente las cartas nuevas. El rival conserva sus dorsos hasta el showdown. La mesa publica etapa, ciegas, botón, bote, stacks, precio de igualar y acciones recientes. Se bloquea el envío hasta el final de la animación de reparto y una nueva entrada se canaliza por el lazo pagado de la sesión.

## Distribución y captura

La mesa reserva filas propias para los controles y deja que el tapete aproveche la altura restante. Las cartas del rival comparten fila con su retrato y stack. Las comunitarias comparten la zona del bote. El resumen usa un pie compacto y conserva el saldo global en la cabecera. El historial visible en la mesa mantiene las últimas dos acciones en una línea.

`bash tools/poker-visual-test/run.sh` abre el renderer real, juega manos predeterminadas y verifica los límites de botones y cartas en ocho tamaños. Las capturas y los escenarios de la introducción y del Oráculo se guardan en `build/poker-captures`.
