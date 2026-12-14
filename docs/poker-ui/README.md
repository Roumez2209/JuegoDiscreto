# Mesa de Póker

Desde el mapa, entra en Ruleta, resuelve la ronda y viaja a Póker cuando puedas pagar la entrada. La fábrica del casino crea una mesa real de cada juego.

## Leer el enfrentamiento

Cada lado recibe cuatro cartas propias: dos al empezar y dos al continuar. Con las tres comunitarias forma la mejor mano de tres cartas entre siete. Al continuar, la casa voltea primero las cartas que no usa y al final las decisivas; la cuarta carta del jugador llega boca abajo y se voltea de última, como carta sorpresa. Con movimiento reducido se presenta directamente la mesa final. **Saltar reparto** adelanta únicamente la animación.

Un trío propio en el enfrentamiento suma el **Bono Trío** de 25 fichas, se gane, se pierda o se empate, y la mesa muestra «¡TRÍO! +25». Retirarse nunca da bono. Si se pierde con la misma categoría y el mismo rango principal (Q-Q-9 contra Q-Q-A), la mesa muestra «¡Casi!».

Con animaciones activas, al compararse las manos las cartas marcadas saltan una tras otra. El trío suelta un estallido de chispas y un sello «¡TRÍO! +25»; el «casi» destella en rojo, sacude el tapete y estampa «¡CASI!». La mesa se queda un par de segundos antes del resultado, y **Saltar reparto** lo adelanta. Para verlos: semilla 13 (trío) y 34 (casi).

La mesa conserva las cartas repartidas. La franja dorada inferior marca la selección del jugador y la celeste superior la de la casa. Una comunitaria puede llevar ambas. El panel junto al tapete reúne las tres cartas de cada participante, la categoría y el resultado. Las manos empatadas reciben el mismo énfasis. Al retirarse, la casa permanece cubierta.

Al ganar o perder, la revelación de cartas da paso automáticamente a una presentación a pantalla completa. El personaje y su mascota reaccionan junto a las dos combinaciones, la explicación del resultado, el premio y el saldo. **Ver resumen** permite verla de nuevo desde la mesa. En empate o retirada abre el recibo. **Volver a las cartas** cierra el recibo y **Volver al mapa** sale de la mesa. Estas acciones pertenecen a la presentación.

![Ronda activa de Póker a 1280 × 720](mesa.png)

![Cartas reveladas y comparación a 1280 × 720](enfrentamiento.png)

![Resumen de una victoria de Póker a 1280 × 720](resumen.png)

## Datos utilizados

La vista de dominio publica las cartas mediante los identificadores player.card.N, house.card.N y community.card.N. Para cada participante publica la categoría y tres referencias a cartas en sus marcadores best.0, best.1 y best.2. PokerShowdown utiliza los criterios ordenados de PokerHandValue para generar player.best.description, house.best.description y showdown.reason. La pantalla muestra esos textos y utiliza las referencias para dibujar las cartas. El ganador y el pago proceden de la sesión.

## Ejecutar y verificar

Desde la raíz del proyecto con un JDK 21:

```powershell
.\gradlew.bat :lwjgl3:run
.\gradlew.bat :domain:test :core:test build
.\tools\poker-visual-test\run.ps1
```

El lanzador de pruebas recorre Ruleta y Póker con la fábrica del casino. Activa **Continuar**, abre y cierra el resumen y verifica que se conserva el estado de la sesión antes de volver al mapa. Genera capturas OpenGL de la mano inicial y del enfrentamiento en seis resoluciones dentro de build/poker-captures. Las semillas 3, 33 y 0 reproducen victoria, empate y derrota; la 13 gana con trío (+25) y la 34 pierde por poco («¡Casi!»). Un último recorrido se retira con la semilla 42. Cada recorrido verifica su pago y comprueba que el resumen conserva el saldo. La prueba de audio registra las llamadas al mezclador con silencio y con volumen reducido. El lanzador de escritorio desactiva los altavoces.

En Linux, con Java 21 en PATH, Bash, OpenGL y una sesión gráfica, ejecuta `bash tools/poker-visual-test/run.sh` desde la raíz. En CI puedes usar `xvfb-run -a bash tools/poker-visual-test/run.sh` con Mesa instalado. El recorrido incluye una captura de Ruleta y un rechazo controlado en Póker antes de continuar.
