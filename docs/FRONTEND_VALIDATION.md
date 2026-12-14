# Validación del rediseño

## Capturas del ejecutable

Cada PNG se leyó del framebuffer de LWJGL3 después de navegar con eventos de entrada de Scene2D. Las capturas muestran la mesa de Póker que proporciona `DemoTableFactory` y el mapa tras completar Ruleta.

| Ventana | Menú | Mapa | Póker de demostración |
|---|---|---|---|
| 1280×720 | [Menú](capturas/menu-1280x720.png) | [Mapa](capturas/mapa-1280x720.png) | [Mesa](capturas/mesa-1280x720.png) |
| 1920×1080 | [Menú](capturas/menu-1920x1080.png) | [Mapa](capturas/mapa-1920x1080.png) | [Mesa](capturas/mesa-1920x1080.png) |
| 1024×768 | [Menú](capturas/menu-1024x768.png) | [Mapa](capturas/mapa-1024x768.png) | [Mesa](capturas/mesa-1024x768.png) |

Vistas adicionales de 1280×720. [Inicio de partida](capturas/mapa-inicio-1280x720.png) · [Resultado de demostración](capturas/resultado-1280x720.png) · [Oráculo bloqueado](capturas/oraculo-bloqueado-1280x720.png) · [Mesa del Oráculo](capturas/oraculo-1280x720.png)

La comparación con el boceto llevó a corregir el encuadre del salón, el ajuste tipográfico, las uniones de las baldosas a escala fraccionaria y la alineación del mapa en 4:3. La comprobación de glifos y la captura del Oráculo incluyeron `¬ ∧ ∨ ≡`.

## Comprobaciones

| Comando o recorrido | Resultado |
|---|---|
| `./gradlew :domain:test` | 83 pruebas, sin fallos |
| `./gradlew :core:test` | 16 pruebas, sin fallos |
| `./gradlew :core:build` | Correcto |
| `./gradlew :lwjgl3:build` | Correcto |
| `./gradlew build` | Correcto |
| `./gradlew :lwjgl3:run` | Ventana de 1280×720 y cierre normal |
| `git diff --check` | Sin errores |
| Prueba gráfica a los tres tamaños | Nueva partida, mapa, selección, Ruleta, vuelta al mapa y reentrada en ronda activa, resultado, Póker, aviso de Oráculo bloqueado, menú, Continuar y abandono confirmado |
| Recorrido adicional | Ruleta → Blackjack → Oráculo después de completar Póker. Se comprobó el saldo en cada paso y se capturó la proposición |
| Configuración y recursos | Se alternó la preferencia de movimiento y se cerró mediante Salir. La comprobación OpenGL confirmó la liberación de las texturas del atlas, la fuente y el salón |

Para revisar manualmente, ejecuta `./gradlew :lwjgl3:run`. Inicia una partida, selecciona Ruleta y pulsa **Entrar**. Usa **Mapa** y **Volver a la mesa** antes de jugar una acción. Al cerrar la ronda, comprueba el saldo y la devolución, vuelve al mapa, selecciona Póker y abre la mesa. Prueba **Menú**, **Continuar** y **Configuración** al redimensionar. El flujo de integración y la inyección de fábricas se describen en [la arquitectura](FRONTEND_ARCHITECTURE.md) y [el contrato](SESSION_API_CONTRACT.md).

## Subtareas y criterios de aceptación

| Requisito | Evidencia |
|---|---|
| 1. Pantallas, flujo y estilo | Capturas de menú, mapa, mesa y resultado. Paleta, tipografía y elementos gráficos compartidos |
| 2. Navegación reutilizable | `ScreenNavigator`, `BaseScreen` y `ScreenTransition`. Se comprobó ida, regreso, reentrada y abandono |
| 3. HUD y controles reutilizables | `Hud`, `TokenIndicator`, `StreakIndicator`, `CasinoButton`, `FeltPanel`, `TableIcon`, `TextTooltip`, `ConfirmDialog` y `ResultBanner` |
| 4. Conexión al stub/API | Flujo real con `DemoTableFactory`. El frontend envía la acción publicada por `ActionOption` y presenta `RoundView` y los estados de la sesión |
| A1. Core compila sin nuevas reglas | `:core:test`, `:core:build` y revisión de cambios en la rama |
| A2. Navegación entre pantallas de prueba | Recorridos ejecutados en ventana. El cierre de partida depende de los futuros estados terminales de S1-06 |
| A3. Contrato respetado y ausencia de acceso a graphMap | Las pantallas usan `SessionController`. Los costos, bloqueos, saldos y resultados se leen mediante `GameApi`. `domain` se conservó |
| A4. Ricardo puede verificar la integración | Comandos, recorrido manual, vistas y pruebas del contrato documentados. La revisión humana de Ricardo queda pendiente |

## Hold’em, Oráculo e introducción

La herramienta `tools/poker-visual-test/run.sh` ejecuta el renderer de escritorio para 1024×768, 1280×720, 1366×768, 1536×864, 1920×1080, 1920×1000, 2048×1152 y 2560×1600. Comprueba los límites de los botones y cartas visibles en coordenadas del Stage. Las ocho medidas se aplican al viewport durante las rondas y se capturan en un framebuffer de ese tamaño.

Además, se abrió una ventana maximizada con área cliente de 1920×1043 y una ventana de pantalla completa de 1920×1080. Se cambió una ventana de 960×600 a 1280×720 con una mano en curso. Wayland notificó que el backend no podía consultar la posición de la ventana, pero el área cliente sí cambió y la comprobación de límites pasó.

Se jugaron manos con ambos perfiles, con preflop, flop, turn, river y showdown. Las semillas 3, 42 y 1 produjeron victoria, derrota y empate en juego pasivo. La herramienta también recorrió retirada, todo dentro y apuestas o subidas. El Oráculo se comprobó con el caso de la caja fuerte y un caso generado de cinco preguntas, incluida una resolución fallida con veredictos por pista.

- [Póker en River](capturas/graph-syndicate/poker-river.png), [Showdown](capturas/graph-syndicate/poker-showdown.png) y [ventana maximizada](capturas/graph-syndicate/poker-maximizado.png).
- [Caso activo del Oráculo](capturas/graph-syndicate/oraculo.png), [resultado con una pista incumplida](capturas/graph-syndicate/oraculo-resuelto.png) y [pantalla completa](capturas/graph-syndicate/oraculo-pantalla-completa.png).
- [Las seis escenas de la introducción](CINEMATICA.md#capturas).
