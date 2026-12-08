# S2-06 · Ruleta europea

La [segunda iteración](ITERACION-2.md) documenta la repetición de rondas, el aumento del medallón y el ajuste del menú de Configuración.
## Auditoría e integración

La rama `feature/front-roulette` partió de `7ef4c3f` con el árbol limpio. Los cambios de mapa de S2-05 ya estaban en su historial. La fábrica de producción instalaba mesas de demostración y `TableScreen` mostraba las acciones con `GenericRoundRenderer`. `RouletteReveal` giraba un icono durante 2,15 s sin representar una casilla concreta.

`GameApiFactories.casinoTables()` crea una `RouletteTable` nueva por ronda y conserva `DemoTableFactory` para las demás mesas. `GraphSyndicateGame` sigue pasando el mismo `Graph` al mapa y a la fábrica de sesiones, y registra `RouletteRoundRenderer` para el tipo Ruleta. `TableScreen` conserva el ciclo de sesión, la navegación y la presentación emocional. La composición usa `DesignStage`, el fieltro y los marcos existentes, además de los sprites, fuentes y sonidos del proyecto.

## Contrato y ciclo de la apuesta

- `GameSession` cobra la entrada al aceptar el desplazamiento. El recibo conserva saldo previo, cargo y saldo posterior. La ruleta real valida un stake de 15. Con el grafo oficial, las rutas voluntarias que llegan a Ruleta cuestan 15. El cero de SLOT → Ruleta pertenece al grafo y SLOT sigue reservado al bonus.
- La sesión publica **49 opciones** en fase `ACTIVE`: 37 números, dos colores, dos paridades, tres docenas, dos mitades y tres columnas. El tapete coloca las opciones por tipo y usa `favorableNumbers()` para resaltar los números cubiertos por cada opción al pasar el cursor. El tapete ocupa el espacio a la derecha de la rueda. El cero queda separado, las docenas están rotuladas con nombre y rango, y las otras apuestas externas forman una fila propia. Las columnas C1 a C3 siguen el orden de las filas y muestran su nombre completo al pasar el cursor. El medallón emocional y la mascota se sitúan junto al estado de la ronda en la franja inferior. En una ronda terminada el tapete es de solo lectura.
- Seleccionar conserva el objeto `ActionOption` original y marca una ficha. Confirmar bloquea el tapete y envía ese objeto a `SessionController`, que pasa su acción a `GameApi.playAction()`. La interfaz no cobra la entrada ni calcula pagos potenciales.
- `RouletteTable` determina el número y el resultado. `GameSession` acredita el premio bruto. La animación recibe el elemento `result` de `RoundView`, conserva la confirmación bloqueada, y al aterrizar presenta número, color, apuesta, `RoundOutcome`, premio bruto y saldo final confirmado. El HUD y el recibo muestran el mismo saldo. La espera breve del modo reducido impide que un clic repetido sobre **Girar ruleta** active el botón que lo sustituye.
- Un rechazo mantiene la ronda activa cuando así lo indica el dominio. Se reactivan las opciones y se muestra el motivo en español. Un fallo técnico que devuelve al mapa conserva el estado restaurado por la sesión. El mapa de vuelta vuelve a consultar posición, saldo, mesas completadas y rutas. Reabrir una ronda terminada muestra su resultado sin repetir liquidación, animación ni reacción.
- Durante la selección el personaje adopta la expresión de concentración correspondiente. Al girar se reutiliza el seguimiento de bola para Tato y Luke. La reacción oficial aprovecha `CharacterEmotionWidget`, el resultado almacenado por `SessionController` y `ResultReactionOverlay`. El giro usa `BET_COMMIT`, `WHEEL_DRIVE`, `BALL_TICK` y `WHEEL_RESULT` del banco existente. Los clics de mascotas siguen disponibles. La música se conserva.

## Rueda y aterrizaje

Las 37 casillas siguen el orden europeo horario indicado en la tarea. Sus colores se consultan en el catálogo de `RouletteRules`. El cero verde es único. La rueda usa dos texturas procedurales generadas una vez y liberadas con el skin. La base representa madera y latón. El rotor lleva esmalte, separadores, carril interior y radios. Los números se dibujan horizontales con la fuente del proyecto. Las referencias aportaron las proporciones, el tapete y los materiales. No se incorporaron sus imágenes.

Cada sector ocupa `360 / 37` grados. Si el bolsillo tiene índice `i` y el rotor giró `r` grados, el centro visible está en `90 − i × (360 / 37) + r`. La base del dibujo y la prueba angular usan esa misma convención. El rotor gira en sentido opuesto a la bola y desacelera hasta orientar el número confirmado hacia arriba. La bola parte en el carril exterior, baja hacia el bolsillo y se detiene en su centro angular. Dura 5,35 segundos y en movimiento reducido se revela tras una guarda de 0,28 segundos sin recorrido. Redimensionar recalcula el centro y el radio en el actor, conservando el tiempo y el número confirmado.

## Archivos y recursos

- Nuevos en `core` — `RouletteRoundRenderer`, `RouletteBets`, `RouletteBetBoard`, `RouletteWheelArt`, `RouletteWheelGeometry` y `RouletteIntegrationTest`.
- Actualizados — `GraphSyndicateGame`, `GameApiFactories`, `SessionController`, `TableScreen`, `RouletteReveal`, `Hud`, `TokenIndicator`, `RouletteRevealTest` y el documento de arquitectura.
- Las texturas se generan por código. Los efectos sonoros, la tipografía y los sprites ya están versionados. Las capturas de este informe quedan fuera de los recursos de ejecución. `domain/` conserva las reglas y los pagos de la base `7ef4c3f`.

## Reproducción y revisión

```bash
./gradlew clean :domain:test :core:test :lwjgl3:build --console=plain
./gradlew :lwjgl3:run
java -jar lwjgl3/build/libs/GraphSyndicate-1.0.0.jar
git status --untracked-files=all
git ls-files --others --exclude-standard
git diff --check
git diff -- domain/
git diff --cached -- domain/
git diff 7ef4c3f -- domain/
git diff --stat
```

Desde IntelliJ IDEA, importa el proyecto Gradle con JDK 21 y ejecuta la tarea `:lwjgl3:run` en la ventana Gradle. Esta revisión ejecutó los comandos de Gradle y el JAR en escritorio. La acción desde la interfaz de IntelliJ queda para verificación manual.

En una nueva partida, elige Sexpeda o Dr. Humo. La taquilla entrega 50 fichas. Confirma **Viajar a Ruleta** y verifica el recibo de 15 y el saldo de 35. Selecciona un número, cambia a una apuesta externa y pulsa **Girar ruleta**. Comprueba que el saldo queda visible al revelarse el resultado, que la bola y la placa marcan el mismo número y que el mapa conserva el saldo y la ubicación. Repite con movimiento reducido y cambia el tamaño de la ventana durante un giro normal.

Las rondas de los otros minijuegos siguen siendo de demostración. El dominio actual conserva el estado global `IN_PROGRESS`. El pago potencial queda fuera de la presentación porque `RoundView` no lo publica antes de apostar. La evaluación manual de Ricardo es el cierre del cuarto criterio de aceptación.

## Resultado de validación

| Comprobación | Evidencia |
| --- | --- |
| Gradle y copia limpia | 91 pruebas de `domain` y 41 de `core`. Pasaron las 132 con cero fallos, errores u omisiones. La copia se exportó desde el índice de Git. |
| Rueda y tapete | `RouletteRevealTest` verifica orden, colores, aceleración y aterrizaje para los 37 números. `RouletteIntegrationTest` compara los 49 controles con las opciones publicadas y verifica que sus áreas no se superponen. |
| Contrato y economía | Las pruebas conservan la identidad de la opción seleccionada, ejercen reintentos, victoria y derrota, y comparan el cargo, el pago y el estado con la sesión. También comprueban independencia entre sesiones y el comportamiento de las demás mesas. |
| Escritorio | Se ejecutó el flujo de taquilla, mapa, recibo, rueda y retorno al mapa en X11. El escenario controlado usó una semilla fija solo en el arnés de prueba. El número 14 apareció bajo la bola. La victoria dejó 575 fichas y la derrota dejó 35. Los clics rápidos, el cambio de ventana durante el giro y la reapertura no duplicaron acciones, pagos o reacciones. Tato reaccionó con `PAW` y Luke con `MEOW`. |
| Escalado | Se comprobó el encuadre en 1024×768, 1280×720, 1366×768, 1920×1080, 1920×1200, 2560×1440 y 2560×1600. Se giró con redimensionamiento a 1920×1200 y se verificó el resultado de movimiento reducido a 1280×720. |

## Capturas del videojuego

- [Mesa inicial y tapete completo](capturas/mesa.webp)
- [Número y apuesta externa seleccionados](capturas/apuestas.webp)
- [Giro durante el redimensionamiento](capturas/giro.webp)
- [Victoria, bola en el 14 y saldo confirmado](capturas/victoria.webp)
- [Derrota en movimiento reducido](capturas/derrota.webp)
- [Regreso al mapa con el saldo actualizado](capturas/regreso.webp)
- [Reacciones con Sexpeda y Tato, y Dr. Humo y Luke](capturas/reacciones.webp)
- [Comparación en las siete resoluciones](capturas/escalado.webp)
