package com.graphsyndicate.domain;

import com.graphsyndicate.domain.demo.DemoAction;
import com.graphsyndicate.domain.demo.DemoTableFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class GameApiContractTest {

    @Test
    void shouldPublishInitialStateAndRejectRequestsThatNeedATable() {
        GameApi api = demo();
        GameState initialState = api.getState();

        assertEquals(GameStatus.IN_PROGRESS, api.getGameStatus());
        assertEquals(RoundPhase.NONE, api.getRoundPhase());
        assertNull(api.getRoundView());
        assertEquals(StartStatus.NOT_AT_TABLE, api.startRound(42L).status());
        assertEquals(ActionStatus.NO_ACTIVE_ROUND, api.playAction(DemoAction.BET_RED).status());
        assertEquals(MoveStatus.INVALID_DESTINATION, api.moveTo(null).status());
        assertEquals(initialState, api.getState());

        List<MoveOption> options = api.getAvailableMoves();
        assertEquals(List.of(new MoveOption(Vertex.ROULETTE, 15, true, MoveStatus.SUCCESS)), options);
        assertThrows(UnsupportedOperationException.class, options::clear);
    }

    @Test
    void shouldChargeOnlyOnMoveAndBlockMovementWhileReadyOrActive() {
        var table = new ScriptedTable(TableType.ROULETTE, 2, 30, RoundOutcome.WON);
        GameApi api = new GameSession(new Graph(), type -> {
            assertEquals(TableType.ROULETTE, type);
            return table;
        });

        assertTrue(api.moveTo(Vertex.ROULETTE).success());
        assertEquals(RoundPhase.READY, api.getRoundPhase());
        assertNull(api.getRoundView());
        GameState entryState = api.getState();
        assertEquals(35, entryState.tokens());
        assertTrue(entryState.playedTables().isEmpty());
        assertEquals(ActionStatus.NO_ACTIVE_ROUND, api.playAction(ScriptedTable.Action.ADVANCE).status());
        assertEquals(MoveStatus.ROUND_NOT_STARTED, api.moveTo(Vertex.POKER).status());
        assertEquals(new MoveOption(Vertex.POKER, 25, false, MoveStatus.ROUND_NOT_STARTED),
                moveOption(api, Vertex.POKER));

        StartResult start = api.startRound(42L);
        assertTrue(start.success());
        assertEquals(start.round(), api.getRoundView());
        assertEquals(15, table.receivedStake);
        assertEquals(42L, table.receivedSeed);
        assertEquals(RoundPhase.ACTIVE, api.getRoundPhase());
        assertEquals(StartStatus.ROUND_ALREADY_ACTIVE, api.startRound(99L).status());
        assertEquals(1, table.startCalls);
        assertEquals(MoveStatus.ROUND_IN_PROGRESS, api.moveTo(Vertex.POKER).status());
        assertEquals(new MoveOption(Vertex.POKER, 25, false, MoveStatus.ROUND_IN_PROGRESS),
                moveOption(api, Vertex.POKER));
        assertEquals(MoveStatus.ROUND_IN_PROGRESS, api.moveTo(Vertex.ROULETTE).status());
        assertEquals(MoveStatus.BONUS_NOT_ALLOWED, api.moveTo(Vertex.SLOT).status());
        assertEquals(entryState, api.getState());
    }

    @Test
    void shouldKeepThePaidEntryWhenAFactoryCannotCreateTheTableYet() {
        var attempts = new AtomicInteger();
        var factory = new DemoTableFactory();
        GameApi api = new GameSession(new Graph(),
                type -> attempts.getAndIncrement() == 0 ? null : factory.create(type));
        assertTrue(api.moveTo(Vertex.ROULETTE).success());
        GameState entryState = api.getState();

        StartResult unavailable = api.startRound(42L);
        assertEquals(StartStatus.TABLE_UNAVAILABLE, unavailable.status());
        assertNull(unavailable.round());
        assertEquals(RoundPhase.READY, api.getRoundPhase());
        assertEquals(entryState, api.getState());

        assertTrue(api.startRound(42L).success());
        assertEquals(entryState, api.getState());
    }

    @Test
    void shouldRejectInvalidActionsWithoutChangingTheRound() {
        GameApi api = demo();
        assertTrue(api.moveTo(Vertex.ROULETTE).success());
        RoundView initialView = api.startRound(42L).round();
        GameState initialState = api.getState();

        assertEquals(ActionStatus.INVALID_ACTION, api.playAction(null).status());
        ActionResult rejected = api.playAction(PokerAction.FOLD);
        assertEquals(ActionStatus.REJECTED_BY_TABLE, rejected.status());
        assertFalse(rejected.finished());
        assertEquals(0, rejected.paidOut());
        assertEquals(initialView, rejected.round());
        assertEquals(initialView, api.getRoundView());
        assertEquals(initialState, api.getState());
        assertEquals(RoundPhase.ACTIVE, api.getRoundPhase());
    }

    @Test
    void shouldDelegateTheActionAndCreditTheGrossPayoutOnlyAtCompletion() {
        var table = new ScriptedTable(TableType.ROULETTE, 2, 30, RoundOutcome.WON);
        GameApi api = new GameSession(new Graph(), type -> table);
        assertTrue(api.moveTo(Vertex.ROULETTE).success());
        var start = api.startRound(42L);
        GameState entryState = api.getState();
        PlayerAction choice = start.round().actions().getFirst().action();

        ActionResult first = api.playAction(choice);
        assertSame(choice, table.lastAction);
        assertTrue(first.accepted());
        assertFalse(first.finished());
        assertEquals(0, first.paidOut());
        assertEquals(0, table.payoutCalls);
        assertEquals(RoundPhase.ACTIVE, api.getRoundPhase());
        assertEquals(entryState, api.getState());

        ActionResult last = api.playAction(choice);
        assertTrue(last.accepted());
        assertTrue(last.finished());
        assertEquals(30, last.paidOut());
        assertEquals(last.round(), api.getRoundView());
        assertEquals(RoundOutcome.WON, last.round().outcome());
        assertEquals(RoundPhase.FINISHED, api.getRoundPhase());
        assertEquals(65, api.getState().tokens());
        assertEquals(Set.of(Vertex.ROULETTE), api.getState().playedTables());
        assertEquals(1, api.getState().winStreak());

        assertEquals(StartStatus.ROUND_ALREADY_FINISHED, api.startRound(42L).status());
        ActionResult repeated = api.playAction(choice);
        assertEquals(ActionStatus.NO_ACTIVE_ROUND, repeated.status());
        assertEquals(0, repeated.paidOut());
        assertEquals(65, api.getState().tokens());
        assertEquals(1, table.payoutCalls);
        assertFalse(start.round().finished());
        assertTrue(entryState.playedTables().isEmpty());
    }

    @Test
    void shouldSettleOnlyOneOfTwoConcurrentClosingActions() throws Exception {
        var table = new ScriptedTable(TableType.ROULETTE, 1, 30, RoundOutcome.WON);
        GameApi api = new GameSession(new Graph(), type -> table);
        assertTrue(api.moveTo(Vertex.ROULETTE).success());
        assertTrue(api.startRound(42L).success());

        try (var executor = Executors.newFixedThreadPool(2)) {
            var results = executor.<ActionResult>invokeAll(List.of(
                    () -> api.playAction(ScriptedTable.Action.ADVANCE),
                    () -> api.playAction(ScriptedTable.Action.ADVANCE)), 5, TimeUnit.SECONDS);
            List<ActionStatus> statuses = List.of(results.get(0).get().status(), results.get(1).get().status());
            assertTrue(statuses.contains(ActionStatus.ACCEPTED));
            assertTrue(statuses.contains(ActionStatus.NO_ACTIVE_ROUND));
        }
        assertEquals(65, api.getState().tokens());
        assertEquals(1, table.payoutCalls);
    }

    @Test
    void shouldChargeForARepeatOnTheSelfLoopAndUseTheTableOutcomeForWinStreak() {
        var tables = new ArrayDeque<>(List.of(
                new ScriptedTable(TableType.ROULETTE, 1, 15, RoundOutcome.WON),
                new ScriptedTable(TableType.ROULETTE, 1, 20, RoundOutcome.DRAW)));
        GameApi api = new GameSession(new Graph(), type -> tables.removeFirst());
        playRound(api, Vertex.ROULETTE);
        assertEquals(50, api.getState().tokens());
        assertEquals(1, api.getState().winStreak());

        assertTrue(api.moveTo(Vertex.ROULETTE).success());
        assertNull(api.getRoundView());
        assertEquals(35, api.getState().tokens());
        assertTrue(api.startRound(43L).success());
        assertEquals(35, api.getState().tokens());
        assertEquals(RoundOutcome.DRAW, api.playAction(ScriptedTable.Action.ADVANCE).round().outcome());
        assertEquals(55, api.getState().tokens());
        assertEquals(0, api.getState().winStreak());
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, Integer.MAX_VALUE})
    void shouldRefuseAnInvalidGrossPayoutWithoutChangingTheBalance(int payout) {
        var table = new ScriptedTable(TableType.ROULETTE, 1, payout, RoundOutcome.WON);
        GameApi api = new GameSession(new Graph(), type -> table);
        assertTrue(api.moveTo(Vertex.ROULETTE).success());
        assertTrue(api.startRound(42L).success());
        GameState entryState = api.getState();

        assertThrows(IllegalStateException.class, () -> api.playAction(ScriptedTable.Action.ADVANCE));
        assertEquals(entryState, api.getState());
    }

    @Test
    void shouldUnlockOracleOnlyAfterAllThreeRequiredRoundsAreFinished() {
        GameApi api = demo();
        playRound(api, Vertex.ROULETTE);
        playRound(api, Vertex.POKER);
        GameState beforeRejection = api.getState();

        assertEquals(50, beforeRejection.tokens());
        assertEquals(MoveStatus.ORACLE_LOCKED, api.moveTo(Vertex.ORACLE).status());
        assertEquals(new MoveOption(Vertex.ORACLE, 40, false, MoveStatus.ORACLE_LOCKED),
                moveOption(api, Vertex.ORACLE));
        assertEquals(beforeRejection, api.getState());

        playRound(api, Vertex.ROULETTE);
        assertTrue(api.moveTo(Vertex.BLACKJACK).success());
        assertFalse(api.getState().playedTables().contains(Vertex.BLACKJACK));
        assertEquals(MoveStatus.ROUND_NOT_STARTED, api.moveTo(Vertex.ORACLE).status());
        assertTrue(api.startRound(42L).success());
        assertEquals(MoveStatus.ROUND_IN_PROGRESS, api.moveTo(Vertex.ORACLE).status());
        assertTrue(api.playAction(DemoAction.STAND).finished());

        assertEquals(new MoveOption(Vertex.ORACLE, 40, true, MoveStatus.SUCCESS), moveOption(api, Vertex.ORACLE));
        assertEquals(RoundOutcome.DEMO, playRound(api, Vertex.ORACLE).round().outcome());
        assertEquals(Set.of(Vertex.ROULETTE, Vertex.POKER, Vertex.BLACKJACK, Vertex.ORACLE),
                api.getState().playedTables());
        assertEquals(GameStatus.IN_PROGRESS, api.getGameStatus());
        assertEquals(0, api.getState().winStreak());
        assertTrue(api.getAvailableMoves().stream().noneMatch(option -> option.destination() == Vertex.SLOT));
    }

    @Test
    void shouldKeepHiddenPokerCardsOutOfThePublicSnapshot() {
        GameApi api = demo();
        playRound(api, Vertex.ROULETTE);
        assertTrue(api.moveTo(Vertex.POKER).success());
        RoundView view = api.startRound(42L).round();

        assertEquals(TableType.POKER, view.table());
        assertEquals(List.of(new ViewItem("house.card.0", "Casa", "HIDDEN", ViewKind.CARD)),
                view.items().stream().filter(item -> item.id().startsWith("house.card.")).toList());
        assertThrows(UnsupportedOperationException.class, view.items()::clear);
        assertThrows(UnsupportedOperationException.class, view.actions()::clear);
        assertThrows(UnsupportedOperationException.class, api.getState().playedTables()::clear);
    }

    @Test
    void shouldDetachTheRoundViewFromInputCollections() {
        var items = new ArrayList<>(List.of(new ViewItem("question", "Question", "p", ViewKind.LOGIC)));
        var actions = new ArrayList<>(List.of(new ActionOption(DemoAction.ANSWER_TRUE, "True")));
        RoundView snapshot = new RoundView(TableType.ORACLE, "Oracle", "Demo", false,
                RoundOutcome.PENDING, items, actions);

        items.clear();
        actions.clear();

        assertEquals(1, snapshot.items().size());
        assertEquals(1, snapshot.actions().size());
    }

    @ParameterizedTest
    @EnumSource(TableType.class)
    void shouldProvideACompleteDemoPreviewForEveryTable(TableType type) {
        var factory = new DemoTableFactory();
        InspectableTable table = factory.create(type);
        assertNotSame(table, factory.create(type));
        int stake = type == TableType.SLOT ? 0 : 15;
        table.start(stake, 42L);

        RoundView view = table.view();
        assertEquals(type, view.table());
        assertEquals(RoundOutcome.PENDING, view.outcome());
        assertFalse(view.items().isEmpty());
        assertFalse(view.actions().isEmpty());
        assertThrows(IllegalStateException.class, table::payout);

        TurnResult turn = table.act(view.actions().getFirst().action());
        assertTrue(turn.accepted());
        assertTrue(turn.finished());
        assertEquals(RoundOutcome.DEMO, table.view().outcome());
        assertTrue(table.view().actions().isEmpty());
        assertEquals(stake, table.payout());
    }

    private static GameApi demo() {
        return new GameSession(new Graph(), new DemoTableFactory());
    }

    private static MoveOption moveOption(GameApi api, Vertex destination) {
        return api.getAvailableMoves().stream()
                .filter(option -> option.destination() == destination)
                .findFirst()
                .orElseThrow();
    }

    private static ActionResult playRound(GameApi api, Vertex destination) {
        assertTrue(api.moveTo(destination).success());
        assertTrue(api.startRound(42L).success());
        ActionResult result = api.playAction(api.getRoundView().actions().getFirst().action());
        assertTrue(result.accepted());
        assertTrue(result.finished());
        return result;
    }
}
