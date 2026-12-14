# S2-05 · Rediseño visual del mapa

## Conexiones de SLOT en el mapa

El modo Jugador muestra las 13 aristas de navegación. El modo Matemático muestra las 19 aristas del dominio con sus pesos. Las seis flechas violetas discontinuas indican transiciones especiales de SLOT. El medallón «Solo bonus» permanece visible en ambos modos. Cambiar de modo no habilita esas rutas como movimientos voluntarios.

## Auditoría

La intervención comenzó en `feature/front-map-hud`, commit `6103e51`. El índice y los archivos versionados estaban limpios. Ya existían localmente `MapTravel.java`, `MapIntegrationTest.java` y el informe con tres capturas de la primera iteración en `docs/s2-05/`. Se conservó ese trabajo y se amplió la prueba local.

La primera integración leía el grafo y la sesión real. Al reunir ambos sentidos en 12 trazos, las dos flechas y sus pesos competían por el mismo espacio. SLOT tenía conexiones y rótulos muy juntos, los bucles eran angulares y el panel de rutas apenas mostraba el precio de entrada. Las [capturas anteriores](capturas/mapa-1280x720.webp) registran ese punto de partida.

## Composición y geometría

- `MapLayout` fija seis centros en unidades de `DesignStage`. Inicio y Ruleta quedan a la izquierda, Póker y Blackjack abren los carriles superior e inferior, SLOT queda entre ellos y Oráculo cierra el sector derecho.
- `Graph.existsEdge()` y `getEdgeWeight()` producen una entrada por arista dirigida. El tablero presenta **seis vértices, 19 trayectorias, 19 pesos y cuatro bucles**. Cada par opuesto usa dos cúbicas Bézier con controles a lados contrarios. Los bucles usan dos controles en torno al mismo centro.
- `MapCurve` recorta las líneas visibles junto al borde de cada medallón y calcula la tangente en el último punto visible. Las placas horizontales se anclan a cada curva. Junto a SLOT hay placas escalonadas y dos offsets perpendiculares para conservar la separación. La animación de la ficha evalúa la misma cúbica de centro a centro.
- `MapBoard` conserva actores y segmentos precalculados durante cambios de modo y resolución. Usa el `SpriteBatch` y el píxel del skin para los trazos y las puntas. `MapMedallion` conserva los sprites originales, los ajusta con `ArtLayout` y comparte una textura procedural con latón, doble anillo y halo. La pantalla libera esa textura al salir.
- Se reutilizan el fieltro, los ornamentos, la paleta, el fondo animado, las fuentes, las fichas, `MessageBanner`, `NavigationBar`, `Hud` y el montaje emocional con su mascota. El origen se identifica con **ESTÁS AQUÍ**, el estado disponible con borde esmeralda y flecha, el acceso bloqueado con candado y trazo discontinuo, y una mesa completada con ✓. El cursor ilumina el medallón y su conexión directa, y muestra el detalle de acceso.

## Modos y flujo de datos

**Jugador** abre por defecto. Destaca los movimientos que publica la sesión, atenúa las conexiones restantes y muestra sus pesos al inspeccionar una conexión directa. **Matemático** conserva todos los vértices y eleva la opacidad de los 19 trazos y los 19 pesos. Su leyenda identifica el sentido y las unidades. El selector conserva la selección, la sesión y los actores del tablero.

`MapScreen` lee `GameState`, `RoundPhase`, `GameStatus` y las opciones de `SessionController`. `MapDestinationPanel` muestra origen, destino, entrada, saldo y el motivo publicado por `MoveOption`. Las aristas de SLOT pertenecen al grafo, y el dominio reserva su acceso al bonus. Un Oráculo conectado puede estar bloqueado. Una mesa completada conserva su opción de viaje cuando la sesión la publica.

**Viajar** pasa el `MoveOption` a `MapTravel`. El controlador envía el destino por `GameApi.moveTo()`. Ante rechazo, el tablero vuelve a leer el estado y muestra el motivo. Tras aceptar, el HUD recibe el saldo oficial y la ficha recorre la curva elegida. El crupier recibe el saldo antes y después de la operación y la diferencia como cargo confirmado. La sesión cobra el peso de la ruta como entrada. El bloqueo de la interfaz dura hasta la entrega al crupier o a la mesa y evita solicitar otra entrada durante el recorrido.

## Archivos

| Cambios | Archivos |
| --- | --- |
| Actualizados | `MapScreen.java`, `MapLayout.java`, `Hud.java` y `docs/FRONTEND_ARCHITECTURE.md` |
| Nuevos | `MapBoard.java`, `MapCurve.java`, `MapDestinationPanel.java`, `MapMedallion.java` y `MapViewMode.java` |
| Trabajo local previo | Se amplió `MapIntegrationTest.java`, se conservó `MapTravel.java` y se enlazó el informe previo desde `docs/s2-05/README.md` |
| Evidencias nuevas | Este informe y las capturas de `docs/s2-05/capturas/rediseno/` |

## Reproducir la revisión

```bash
./gradlew clean :domain:test :core:test :lwjgl3:build --console=plain
./gradlew :lwjgl3:run
java -jar lwjgl3/build/libs/GraphSyndicate-1.0.0.jar
git status
git diff --check
git diff -- domain/
git diff --cached -- domain/
git diff origin/main...HEAD -- domain/
git ls-files --others --exclude-standard
git diff --stat
```

1. Inicia una partida con cualquiera de los dos personajes. En **Jugador** comprueba Inicio, 50 fichas y la ruta disponible a Ruleta. Pasa el cursor por las mesas y haz clic en la mascota.
2. Cambia a **Matemático**. Comprueba los 19 pesos, los cuatro bucles y los dos sentidos en las parejas bidireccionales. Regresa a **Jugador** y comprueba que se mantienen el saldo, el origen y el destino seleccionado.
3. Confirma **Viajar a Ruleta** y pulsa de nuevo rápidamente en la misma zona. Redimensiona durante el vuelo y comprueba el recibo de 15 fichas y el saldo de 35. Pulsa **Jugar**.
4. Completa las rondas de Ruleta y Póker. Desde Póker, selecciona Oráculo para comprobar el candado, el motivo publicado y la acción deshabilitada. Selecciona Ruleta, que ya tiene ✓, y comprueba que puede volver a elegirse.
5. Repite el encuadre en 1024×768, 1280×720, 1366×768, 1920×1080, 1920×1200, 2560×1440 y 2560×1600.

## Auditoría del PR #16

El commit auditado `9c4a694` omitía seis clases de presentación, `MapIntegrationTest.java` y este informe. Los archivos existían localmente y Git ya los incluye en `d60c1f1`. La corrección de seguimiento incluye además el informe anterior y sus capturas. Los resultados históricos de la primera validación se conservan abajo.

La revisión de los constructores reemplazó la inyección de una sesión arbitraria por la inyección de un grafo y una fábrica de mesas. `GameApiFactories` construye la sesión con el mismo grafo que lee el mapa. La prueba de regresión cambia a 17 el peso Inicio → Ruleta y comprueba que la placa, la opción y el cargo confirmado coinciden. Se comprobó además el bloqueo de Oráculo desde Póker con una sesión real, y se hizo explícita la comprobación de que el bloqueo de entrada continúa después de consumir la llegada de la animación, durante la espera previa al cambio de pantalla.

La compilación de `9c4a694` desde una exportación de Git reprodujo los 23 errores de `:core:compileJava`. La compilación completa del candidato pasó tanto en el proyecto como en una copia limpia preparada con `git archive d60c1f1` y el parche de archivos versionados. En ambas ejecuciones pasaron 91 pruebas de `domain` y 35 de `core`, con cero fallos, errores u omisiones. El JAR limpio incluyó los 106 recursos versionados y generó `assets.txt` durante la compilación. En Xephyr se verificaron los dos modos, ambos personajes y sus mascotas en las siete resoluciones. También se comprobó la transición con redimensionamiento, el único cargo de 15 fichas y el bloqueo de Oráculo desde Póker.

## Límites

La sesión de producción sigue instalando mesas de demostración. El grafo, el saldo, los cargos y los movimientos siguen siendo los de `GameSession`. El contrato informa el bloqueo del Oráculo por código y el panel lo describe mediante las mesas requeridas. El mapa depende de ese resultado para mostrar el candado. La colocación se ajustó al grafo oficial. Una topología inyectada con aristas nuevas requeriría volver a comprobar la separación visual.

## Validación ejecutada

| Comprobación | Resultado |
| --- | --- |
| `./gradlew clean :domain:test :core:test :lwjgl3:build --console=plain` | 91 pruebas de `domain` y 33 de `core`. Pasaron las 124, sin fallos, errores ni omisiones. `MapIntegrationTest` contiene siete casos. |
| Geometría sin OpenGL | Se compararon todos los pares de vértices con `Graph`. Las pruebas cubren cuatro bucles, orientación de puntas, distinción de curvas opuestas, placas dentro del tablero y separadas, y ausencia de cruces de los trazos visibles. |
| `./gradlew :lwjgl3:run` | Abrió el juego en X11. La ventana se cerró y Gradle devolvió código 0. |
| JAR de escritorio | Incluye los 106 archivos versionados en `assets/`. Se ejecutó con el tablero y los dos perfiles en Xephyr. |
| Modos y resoluciones | Se ejecutaron Jugador y Matemático con ambos perfiles en las siete resoluciones. La comprobación contó 19 placas en Matemático y verificó que alternar los modos conservaba los actores, el saldo y la posición. |
| Entrada y redimensionamiento | Inicio → Ruleta pasó de 50 a 35 fichas con doble clic y cambio de 2560×1600 a 1024×768. Póker → Ruleta completó el recorrido curvo al cambiar de 1024×768 a 1920×1200. |
| Bloqueo y mascotas | Oráculo mostró candado y acción deshabilitada desde Póker. Ruleta siguió disponible al estar completada. Los clics en el HUD produjeron `PAW` en Tato y `MEOW` en Luke. |
| Git | `git diff --check` pasó. Las comparaciones de `domain/` con el árbol, el índice y `origin/main` salieron vacías. Los cambios quedan locales y sin publicar. |

## Evidencias visuales

- [Modo Jugador · 1280×720](capturas/rediseno/jugador-16x9.webp)
- [Modo Matemático · 1920×1200](capturas/rediseno/matematico-16x10.webp)
- [Ruta elegida · 1024×768](capturas/rediseno/ruta-elegida-4x3.webp)
- [Oráculo bloqueado · 1024×768](capturas/rediseno/oraculo-bloqueado-4x3.webp)
- [Recorrido curvo tras redimensionar · 1920×1200](capturas/rediseno/curva-en-curso.webp)
- [Comparación antes y después · 1280×720](capturas/rediseno/antes-despues.webp)
- [Encuadre en las siete resoluciones](capturas/rediseno/escalado.webp)

Las capturas salen del framebuffer de escritorio. Las dos comparaciones se redujeron para el informe. El nuevo latón y los halos se generan al abrir el mapa. Las imágenes del informe quedan fuera del JAR.
