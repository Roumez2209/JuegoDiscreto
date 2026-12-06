package com.graphsyndicate.core.session;

import com.graphsyndicate.domain.table.ActionOption;
import com.graphsyndicate.domain.GameApi;
import com.graphsyndicate.domain.MoveOption;
import com.graphsyndicate.domain.table.RoundOutcome;
import com.graphsyndicate.domain.RoundPhase;
import com.graphsyndicate.domain.table.TableType;
import com.graphsyndicate.domain.map.Vertex;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Drives the real GameSession with the S1-06 demo tables through the controller, as the screens do.
 * Expected values are read from the session, not recomputed.
 */
class DemoSessionFlowTest {

    private static MoveOption route(SessionController controller, Vertex destination) {
        return controller.availableMoves().stream()
                .filter(move -> move.destination() == destination)
                .findFirst()
                .orElseThrow();
    }

    @Test
    void mapToTableToResultAndBack() {
        SessionController controller = new SessionController(GameApiFactories.demo().get());

        UiStep move = controller.move(route(controller, Vertex.ROULETTE));
        assertEquals(UiStep.Kind.OPEN_TABLE, move.kind());
        assertEquals(RoundPhase.READY, controller.roundPhase());
        int afterEntry = controller.state().tokens();

        UiStep shown = controller.enterRound();
        assertEquals(UiStep.Kind.SHOW_ROUND, shown.kind());
        assertEquals(TableType.ROULETTE, shown.round().table());
        assertFalse(shown.round().actions().isEmpty());

        ActionOption first = shown.round().actions().get(0);
        UiStep done = controller.act(first);
        assertEquals(UiStep.Kind.ROUND_FINISHED, done.kind());
        assertEquals(RoundOutcome.DEMO, done.round().outcome());
        assertEquals(afterEntry + done.paidOut(), controller.state().tokens());
        assertTrue(controller.state().playedTables().contains(Vertex.ROULETTE));

        assertEquals(RoundPhase.FINISHED, controller.roundPhase());
        assertFalse(controller.hasPendingRound());
    }

    @Test
    void eachFactoryCallCreatesAnIndependentSession() {
        GameApi first = GameApiFactories.demo().get();
        GameApi second = GameApiFactories.demo().get();
        assertNotSame(first, second);
        new SessionController(first).move(route(new SessionController(first), Vertex.ROULETTE));
        assertEquals(Vertex.START, second.getState().currentVertex());
    }
}
