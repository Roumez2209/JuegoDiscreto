# Blackjack de Graph Syndicate

## Reglas y decisiones provisionales

El README del proyecto fija la entrada en **20 fichas**, las decisiones de pedir o plantarse y la derrota al superar 21. En la documentación revisada no aparece un original matemático que fije los demás detalles. La variante básica se configura con BlackjackRules: entrada, umbral de la casa y tres pagos brutos. Los valores iniciales requieren confirmación del equipo.

| Resultado | Premio bruto | Cambio neto desde antes de entrar |
|---|---:|---:|
| Victoria | 40 | +20 |
| Empate | 20 | 0 |
| Derrota | 0 | −20 |

No hay apuestas adicionales, seguro, división ni doblaje. Un 21 inicial solo ofrece **Plantarse**. Vale igual que otro 21, sin prima ni prioridad. La casa no inspecciona su carta oculta para cerrar al inicio. Al plantarse el jugador, la casa revela, pide por debajo de 17 y se planta también en 17 suave. Si el jugador se pasa, termina inmediatamente: se muestran las cartas ya repartidas y la casa no roba. Si ambos quedan con la misma puntuación válida, empatan.

## Matemáticas para explicar en clase

La baraja es el producto cartesiano de 13 rangos y 4 palos: 52 pares distintos. PokerDeck quita cada carta repartida del conjunto disponible. Así, después de sacar un as concreto quedan 51 cartas y solo tres ases. La semilla fija el recorrido para poder repetir una prueba.

La puntuación suma los rangos numéricos y asigna 10 a J, Q y K. Cada as empieza en 11. Mientras el total pase de 21 y quede un as contado como 11, se restan 10. Con A, A y 9 se pasa de 31 a 21; con A, A, A y 10 se pasa de 43 a 13. Esto conserva el mejor total válido o, si todas las alternativas se pasan, el total mínimo.

Entre puntuaciones válidas se usa el orden de los enteros. Una mano de 19 supera a una de 18; dos manos distintas de 18 empatan. Pasarse se resuelve antes de comparar: 5 vence a una casa que llegó a 22. GameSession cobra una vez al moverse y acredita una vez al finalizar. Por ejemplo, con 50 fichas, entrar deja 30 y ganar deja 70.

## Integración y revisión en Windows

La ruta inicial es Inicio → Ruleta → Blackjack. Hay que terminar Ruleta y conservar 20 fichas. Desde Blackjack se puede regresar a Ruleta o repetir por el lazo pagando otra entrada. Póker requiere pasar por Ruleta. Para viajar al Oráculo hacen falta las tres mesas completadas y saldo para su arista.

Desde el worktree de Blackjack con Java 21:

```powershell
.\gradlew.bat :lwjgl3:run
.\gradlew.bat :domain:test :core:test build
.\tools\blackjack-visual-test\run.ps1
```

El último comando prueba Pedir, el doble envío sobre el mismo botón, Plantarse, Ver resumen y Volver al mapa con una sesión real. Guarda capturas del tapete, el desenlace y la mesa final en build/blackjack-visual. Tras la última carta, una victoria o derrota abre la misma presentación de personaje y mascota que Ruleta. Volver a las cartas permite inspeccionar la mano. En empate el resumen es manual. El lanzador desactiva el dispositivo de audio. La partida normal utiliza los efectos de cartas y de resultado del mezclador compartido. El modo de movimiento reducido muestra las cartas directamente.
