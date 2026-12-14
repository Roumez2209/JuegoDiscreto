# Presentación del casino y cierre de partida

## Contrato y recorrido

La aplicación de escritorio usa `CasinoTableFactory`. Ruleta, Póker, Blackjack y Oráculo se resuelven con las mesas reales de dominio. `SessionController` traduce los resultados para la pantalla. Los renderizadores consumen `RoundView`, y las acciones vuelven a la sesión mediante `ActionOption`. La presentación no decide resultados ni consume la semilla de una ronda.

- **Blackjack** conserva el reparto, el dorso de la carta oculta, los controles HIT y STAND, la revelación de la casa y la repetición pagada. La respuesta emocional al marcador del jugador se aplica cuando la carta y el marcador ya son visibles.
- **SLOT** comienza en la sesión después de liquidar una mesa principal. La mesa anuncia el bonus, abre la ronda pendiente y reproduce los símbolos identificados por `reel.0`, `reel.1` y `reel.2`. Los rodillos dejan ver esos valores por turnos. El resultado presenta el premio bruto y el saldo confirmados. Después del resumen, se vuelve al mapa con el vértice restaurado por el dominio. La política de producción continúa desactivada. La fábrica contiene la mesa real y sigue pendiente la condición oficial de activación.
- **Oráculo** muestra el retrato del atlas del casino, la fórmula publicada y un control por variable. Envía una única `OracleAction` desde el formulario. El backend decide si la asignación es válida y satisface la fórmula.
- **Mapa** muestra 13 conexiones de navegación en Jugador y 19 en Matemático. Las seis de SLOT son violetas discontinuas y se excluyen de la navegación voluntaria.

## Personajes y conversaciones

`TableMood` interpreta el marcador propio, saldo, entrada, racha y desenlace visible. La evaluación prestada por el minijuego sigue en dominio. Las expresiones y poses salen de los atlas existentes de Sexpeda y Dr. Humo. Los acompañantes mantienen su controlador de reacciones.

`TableDialogue` ocupa una fila propia. Usa una frase del crupier, rival, mecánico u Oráculo, seguida por la respuesta del protagonista. Una conversación de mayor prioridad puede interrumpir otra de menor prioridad. Los estados de la casa se seleccionan por eventos públicos, independientemente de las cartas privadas. Con movimiento reducido aparece de inmediato la respuesta del protagonista. La voz y la animación de expresiones de los crupieres disponen del repertorio de recursos existente.

## Cierre

El controlador permite consumir la secuencia una vez por sesión y solo si `GameStatus` es terminal. En la derrota, el encargado anuncia el cierre y las puertas se cierran tras la salida. En la victoria, el Oráculo reconoce la solución, se celebra y suena la pista Celestial. Se puede omitir la escena. El resumen presenta saldo, mesas y racha, y ofrece nueva partida o menú.

## Audio y recursos

Se reutilizan las pistas del proyecto, los efectos PCM de `assets/casino/audio` y el atlas de la taquilla. El encargado es el dueño del casino del atlas original. El motor mantiene el fundido musical, los límites de voces y las preferencias independientes de volumen. SLOT usa arranque, golpe estéreo por rodillo y señal final con la mezcla compartida. No se añadieron archivos gráficos ni audio de terceros. [Inventario y procedencia de recursos](ASSET_MANIFEST.md).

## Reproducción

```bash
./gradlew clean build
./gradlew :domain:test :core:test
./gradlew :lwjgl3:run
git diff --check
```

`SlotPresentationFlowTest` inyecta una política controlada dentro de la prueba con una sesión real. `FinaleFlowTest` alcanza ambos estados terminales con mesas reales. `TableMoodTest` verifica las prioridades de contexto y la independencia respecto a la carta oculta. Para revisar la presentación, seleccionar un perfil, completar las mesas principales y visitar el Oráculo. Otra partida puede terminar al agotar las rutas pagables. El flujo de SLOT requiere el fixture de prueba mientras siga desactivada su condición de producción.

### Validación de esta integración

El build limpio ejecutó 133 pruebas de dominio y 58 de frontend. Una ejecución de escritorio con semillas controladas comprobó victoria ante el Oráculo, derrota tras las rondas de Ruleta, repetición, bonus gratuito con retorno a Ruleta, Póker, Blackjack y ambos modos de mapa. Se recorrió de nuevo la victoria con movimiento reducido y música y efectos silenciados. Se comprobó la adaptación del Oráculo y del diálogo de configuración en las cinco resoluciones solicitadas. El audio se verificó mediante el flujo y la configuración ejecutados. La evaluación auditiva de la mezcla queda pendiente.

## Identidad de sesión y presencia de la mesa

`CharacterTheme` deriva sus acentos de los colores del perfil mostrado en la selección. Sexpeda conserva carmesí y oro sobre iluminación verdosa. Dr. Humo conserva azul y marfil sobre iluminación nocturna. El fondo, la cuenta de fichas, las rutas destacadas y controles del Oráculo leen la identidad de la sesión. Al salir de la sesión se restablece la paleta común. Los colores de cartas, ruleta, error y éxito mantienen su significado.

`DealerPortrait` separa el retrato original de la mano del crupier y del acento de iluminación. Se usa en Póker y Oráculo. Los gestos y las conversaciones se disparan con acciones públicas como una apuesta, una retirada o un todo dentro. Los efectos respetan movimiento reducido y reutilizan sonidos y atlas de Graph Syndicate. [Reglas y contrato de Texas Hold’em](TEXAS_HOLDEM.md).
