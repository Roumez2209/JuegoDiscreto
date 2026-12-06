# Arquitectura visual del frontend (LibGDX)

Este documento describe la arquitectura de `core` construida sobre el contrato de sesión S1-06 ([contrato](SESSION_API_CONTRACT.md), [guía de integración](CLAUDE_FRONTEND_HANDOFF.md)). El módulo `domain` no se modificó.

## Principios

- **Las pantallas solo conocen `GameApi`.** La única clase de `core` que nombra `GameSession` es `session/GameApiFactories`, y la sesión se inyecta como `Supplier<GameApi>` en `GraphSyndicateGame`.
- **El frontend no calcula reglas.** Saldo, costos, rutas habilitadas, resultados y devoluciones se leen de la sesión. Las decisiones de la interfaz se toman con los enums de estado (`MoveStatus`, `StartStatus`, `ActionStatus`, `RoundPhase`). Los `message()` solo se muestran.
- **Las acciones se envían tal cual.** Cada botón de acción envía el mismo objeto `option.action()` que publicó la mesa.
- **Propiedad explícita de recursos.** El juego posee el `SpriteBatch` y el `Skin` compartidos; cada pantalla posee únicamente su `Stage`.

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
│   ├── ScreenId              MAIN_MENU, MAP, TABLE, RESULT
│   └── ScreenNavigator       Transiciones diferidas; crea la pantalla nueva y libera la anterior
├── session
│   ├── GameApiFactories      Fábrica por defecto: GameSession + DemoTableFactory
│   ├── SessionController     Traduce resultados tipados de GameApi a UiStep (sin LibGDX)
│   └── UiStep                Paso de interfaz: OPEN_TABLE, SHOW_ROUND, ROUND_FINISHED, STAY, RETURN_TO_MAP
├── screens
│   ├── BaseScreen            Stage + ExtendViewport 1280×720, fondo, entrada, ciclo de vida
│   ├── MainMenuScreen        Nueva partida, continuar, salir
│   ├── MapScreen (+MapLayout) Vértices, rutas salientes, costos y motivos de bloqueo
│   ├── ResultScreen          Fin de partida (preparada; ver limitaciones)
│   └── table
│       ├── TableScreen       Pantalla genérica de minijuego
│       ├── RoundRenderer     Punto de extensión por minijuego
│       ├── RoundRenderers    Registro por TableType con respaldo genérico
│       └── GenericRoundRenderer  ViewItem por ViewKind + un botón por ActionOption
└── ui
    ├── theme/Theme           Paleta, espaciados y resolución virtual
    ├── theme/FontConfig      Configuración centralizada de fuentes
    ├── theme/SkinFactory     Skin generado por código (Pixmap), sin recursos externos
    ├── theme/Styles          Nombres de estilos y drawables
    ├── CasinoButton, Panel, UiText, MessageBanner, ConfirmDialog
    ├── TokenIndicator, StreakIndicator, Hud, NavigationBar
    ├── ViewItemWidget        Dibujo de un ViewItem (CARD, SYMBOL, NUMBER, LOGIC, TEXT)
    ├── RouteLine             Arista del mapa dibujada con el píxel blanco del skin
    └── DisplayText           Etiquetas en español para los enums del dominio
```

## Ciclo de vida y recursos

| Recurso | Dueño | Se libera en |
|---|---|---|
| `SpriteBatch` | `GraphSyndicateGame` | `GraphSyndicateGame.dispose()` |
| `Skin` (fuentes y texturas generadas) | `GraphSyndicateGame` | `GraphSyndicateGame.dispose()` → `Skin.dispose()` |
| `Stage` de cada pantalla | La pantalla | `BaseScreen.dispose()` |

- Cada `Stage` se construye con el batch compartido: `Stage.dispose()` no lo destruye porque el stage no es su dueño.
- `BaseScreen.dispose()` es `final` y solo llama a `disposeOwnedResources()` (vacío por defecto) y a `stage.dispose()`. Una pantalla que cree su propia textura debe liberarla en ese gancho; nunca debe liberar el batch ni el skin.
- `ScreenNavigator.goTo()` es diferido. La transición se aplica al inicio del siguiente frame (`GraphSyndicateGame.render()`), porque los clics llegan mientras el stage de la pantalla actual procesa eventos y liberarlo en ese momento sería inseguro. La pantalla anterior recibe `hide()` y luego `dispose()`.
- Al cerrar la aplicación, `GraphSyndicateGame.dispose()` oculta y libera la pantalla activa, y después el skin y el batch.

## Flujo con la sesión

1. **Menú → Nueva partida.** `startNewGame()` crea una `GameApi` nueva con la fábrica y abre el mapa. Si ya hay partida, se pide confirmación.
2. **Mapa.** Lee `getState()`, `getRoundPhase()` y `getAvailableMoves()`. Cada `MoveOption` aparece como botón y como arista: dorada si está habilitada, gris si no. Los botones deshabilitados muestran el motivo según `reason()`. Un clic llama a `moveTo()`; si el resultado no es `SUCCESS` se muestra `message()` y la pantalla no cambia.
3. **Mesa.** En `show()`, `SessionController.enterRound()` llama a `startRound()` solo si la fase es `READY`. En `ACTIVE` o `FINISHED` muestra la vista existente, de modo que volver al mapa y regresar no reinicia la ronda. `TABLE_ERROR` regresa al mapa con el mensaje.
4. **Acción.** `playAction(option.action())`. Una acción aceptada actualiza la vista. Al terminar la ronda se muestran `outcome()`, la devolución de `paidOut()` y el saldo de `getState().tokens()`. Un rechazo mantiene la ronda y muestra el mensaje.
5. **Abandonar partida.** Pide confirmación, descarta el `SessionController` y vuelve al menú. No simula una derrota del dominio.

## Punto de extensión para minijuegos

`TableScreen` pide a `RoundRenderers` el renderizador del `TableType` de la vista. Hoy todos los tipos usan `GenericRoundRenderer`. Para integrar una pantalla específica (por ejemplo, la ruleta), se implementa `RoundRenderer` y se registra en `GraphSyndicateGame`:

```java
roundRenderers.register(TableType.ROULETTE, new RouletteRoundRenderer());
```

El renderizador recibe la `RoundView` y un `Consumer<ActionOption>`. Solo presenta datos y devuelve la opción elegida: no calcula resultados.

## Dirección visual

- La estética de casino retro (fondo de fieltro oscuro con patrón de rombos, paneles con borde, botones dorados, azules y rojos con sombra) está inspirada en juegos de cartas como Balatro, sin usar ninguno de sus recursos.
- Todos los colores y espaciados están en `Theme`, y todos los estilos en `SkinFactory`. Los botones tienen estados *up*, *hover*, *pressed* (la cara se hunde sobre su sombra) y *disabled*.
- Las texturas se generan con `Pixmap` en tiempo de ejecución. No se añadieron imágenes al repositorio.
- **Fuente provisional:** la `BitmapFont` por defecto de LibGDX (LSans 15), escalada por rol en `FontConfig`. Para sustituirla basta con cambiar `FontConfig.load()`.
- **Resolución virtual:** 1280×720 con `ExtendViewport`. La ventana arranca en 1280×720 con un mínimo de 960×540 y el contenido se extiende al cambiar la relación de aspecto.

## Limitaciones del contrato S1-06 (documentadas, sin cambios en `domain`)

1. `getGameStatus()` siempre devuelve `IN_PROGRESS`. `ResultScreen` se abre desde el mapa cuando el estado sea `WON` o `LOST`, pero todavía no es alcanzable en una partida normal.
2. `GameApi` no expone el grafo completo, por lo que el mapa dibuja solo las aristas salientes del vértice actual. Las posiciones de los nodos son datos de presentación (`MapLayout`).
3. `GameApi` no expone el nombre del jugador (existe `GameSession.getPlayerName()`, que no forma parte de la interfaz), por lo que el HUD no lo muestra.
4. No hay operación para conocer la última devolución si se reentra a una ronda `FINISHED`. `SessionController` recuerda el `paidOut` de la acción que la cerró y, si no lo conoce, no lo muestra.
5. SLOT no es alcanzable: se dibuja como nodo de bonus inactivo y su activación queda para la tarea del bonus.
6. Las cinco mesas son de demostración (`DemoTableFactory`): devuelven la entrada completa y terminan con `RoundOutcome.DEMO`.
7. La fuente provisional no tiene glifos para `¬ ∧ ∨ ≡` (ni flechas). En la vista del Oráculo de demostración esos símbolos se ven como `?` hasta reemplazar la fuente en `FontConfig`.

## Pruebas

`core/src/test` contiene pruebas que no necesitan ventana ni OpenGL:

- `SessionControllerTest`: mapeo de cada resultado tipado a `UiStep` con una `GameApi` falsa. Comprueba que `startRound()` se llama una sola vez, que la acción enviada es exactamente el objeto almacenado y el tratamiento de `TABLE_ERROR`.
- `DemoSessionFlowTest`: flujo mapa → mesa → acción → fin con la `GameSession` real y las mesas de demostración, y sesiones independientes por partida.
- `RoundRenderersTest`: selección del renderizador especializado o del genérico.

Las pantallas (dibujo, redimensionado, navegación con ratón) requieren verificación visual humana.

## Uso de inteligencia artificial

La arquitectura y el código de este frontend (`core`, el ajuste de ventana en `lwjgl3`, las pruebas de `core` y este documento) fueron escritos con **Claude Code (Anthropic)**, siguiendo un plan aprobado por el equipo y el contrato S1-06 redactado por el equipo. La IA no modificó `domain`. Los integrantes deben revisar, comprender y validar el código antes de fusionarlo, como exigen las reglas del proyecto ([CONTRIBUTING.md](../CONTRIBUTING.md)).

**Papel de la IA:** Claude Code actuó como **ejecutor**. Inspeccionó el repositorio, propuso el plan, escribió el código y las pruebas, ejecutó las compilaciones, creó los commits con la identidad de git del integrante que dirigió la sesión y publicó la rama. Las decisiones (aprobar el plan, la base de la rama, el destino del PR, las restricciones y la revisión final) corresponden al equipo.

**Atribución en el historial:** los cuatro primeros commits de `feature/front-architecture` (`94d6fa2`, `8070643`, `08eee53`, `548e1e5`) incluyen la línea `Co-Authored-By: Claude`. Después, el equipo desactivó esa atribución automática en la configuración de Claude Code (`attribution.commit = ""`). Los commits ya publicados no se reescribieron. Por eso los commits posteriores no llevan esa línea, y la participación de la IA queda documentada en esta sección y en la descripción del Pull Request.
