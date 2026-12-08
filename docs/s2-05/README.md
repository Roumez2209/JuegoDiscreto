# S2-05 · Primera integración del mapa y saldo

Esta página registra la primera iteración. Para el tablero actual, sus modos y la validación más reciente, consulta [Rediseño visual del mapa](REDISENO-MAPA.md).

## Punto de partida

La rama local `feature/front-map-hud` partió de `bff705c` con árbol limpio. Incluía la fusión `b98de16` del PR #14 y sus correcciones de personajes, mascotas y reproducibilidad. El mapa ya usaba `GameSession` a través de `SessionController`, tenía seis iconos, selección y confirmación de entrada. El HUD ya mostraba la posición, la fase, las fichas, el personaje y su mascota. La vista dibujaba únicamente las opciones publicadas desde el vértice actual y navegaba al crupier al aceptar una entrada.

## Datos que se dibujan

El mapa representa 19 aristas dirigidas mediante 12 trazos. Las dos cifras de un camino asimétrico aparecen cerca de las respectivas puntas de flecha. Las rutas de ida y vuelta con el mismo peso comparten cifra. Los bucles representan repetir la entrada a la mesa actual.

| Extremos | Peso ida | Peso vuelta |
| --- | ---: | ---: |
| Inicio → Ruleta | 15 | — |
| Ruleta ↔ Póker | 25 | 15 |
| Ruleta ↔ Blackjack | 20 | 15 |
| Ruleta ↔ SLOT | 0 | 0 |
| Póker ↔ Oráculo | 40 | 25 |
| Póker ↔ SLOT | 0 | 0 |
| Blackjack ↔ Oráculo | 40 | 20 |
| Blackjack ↔ SLOT | 0 | 0 |
| Ruleta → Ruleta | 15 | |
| Póker → Póker | 25 | |
| Blackjack → Blackjack | 20 | |
| Oráculo → Oráculo | 40 | |

La tabla documenta el grafo actual. El código obtiene cada conexión y peso de `Graph.existsEdge()` y `Graph.getEdgeWeight()`. El mapa utiliza la misma instancia de `Graph` que la sesión predeterminada. Para una fábrica inyectada con topología propia, `GraphSyndicateGame` recibe también esa topología.

## Flujo de una entrada

1. `MapScreen` consulta el estado, la fase y los movimientos. Dibuja el HUD desde `GameState` y habilita destinos según `MoveOption.enabled()`. Los motivos de bloqueo proceden de `MoveOption.reason()`.
2. Al pulsar **Entrar**, `MapTravel` bloquea la confirmación y guarda el snapshot anterior. `SessionController.move()` envía el `Vertex` a `GameApi.moveTo()` y lee `MoveResult.status()`.
3. Si se rechaza, el mapa muestra la traducción de `MoveStatus`, vuelve a consultar el dominio y permite otra elección. Si se acepta, el mapa actualiza el HUD con el snapshot confirmado y muestra la diferencia entre saldos como cargo. El peso publicado como opción es la entrada que cobra `GameSession`. La sesión no publica otro cargo de desplazamiento.
4. Una ficha anima el recorrido en coordenadas locales del mapa. Al terminar, se destaca la posición confirmada y se entrega al crupier el destino y los saldos. La navegación a la mesa conserva el flujo de `READY` a `ACTIVE`. Con movimiento reducido se muestra la llegada directamente. Con **Omitir introducciones** se pasa a la mesa sin crupier.

Los iconos, tapete, esquinas, partículas, HUD, medallones, mascotas y sonido provienen de los recursos ya versionados. `DesignStage` mantiene la escala uniforme del mundo 1920×1080 y la composición del medallón conserva `ArtLayout`.

## Límites del contrato actual

- Las mesas de demostración mantienen el flujo de rondas de la aplicación. La posición, la elegibilidad y los cargos pertenecen a la `GameSession` real. La integración de las mesas definitivas es una tarea de minijuegos.
- SLOT tiene aristas de peso cero y el dominio reserva el acceso al bonus. El mapa muestra sus conexiones y el nodo permanece fuera de las opciones voluntarias.
- `GameSession.getGameStatus()` devuelve `IN_PROGRESS`. El mapa conserva el paso a resultados para estados terminales que la implementación de la API llegue a publicar.
- `MoveResult` publica estado y mensaje. El cargo confirmado se presenta leyendo dos snapshots de saldo del flujo de entrada.

## Reproducción

```bash
./gradlew clean :domain:test :core:test :lwjgl3:build --console=plain
git diff --check
git diff origin/main...HEAD -- domain/
git diff -- domain/
git diff --cached -- domain/
git ls-files --others --exclude-standard
git status
java -jar lwjgl3/build/libs/GraphSyndicate-1.0.0.jar
```

Inicia una partida con Sexpeda o Dr. Humo. Comprueba `Inicio` y 50 fichas, el detalle de la ruta a Ruleta por 15 fichas, y el paso al crupier o a la mesa con 35 fichas. Pulsa **Entrar** rápidamente varias veces y redimensiona durante el vuelo. Termina la ronda de demostración y regresa al mapa para comprobar que se leen el saldo y la posición actualizados. Desde Póker o Blackjack, selecciona Oráculo antes de completar las otras mesas para ver el motivo de bloqueo. En modo ventana repite con 1024×768, 1280×720, 1366×768, 1920×1080, 1920×1200, 2560×1440 y 2560×1600.

## Evidencias de aceptación

| Criterio | Evidencia |
| --- | --- |
| Seis vértices, conexiones, sentidos y costes | `MapIntegrationTest.showsEachOfficialVertexAndEachDirectedWeightExactlyOnce` recorre todos los pares de vértices y compara la proyección con `Graph`. |
| Posición, saldo y entrada real | La prueba de confirmación y la ejecución de escritorio muestran Inicio con 50 fichas, entrada por 15 y Ruleta con 35. La llegada al crupier conserva `READY` y **Jugar** deja la ronda en `ACTIVE`. |
| Movimientos permitidos y rechazos | El mapa lee `MoveOption.enabled()` y `reason()`. Las pruebas ejercen falta de conexión y de fichas en `GameSession` y comprueban que el estado permanece igual. |
| Solicitud única y economía | La prueba repite la confirmación antes y después de finalizar la animación. Solo llega una solicitud a la sesión y el snapshot posterior corresponde al único cargo. |
| Personaje, medallón y mascota | Se capturaron ambos perfiles en las siete resoluciones. La comprobación de escritorio hizo clic en el HUD y observó `PAW` en Tato y `MEOW` en Luke. |
| Escala y transición | Se comprobó el encuadre en las siete resoluciones y se cambió de 2560×1600 a 1024×768 con el movimiento en marcha. La interfaz conservó la llegada a Ruleta con 35 fichas. |
| Compilación y recursos | La compilación de escritorio terminó con código 0. Pasaron 91 pruebas de `domain` y 30 de `core`, incluidas 4 nuevas, con 0 fallos, 0 errores y 0 omitidas. Una compilación adicional en una copia exportada desde Git con los cambios de código de S2-05 reprodujo los resultados e incluyó los 106 archivos versionados de `assets/` en el JAR. |
| Alcance y publicación | `git diff --check` pasó. Las tres comparaciones de `domain/` salieron vacías. La rama queda para revisión local sin commits, pushes ni merges de S2-05. |

## Capturas

- [Mapa a 1280×720](capturas/mapa-1280x720.webp)
- [Comparación de las siete resoluciones](capturas/resoluciones.webp)
- [Tránsito, llegada y recibo del crupier](capturas/entrada.webp)

La ejecución visual se hizo con el JAR de escritorio, en una pantalla X11 anidada. Las imágenes de comparación se redujeron para el informe. Son capturas del juego y quedan fuera de los recursos de ejecución.
