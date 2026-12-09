# Arquitectura visual del frontend (LibGDX)

Este documento describe la arquitectura de `core` construida sobre el contrato de sesión S1-06 ([contrato](SESSION_API_CONTRACT.md), [guía de integración](CLAUDE_FRONTEND_HANDOFF.md)). El módulo `domain` no se modificó.

## Principios

- **Las operaciones de sesión pasan por `GameApi`.** `session/GameApiFactories` construye la `GameSession`. `GraphSyndicateGame` comparte el mismo `Graph` con la fábrica y con el mapa. El constructor configurable recibe un `Graph` y una `TableFactory`. La fábrica crea cada sesión con ese mismo grafo.
- **El frontend no calcula reglas.** Saldo, cargos, rutas habilitadas, resultados y devoluciones se leen de la sesión. Los pesos de la topología se leen de `Graph`. Las decisiones de la interfaz se toman con los enums de estado (`MoveStatus`, `StartStatus`, `ActionStatus`, `RoundPhase`). Los rechazos del mapa se presentan en español a partir de `MoveStatus`.
- **Las acciones se envían tal cual.** Cada botón de acción envía el mismo objeto `option.action()` que publicó la mesa.
- **Propiedad explícita de recursos.** El juego posee el `SpriteBatch` y el `Skin` compartidos. Cada pantalla libera su `Stage` y los recursos que crea. El mapa también libera la textura procedural de los medallones.

## Módulos y dependencias

```text
lwjgl3 ──> core ──> domain
           (implementation project(':domain'), ya presente desde S1-06)
```

`core` añade JUnit 5 (misma versión que `domain`) solo como dependencia de pruebas. No se incorporaron dependencias de ejecución.

## Paquetes de `core`

```text
com.graphsyndicate.core
├── GraphSyndicateGame        Game de LibGDX: recursos compartidos, navegación y sesión actual
├── navigation
│   ├── ScreenId              MAIN_MENU, CHARACTER_SELECTION, TICKET, MAP, DEALER, TABLE, RESULT
│   └── ScreenNavigator       Transiciones diferidas; crea la pantalla nueva y libera la anterior
├── session
│   ├── GameApiFactories      Fábrica por defecto: RouletteTable y mesas de demostración
│   ├── SessionController     Traduce resultados tipados de GameApi a UiStep (sin LibGDX)
│   └── UiStep                Paso de interfaz: OPEN_TABLE, SHOW_ROUND, ROUND_FINISHED, STAY, RETURN_TO_MAP
├── screens
│   ├── BaseScreen            DesignStage + ExtendViewport 1920×1080, fondo animado, entrada, ciclo de vida
│   ├── MainMenuScreen        Nueva partida, continuar si hay sesión, configuración y salir
│   ├── MapScreen              Composición, lecturas de sesión y entrega al crupier
│   ├── MapLayout, MapCurve    Posiciones fijas y geometría de aristas dirigidas
│   ├── MapBoard, MapViewMode  Tablero, selección y énfasis de jugador o matemático
│   ├── MapDestinationPanel   Contexto del destino seleccionado y acción de viaje
│   ├── MapMedallion          Montura de latón y sprite original de cada vértice
│   ├── MapTravel             Bloqueo de confirmación y snapshots antes/después de la entrada
│   ├── ResultScreen          Fin de partida (preparada; ver limitaciones)
│   └── table
│       ├── TableScreen       Pantalla genérica de minijuego
│       ├── RoundRenderer     Punto de extensión por minijuego
│       ├── RoundRenderers    Registro por TableType con respaldo genérico
│       └── GenericRoundRenderer  ViewItem por ViewKind + un botón por ActionOption
└── ui
    ├── theme/Theme           Paleta, espaciados y resolución virtual
    ├── theme/FontConfig      Fuentes bitmap X.Org por rol
    ├── theme/SkinFactory     Skin, atlas, NinePatch y estilos
    ├── theme/Styles          Nombres de estilos y drawables
    ├── CasinoButton, Panel, UiText, MessageBanner, ConfirmDialog
    ├── TokenIndicator, StreakIndicator, Hud, NavigationBar
    ├── AnimatedBackground, ScreenTransition, FeltPanel, TableIcon, ResultBanner
    ├── ViewItemWidget        Dibujo de un ViewItem (CARD, SYMBOL, NUMBER, LOGIC, TEXT)
    └── DisplayText           Etiquetas en español para los enums del dominio
```

## Ciclo de vida y recursos

| Recurso | Dueño | Se libera en |
|---|---|---|
| `SpriteBatch` | `GraphSyndicateGame` | `GraphSyndicateGame.dispose()` |
| `Skin` (fuentes, atlas y otras texturas) | `GraphSyndicateGame` | `GraphSyndicateGame.dispose()` → `Skin.dispose()` |
| `Stage` de cada pantalla | La pantalla | `BaseScreen.dispose()` |

- Cada `Stage` se construye con el batch compartido: `Stage.dispose()` no lo destruye porque el stage no es su dueño.
- `BaseScreen.dispose()` es `final` y solo llama a `disposeOwnedResources()` (vacío por defecto) y a `stage.dispose()`. Una pantalla que cree su propia textura debe liberarla en ese gancho; nunca debe liberar el batch ni el skin.
- `ScreenNavigator.goTo()` es diferido. El juego procesa la transición fuera del evento de entrada. Con movimiento activo, cubre la pantalla saliente durante 120 ms y revela la siguiente. La pantalla anterior recibe `hide()` y luego `dispose()`.
- Al cerrar la aplicación, `GraphSyndicateGame.dispose()` oculta y libera la pantalla activa, y después el skin y el batch.

## Flujo con la sesión

1. **Menú → Nueva partida.** `startNewGame()` crea una `GameApi` nueva al confirmar el personaje y abre la taquilla o el mapa. Si ya hay partida, se pide confirmación.
2. **Mapa.** Proyecta todas las aristas de `Graph` con una Bézier por sentido y usa `getAvailableMoves()` para resaltar destinos voluntarios. Los modos Jugador y Matemático ajustan la opacidad y las placas sobre los mismos actores. El HUD presenta `getState()`, `getRoundPhase()` y `getGameStatus()`. Al confirmar con **Viajar**, `MapTravel` bloquea la solicitud y el controlador ejecuta `moveTo()`. Un rechazo muestra el motivo localizado y vuelve a leer la sesión. Tras la aceptación, el HUD recibe el estado confirmado y la ficha sigue la misma curva del tablero antes del traspaso al crupier.
3. **Mesa.** En `show()`, `SessionController.enterRound()` llama a `startRound()` solo si la fase es `READY`. En `ACTIVE` o `FINISHED` muestra la vista existente, de modo que volver al mapa y regresar no reinicia la ronda. `TABLE_ERROR` regresa al mapa con el mensaje.
4. **Acción.** `playAction(option.action())`. Una acción aceptada actualiza la vista. Al terminar la ronda se muestran `outcome()`, la devolución de `paidOut()` y el saldo de `getState().tokens()`. Un rechazo mantiene la ronda y muestra el mensaje.
5. **Abandonar partida.** Pide confirmación, descarta el `SessionController` y vuelve al menú. No simula una derrota del dominio.

## Punto de extensión para minijuegos

`TableScreen` pide a `RoundRenderers` el renderizador del `TableType` de la vista. Ruleta usa `RouletteRoundRenderer` con `RouletteTable`. Los demás tipos usan `GenericRoundRenderer`. Cada pantalla especializada se registra por tipo en `GraphSyndicateGame`:

```java
roundRenderers.register(TableType.ROULETTE, new RouletteRoundRenderer());
```

El renderizador recibe la `RoundView` y un `Consumer<ActionOption>`. Solo presenta datos y devuelve la opción elegida: no calcula resultados.

## Dirección visual

- El menú coloca el logotipo en el lateral oscuro de un salón ilustrado. El fondo tiene un desplazamiento lento y partículas dibujadas por el batch compartido. **Configuración** guarda la preferencia para movimiento ambiental y transiciones mediante `Preferences`. **Continuar** recupera la sesión en memoria durante la ejecución.
- Mapa y mesa comparten HUD, tapete repetido, esquinas de latón y paneles. El tablero monta los sprites originales en medallones con luz localizada, marca la posición actual con doble anillo y etiqueta, y superpone indicadores de disponibilidad, bloqueo y mesa completada. El panel contextual monta el medallón emocional y la mascota existentes.
- `SkinFactory` carga el atlas con filtrado `Nearest`. Usa NinePatch para el esmalte de los botones. El balance anima hacia el último valor recibido y termina exactamente en ese entero. Los efectos de Scene2D solo alteran la presentación.
- El mundo base es 1920×1080 mediante `DesignStage` y `ExtendViewport`, con escala uniforme. Las pantallas usan tablas Scene2D para el encuadre y el renderizador genérico dispone de desplazamiento para listas extensas de elementos y acciones.
- La taquilla superpone una iluminación GLSL y el usuario puede activar el filtro CRT con líneas de barrido suaves.

Los recursos, su procedencia y los prompts se detallan en [ASSET_MANIFEST.md](ASSET_MANIFEST.md).

## Limitaciones del contrato S1-06 (documentadas, sin cambios en `domain`)

1. `getGameStatus()` siempre devuelve `IN_PROGRESS`. `ResultScreen` se abre desde el mapa cuando el estado sea `WON` o `LOST`, pero todavía no es alcanzable en una partida normal.
2. `GameApi` publica las opciones de movimiento y el estado. El `Graph` compartido al construir el juego proporciona al mapa todas las conexiones y pesos. Las posiciones de los nodos pertenecen a `MapLayout`.
3. `GameApi` no expone el nombre del jugador (existe `GameSession.getPlayerName()`, que no forma parte de la interfaz), por lo que el HUD no lo muestra.
4. No hay operación para conocer la última devolución si se reentra a una ronda `FINISHED`. `SessionController` recuerda el `paidOut` de la acción que la cerró y, si no lo conoce, no lo muestra.
5. SLOT no es alcanzable: se dibuja como nodo de bonus inactivo y su activación queda para la tarea del bonus.
6. Póker, Blackjack, Oráculo y SLOT usan `DemoTableFactory`. Las rondas de demostración devuelven la entrada completa y publican `RoundOutcome.DEMO`. Ruleta utiliza el dominio real.
7. El contrato identifica `ORACLE_LOCKED` cuando ese es el motivo de un movimiento publicado hacia el Oráculo. La interfaz lo muestra en el detalle de la ruta y conserva la precedencia de otros motivos que informe la sesión.

## Pruebas

`core/src/test` contiene pruebas que no necesitan ventana ni OpenGL:

- `SessionControllerTest`: mapeo de cada resultado tipado a `UiStep` con una `GameApi` falsa. Comprueba que `startRound()` se llama una sola vez, que la acción enviada es exactamente el objeto almacenado y el tratamiento de `TABLE_ERROR`.
- `DemoSessionFlowTest`: flujo mapa → mesa → acción → fin con la `GameSession` real y las mesas de demostración, y sesiones independientes por partida.
- `MapIntegrationTest` compara cada sentido y peso con `Graph`, verifica bucles, tangentes, separación de placas y cruces, y comprueba el cargo, la posición, el rechazo, el bloqueo del Oráculo, la coherencia con un grafo personalizado y la confirmación única durante el vuelo y la espera posterior. [Validación del rediseño S2-05](s2-05/REDISENO-MAPA.md).
- `RouletteIntegrationTest` y `RouletteRevealTest` verifican las opciones publicadas, la confirmación única, la liquidación y el aterrizaje en las 37 casillas. [Validación S2-06](s2-06/README.md).
- `RoundRenderersTest`: selección del renderizador especializado o del genérico.

Los recorridos ejecutados y las capturas se registran en [FRONTEND_VALIDATION.md](FRONTEND_VALIDATION.md). La revisión humana queda pendiente.

## Uso de inteligencia artificial

**Rediseño visual.** Ricardo aprobó la dirección inicial y autorizó la producción e integración. Codex ejecutó la implementación y la validación de esta iteración. ImageGen generó las ilustraciones de producción bajo la dirección descrita en el inventario. La atribución se documenta aquí y en el inventario de recursos.

La arquitectura y el código de este frontend (`core`, el ajuste de ventana en `lwjgl3`, las pruebas de `core` y este documento) fueron escritos con **Claude Code (Anthropic)**, siguiendo un plan aprobado por el equipo y el contrato S1-06 redactado por el equipo. La IA no modificó `domain`. Los integrantes deben revisar, comprender y validar el código antes de fusionarlo, como exigen las reglas del proyecto ([CONTRIBUTING.md](../CONTRIBUTING.md)).

**Papel de la IA:** Claude Code actuó como **ejecutor**. Inspeccionó el repositorio, propuso el plan, escribió el código y las pruebas, ejecutó las compilaciones, creó los commits con la identidad de git del integrante que dirigió la sesión y publicó la rama. Las decisiones (aprobar el plan, la base de la rama, el destino del PR, las restricciones y la revisión final) corresponden al equipo.

**Atribución en el historial:** el equipo decidió no usar la línea automática `Co-Authored-By` en los commits y la desactivó en la configuración de Claude Code (`attribution.commit = ""`). Los commits de esta rama que ya la incluían se reescribieron, con autorización del equipo, para retirar solo esa línea. Se conservaron el contenido, los autores y las fechas. Esta sección y la descripción del Pull Request son el reconocimiento explícito de que **Claude Code fue la IA ejecutora del frontend**.

## Taquilla, crupieres y mezcla audiovisual

- **Nueva partida → Selección de personaje → Taquilla → Mapa.** `GraphSyndicateGame` crea la sesión al confirmar el personaje, antes de abrir la taquilla. `TicketScreen` lee el saldo inicial y lo representa con un contador local que termina en el valor publicado. La llegada, el diálogo y la apertura de puertas son acciones de interfaz. [Navegación y validación de S2-04](s2-04/README.md).
- **Mapa → Crupier → Mesa.** Al confirmar una ruta, `MapScreen` toma el saldo anterior, envía una única solicitud al controlador y habilita el crupier solo tras una respuesta aceptada. Conserva los saldos de ambos snapshots y muestra su diferencia como cargo confirmado. Para una entrada, `GameSession` aplica el peso de la arista una sola vez. La mesa arranca con el mismo flujo de fases anterior. Omitir introducciones salta el crupier. Movimiento reducido omite el vuelo de la ficha del mapa.
- **Resultados.** Solo una acción que cierra la ronda con `RoundOutcome.WON` reproduce la fanfarria y los destellos de victoria. `LOST` activa el motivo de derrota. Un importe positivo de otro resultado utiliza el motivo de devolución. La redibujada de una ronda ya cerrada conserva el panel y no repite la respuesta audiovisual.
- **Recursos.** El juego libera `AudioManager` y `AmbientShader` al cerrar. El skin posee los atlas, incluidas las capas de taquilla. `ChipFlight` reutiliza las regiones del atlas y termina en el importe informado. Para cantidades grandes agrupa hasta 60 sprites en una transferencia.
- **Preferencias.** Los tres niveles de volumen actualizan el mezclador inmediatamente. Partículas, vibración y CRT tienen controles independientes. Movimiento reducido detiene el desplazamiento y prescinde del vuelo de fichas sin ocultar el recibo. Omitir introducciones abre directamente el mapa o la mesa.

El mezclador reproduce los cinco temas por escena incluidos en el paquete de escritorio y puede mantener dos instancias de `Music` durante un fundido cruzado. Si falta la pista de una escena, busca el reemplazo local `assets/audio/music/background.ogg` y recurre a Midnight Circuit. El mezclador conserva la posición al navegar entre escenas que comparten tema, al silenciar la música y al pausar la aplicación. La taquilla baja la ganancia durante los diálogos y las transferencias de fichas, y la navegación recupera el nivel con una rampa. Consulta [cómo preparar la pista](../assets/audio/music/README.md).
