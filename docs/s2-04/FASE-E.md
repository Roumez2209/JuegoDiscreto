# Graph Syndicate · S2-04 · Entrega final

Rama `feature/front-character-selection`. Base `acdb305`. Supervisor Ricardo Esteban Cepeda Gómez. La entrega corresponde al estado local de la rama y el paquete se guarda en `build/s2-04-fase-e/`.

## Ejecución y contenido

La [guía de reproducibilidad](REPRODUCIBILIDAD.md) describe la compilación, la ejecución del JAR con sus atlas incorporados y la regeneración desde los maestros PNG. El ZIP de la fase E corresponde a un paquete histórico de revisión local.

## Cambios principales

| Área | Archivos y responsabilidad |
| --- | --- |
| Navegación y sesión | `GraphSyndicateGame`, `ScreenId` y `SessionController` coordinan la selección, una sesión por confirmación y la identidad cosmética persistente. |
| Personajes | `core/character/` contiene el catálogo de Sexpeda y Dr. Humo, la carga del atlas, las expresiones y el estado de las reacciones y del gato. |
| Pantallas | `MainMenuScreen`, `CharacterSelectionScreen`, `TicketScreen`, `MapScreen`, `TableScreen` y `ResultScreen` integran el flujo, los medallones y la reacción que se puede omitir. `BaseScreen` registra actividad del jugador. |
| Interfaz | `CharacterSelectionCard`, `CharacterPreview`, `CharacterEmotionWidget`, `CatCompanionActor` y `ResultReactionOverlay` dibujan el elenco y sus animaciones. `Hud`, `AnimatedBackground` y `AmbientShader` integran los marcos y la ambientación. |
| Audio | `AudioManager`, `tools/generate_character_audio.py` y los WAV de personaje incorporan sonidos de selección y reacciones. La distribución limpia incluye la pista original versionada. |
| Pruebas y documentación | `CharacterPresentationTest` prueba los secretos por clic, el descanso y la racha cosmética. [Integración de fase C](FASE-C.md) y el informe de fase D documentan la ejecución. |

El inventario exacto de archivos de la rama está en `INVENTARIO.md` del ZIP. Incluye el material histórico de la primera iteración y señala qué quedó fuera del snapshot final.

## Resultados

Pasaron `:domain:test`, `:core:test`, `:core:build` y `:lwjgl3:build`. Los registros contienen **83 pruebas de dominio y 21 de core**, con cero fallos. No hay cambios en `domain`.

La fase D ejecutó LibGDX a **1024 × 768, 1280 × 720 y 1920 × 1080**. Se verificaron la selección, el medallón, la taquilla, el mapa, los secretos de clic y de inactividad del gato, y la liberación de la textura al salir. La validación de victoria y derrota usó un `GameApi` de prueba. El caso DEMO usó la mesa incluida y se comprobó que no activa la reacción de victoria o derrota. El informe conserva los resultados y las capturas por escenario.

## Participación de IA

Codex implementó el frontend, preparó el atlas, sintetizó los efectos de audio, documentó el flujo y ejecutó las comprobaciones. ImageGen generó los conceptos y las hojas de personajes a partir de las referencias facilitadas por Ricardo. Ricardo aprobó los conceptos y pidió los ajustes de parecido y de integración visual. Las capturas proceden del framebuffer de LibGDX durante las pruebas.
