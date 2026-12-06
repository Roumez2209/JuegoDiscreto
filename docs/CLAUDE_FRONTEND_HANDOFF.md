# Integración del frontend LibGDX — S1-06

Usa `GameApi` para el mapa y las mesas. `core` ya recibe `domain` mediante `implementation project(':domain')`. Crea una sesión por partida dentro de `core` y comparte esa referencia entre las pantallas. `lwjgl3` arranca la aplicación.

`DemoTableFactory` permite prototipar las cinco pantallas con datos fijos. Una acción válida termina la ronda de demo y devuelve la entrada completa con resultado `RoundOutcome.DEMO`. Los botones, IDs y resultados del demo son ejemplos temporales. Cada mesa real aportará sus reglas, acciones y vista mediante el mismo contrato.

## Flujo de pantalla

1. En el mapa, usa `api.getState()` para la posición y el saldo. Dibuja las rutas de `api.getAvailableMoves()` con `destination()`, `cost()` y `enabled()`. Si una ruta está bloqueada, `reason()` indica el motivo tipado. Una ruta habilitada pasa las reglas del movimiento. La fábrica se comprueba al usar `moveTo()`.
2. Al elegir una ruta, llama a `api.moveTo(option.destination())`. Si `success()` devuelve `false`, muestra `message()` y conserva la pantalla. `TABLE_UNAVAILABLE` indica que falta la mesa y `TABLE_ERROR` indica un fallo al prepararla. En ambos casos se conserva el saldo. Tras el éxito, el saldo ya refleja el cobro y la fase es `READY`.
3. Al entrar a la pantalla de mesa en fase `READY`, llama a `api.startRound()` una sola vez desde `Screen.show()` o el evento de entrada. Reserva `render()` para dibujar la vista existente. La sesión obtiene la semilla y se la entrega a la mesa preparada.
4. Dibuja los `ViewItem` de `api.getRoundView()` con su `kind()` y crea un botón por cada `ActionOption`. En el evento de clic, envía exactamente el objeto almacenado en la opción.
5. Actualiza la vista tras cada acción aceptada. Si `result.finished()` es `true`, muestra `result.round().outcome()` y el saldo de `api.getState().tokens()`. `result.paidOut()` sirve para mostrar la devolución acreditada. Desde `FINISHED`, vuelve al mapa y vuelve a consultar sus opciones.

Si `startRound()` o `playAction()` devuelve `TABLE_ERROR`, muestra `message()` y vuelve al mapa. Consulta de nuevo el vértice, el saldo y las rutas. El checkpoint recupera también la fase y la vista anterior. `round()` puede contener una vista final de otra mesa aunque `ActionResult.finished()` sea `false`. El próximo clic de movimiento prepara una mesa nueva. Un rechazo normal de acción mantiene la pantalla de la ronda actual.

## Ejemplo de integración

Este ejemplo coordina eventos y deja las llamadas de dibujo a la interfaz `Views`, que implementarán las pantallas de LibGDX. Conecta el clic de ruta del mapa a `onRouteClicked`, `Screen.show()` de la mesa a `onRoundShown` y cada botón de acción a `onActionClicked` con la opción recibida de `RoundView.actions()`. `openRoundScreen()` representa el cambio de pantalla, por ejemplo con `Game.setScreen()`.

```java
import com.graphsyndicate.domain.table.ActionOption;
import com.graphsyndicate.domain.ActionResult;
import com.graphsyndicate.domain.ActionStatus;
import com.graphsyndicate.domain.GameApi;
import com.graphsyndicate.domain.GameSession;
import com.graphsyndicate.domain.GameState;
import com.graphsyndicate.domain.map.Graph;
import com.graphsyndicate.domain.MoveOption;
import com.graphsyndicate.domain.MoveResult;
import com.graphsyndicate.domain.RoundPhase;
import com.graphsyndicate.domain.table.RoundView;
import com.graphsyndicate.domain.StartResult;
import com.graphsyndicate.domain.StartStatus;
import com.graphsyndicate.domain.demo.DemoTableFactory;
import java.util.List;

final class DemoRoundFlow {
    interface Views {
        void showMap(GameState state, List<MoveOption> moves);
        void openRoundScreen();
        void showRound(RoundView round, int tokens);
        void showCompletedRound(RoundView round, int paidOut, int tokens);
        void showMessage(String message);
    }

    private final GameApi api = new GameSession(new Graph(), new DemoTableFactory());
    private final Views views;

    DemoRoundFlow(Views views) {
        this.views = views;
    }

    void showMap() {
        views.showMap(api.getState(), api.getAvailableMoves());
    }

    void onRouteClicked(MoveOption option) {
        MoveResult move = api.moveTo(option.destination());
        if (!move.success()) {
            views.showMessage(move.message());
            return;
        }
        views.openRoundScreen();
    }

    // LibGDX calls Screen.show() when entering the round screen.
    void onRoundShown() {
        if (api.getRoundPhase() == RoundPhase.READY) {
            StartResult start = api.startRound();
            if (start.status() == StartStatus.TABLE_ERROR) {
                showMap();
                views.showMessage(start.message());
            } else if (start.success()) {
                views.showRound(start.round(), api.getState().tokens());
            } else {
                views.showMessage(start.message());
            }
            return;
        }

        RoundView current = api.getRoundView();
        if (current != null) {
            views.showRound(current, api.getState().tokens());
        }
    }

    void onActionClicked(ActionOption option) {
        ActionResult result = api.playAction(option.action());
        if (result.status() == ActionStatus.TABLE_ERROR) {
            showMap();
            views.showMessage(result.message());
        } else if (!result.accepted()) {
            views.showMessage(result.message());
        } else if (result.finished()) {
            views.showCompletedRound(result.round(), result.paidOut(), api.getState().tokens());
        } else {
            views.showRound(result.round(), api.getState().tokens());
        }
    }
}
```

Al empezar la partida y al pulsar **Volver al mapa** tras un cierre, llama a `showMap()`. En `showRound`, dibuja las cartas, símbolos y demás campos desde `round.items()`, y crea los botones desde `round.actions()`. En `showCompletedRound`, muestra `round.outcome()` y el saldo recibido. Un campo `CARD` con valor `HIDDEN` se dibuja con el reverso de una carta. Los mensajes son texto visible y los enums controlan las decisiones de la interfaz. El frontend toma resultados, opciones y saldo de la sesión.

## Campos de ejemplo del demo

| Mesa | IDs de vista | Acciones disponibles en el demo |
| --- | --- | --- |
| Ruleta | `wheel`, `stake`, `wheel.result` al finalizar | `BET_RED`, `BET_BLACK` |
| Póker | `player.card.0`, `player.card.1`, `house.card.0` | `PokerAction.CONTINUE`, `PokerAction.FOLD` |
| Blackjack | `player.card.0`, `player.card.1`, `dealer.card.0` | `HIT`, `STAND` |
| SLOT | `reel.0`, `reel.1`, `reel.2` | `SPIN` |
| Oráculo | `question` | `ANSWER_TRUE`, `ANSWER_FALSE` |

Para llegar a Oráculo con el demo, completa las rondas siguiendo `START → ROULETTE → POKER → ROULETTE → BLACKJACK → ORACLE`. Para la pantalla de SLOT, prepara una vista de prueba en un fixture de dominio y pásala al renderizador. El mapa reserva SLOT para el futuro evento de bonus.

```java
// Domain fixture for the SLOT preview.
InspectableTable slot = new DemoTableFactory().create(TableType.SLOT);
slot.start(0, 42L);
RoundView slotPreview = slot.view();
```

`RouletteRules` ya genera las 49 apuestas y aplica las reglas de Ruleta. La futura `RouletteTable` se encargará de integrarlas y publicar sus propias acciones y vistas. Los controles reales de cada mesa requieren acordar esos datos con el equipo. Por ahora, `getGameStatus()` devuelve `IN_PROGRESS`. Las condiciones finales de victoria y derrota, y la activación y el regreso de SLOT, quedan pendientes. El [contrato de sesión](SESSION_API_CONTRACT.md) detalla las fases, respuestas y obligaciones de cada mesa.
