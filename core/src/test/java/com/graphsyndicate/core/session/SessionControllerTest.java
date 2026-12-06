package com.graphsyndicate.core.session;

import com.graphsyndicate.domain.table.ActionOption;
import com.graphsyndicate.domain.ActionResult;
import com.graphsyndicate.domain.ActionStatus;
import com.graphsyndicate.domain.MoveOption;
import com.graphsyndicate.domain.MoveResult;
import com.graphsyndicate.domain.MoveStatus;
import com.graphsyndicate.domain.table.PlayerAction;
import com.graphsyndicate.domain.table.RoundOutcome;
import com.graphsyndicate.domain.RoundPhase;
import com.graphsyndicate.domain.table.RoundView;
import com.graphsyndicate.domain.StartResult;
import com.graphsyndicate.domain.StartStatus;
import com.graphsyndicate.domain.table.TableType;
import com.graphsyndicate.domain.map.Vertex;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class SessionControllerTest {

    private enum TestAction implements PlayerAction { GO }

    private static final ActionOption GO = new ActionOption(TestAction.GO, "Go");
    private static final MoveOption TO_ROULETTE = new MoveOption(Vertex.ROULETTE, 15, true, MoveStatus.SUCCESS);

    private FakeGameApi api;
    private SessionController controller;

    @BeforeEach
    void setUp() {
        api = new FakeGameApi();
        controller = new SessionController(api);
    }

    private static RoundView view(boolean finished) {
        return new RoundView(TableType.ROULETTE, "Ruleta", "msg", finished,
                finished ? RoundOutcome.WON : RoundOutcome.PENDING, List.of(), finished ? List.of() : List.of(GO));
    }

    @Test
    void acceptedMoveOpensTheTable() {
        api.moveResult = new MoveResult(MoveStatus.SUCCESS, "ok");
        UiStep step = controller.move(TO_ROULETTE);
        assertEquals(UiStep.Kind.OPEN_TABLE, step.kind());
        assertEquals(List.of(Vertex.ROULETTE), api.moves);
    }

    @Test
    void rejectedMoveStaysWithTheSessionMessage() {
        api.moveResult = new MoveResult(MoveStatus.INSUFFICIENT_TOKENS, "No alcanza");
        UiStep step = controller.move(TO_ROULETTE);
        assertEquals(UiStep.Kind.STAY, step.kind());
        assertEquals("No alcanza", step.message());
    }

    @Test
    void enteringAReadyRoundStartsItOnce() {
        api.phase = RoundPhase.READY;
        RoundView started = view(false);
        api.startResult = new StartResult(StartStatus.STARTED, "Round started", started);
        UiStep step = controller.enterRound();
        assertEquals(UiStep.Kind.SHOW_ROUND, step.kind());
        assertSame(started, step.round());
        assertEquals(1, api.startCalls);
    }

    @Test
    void enteringAnActiveRoundShowsItWithoutStartingAgain() {
        api.phase = RoundPhase.ACTIVE;
        api.view = view(false);
        UiStep step = controller.enterRound();
        assertEquals(UiStep.Kind.SHOW_ROUND, step.kind());
        assertSame(api.view, step.round());
        assertEquals(0, api.startCalls);
    }

    @Test
    void tableErrorOnStartReturnsToMap() {
        api.phase = RoundPhase.READY;
        api.startResult = new StartResult(StartStatus.TABLE_ERROR, "Fallo de mesa", null);
        UiStep step = controller.enterRound();
        assertEquals(UiStep.Kind.RETURN_TO_MAP, step.kind());
        assertEquals("Fallo de mesa", step.message());
    }

    @Test
    void tableErrorRestoringAFinishedViewStillReturnsToMap() {
        api.phase = RoundPhase.READY;
        api.view = view(true); // restored view of a previous table, as documented in the contract
        api.startResult = new StartResult(StartStatus.TABLE_ERROR, "Fallo", api.view);
        assertEquals(UiStep.Kind.RETURN_TO_MAP, controller.enterRound().kind());
    }

    @Test
    void noRoundReturnsToMap() {
        api.phase = RoundPhase.NONE;
        assertEquals(UiStep.Kind.RETURN_TO_MAP, controller.enterRound().kind());
    }

    @Test
    void actionSendsExactlyTheStoredObject() {
        api.actionResult = new ActionResult(ActionStatus.ACCEPTED, "ok", false, 0, view(false));
        controller.act(GO);
        assertEquals(1, api.actions.size());
        assertSame(TestAction.GO, api.actions.get(0));
    }

    @Test
    void finishingActionReportsTheSessionPayout() {
        RoundView finalView = view(true);
        api.actionResult = new ActionResult(ActionStatus.ACCEPTED, "fin", true, 30, finalView);
        UiStep step = controller.act(GO);
        assertEquals(UiStep.Kind.ROUND_FINISHED, step.kind());
        assertEquals(30, step.paidOut());
        assertSame(finalView, step.round());
    }

    @Test
    void reenteringAFinishedRoundKeepsTheLastPayout() {
        api.actionResult = new ActionResult(ActionStatus.ACCEPTED, "fin", true, 30, view(true));
        controller.act(GO);
        api.phase = RoundPhase.FINISHED;
        api.view = view(true);
        UiStep step = controller.enterRound();
        assertEquals(UiStep.Kind.ROUND_FINISHED, step.kind());
        assertEquals(30, step.paidOut());
    }

    @Test
    void finishedRoundWithoutKnownPayoutReportsUnknown() {
        api.phase = RoundPhase.FINISHED;
        api.view = view(true);
        assertEquals(UiStep.UNKNOWN_PAYOUT, controller.enterRound().paidOut());
    }

    @Test
    void rejectedActionStaysOnTheRound() {
        api.actionResult = new ActionResult(ActionStatus.REJECTED_BY_TABLE, "No válida", false, 0, view(false));
        UiStep step = controller.act(GO);
        assertEquals(UiStep.Kind.STAY, step.kind());
        assertEquals("No válida", step.message());
    }

    @Test
    void tableErrorDuringActionReturnsToMap() {
        api.actionResult = new ActionResult(ActionStatus.TABLE_ERROR, "Fallo", false, 0, null);
        UiStep step = controller.act(GO);
        assertEquals(UiStep.Kind.RETURN_TO_MAP, step.kind());
        assertNull(step.round());
    }
}
