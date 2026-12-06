package com.graphsyndicate.domain;

import com.graphsyndicate.domain.games.poker.PokerAction;

import com.graphsyndicate.domain.table.ActionOption;
import com.graphsyndicate.domain.table.InspectableTable;
import com.graphsyndicate.domain.table.PlayerAction;
import com.graphsyndicate.domain.table.RoundOutcome;
import com.graphsyndicate.domain.table.RoundView;
import com.graphsyndicate.domain.table.TableType;
import com.graphsyndicate.domain.table.TurnResult;
import com.graphsyndicate.domain.table.ViewItem;
import com.graphsyndicate.domain.table.ViewKind;

import com.graphsyndicate.domain.map.Graph;
import com.graphsyndicate.domain.map.Vertex;

import com.graphsyndicate.domain.demo.DemoAction;
import com.graphsyndicate.domain.demo.DemoTableFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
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
        assertEquals(StartStatus.NOT_AT_TABLE, api.startRound().status());
        assertEquals(ActionStatus.NO_ACTIVE_ROUND, api.playAction(DemoAction.BET_RED).status());
        assertEquals(MoveStatus.INVALID_DESTINATION, api.moveTo(null).status());
        assertEquals(initialState, api.getState());

        List<MoveOption> options = api.getAvailableMoves();
        assertEquals(List.of(new MoveOption(Vertex.ROULETTE, 15, true, MoveStatus.SUCCESS)), options);
        assertThrows(UnsupportedOperationException.class, options::clear);
    }

    @Test
    void shouldChargeOnlyOnMoveAndBlockMovementWhileReadyOrActive() {
        // Keep the table and count the factory calls so we can see when this exact object is created and started.
        var table = new ScriptedTable(TableType.ROULETTE, 2, 30, RoundOutcome.WON);
        var creations = new AtomicInteger();
        var seedRequests = new AtomicInteger();
        GameSession api = new GameSession(new Graph(), type -> {
            assertEquals(TableType.ROULETTE, type);
            creations.incrementAndGet();
            return table;
        }, () -> {
            seedRequests.incrementAndGet();
            return 42L;
        });

        assertEquals(StartStatus.NOT_AT_TABLE, api.startRound().status());
        assertEquals(0, seedRequests.get());

        // Looking at the map must not create a table. The move creates it and leaves it in READY.
        assertTrue(api.canMoveTo(Vertex.ROULETTE));
        assertTrue(moveOption(api, Vertex.ROULETTE).enabled());
        assertEquals(0, creations.get());

        assertTrue(api.moveTo(Vertex.ROULETTE).success());
        assertEquals(1, creations.get());
        assertEquals(0, table.startCalls);
        assertEquals(0, seedRequests.get());
        assertEquals(RoundPhase.READY, api.getRoundPhase());
        assertNull(api.getRoundView());
        GameState entryState = api.getState();
        assertEquals(35, entryState.tokens());
        assertTrue(entryState.playedTables().isEmpty());
        assertEquals(ActionStatus.NO_ACTIVE_ROUND, api.playAction(ScriptedTable.Action.ADVANCE).status());
        assertEquals(MoveStatus.ROUND_NOT_STARTED, api.moveTo(Vertex.POKER).status());
        assertEquals(new MoveOption(Vertex.POKER, 25, false, MoveStatus.ROUND_NOT_STARTED),
                moveOption(api, Vertex.POKER));

        // The table that was created on entry receives the fee and seed without another factory call.
        StartResult start = api.startRound();
        assertTrue(start.success());
        assertEquals(start.round(), api.getRoundView());
        assertEquals(15, table.receivedStake);
        assertEquals(42L, table.receivedSeed);
        assertEquals(RoundPhase.ACTIVE, api.getRoundPhase());
        assertEquals(StartStatus.ROUND_ALREADY_ACTIVE, api.startRound().status());
        assertEquals(1, table.startCalls);
        assertEquals(1, creations.get());
        assertEquals(1, seedRequests.get());
        assertEquals(MoveStatus.ROUND_IN_PROGRESS, api.moveTo(Vertex.POKER).status());
        assertEquals(new MoveOption(Vertex.POKER, 25, false, MoveStatus.ROUND_IN_PROGRESS),
                moveOption(api, Vertex.POKER));
        assertEquals(MoveStatus.ROUND_IN_PROGRESS, api.moveTo(Vertex.ROULETTE).status());
        assertEquals(MoveStatus.BONUS_NOT_ALLOWED, api.moveTo(Vertex.SLOT).status());
        assertEquals(entryState, api.getState());
    }

    @Test
    void shouldBlockARequiredTableWhenTheSessionHasNoFactoryInstalled() {
        // With the default factory we already know Roulette is missing, even before trying to move.
        var api = new GameSession(new Graph());

        assertFalse(api.canMoveTo(Vertex.ROULETTE));
        assertEquals(new MoveOption(Vertex.ROULETTE, 15, false, MoveStatus.TABLE_UNAVAILABLE),
                moveOption(api, Vertex.ROULETTE));
        assertEquals(MoveStatus.TABLE_UNAVAILABLE, api.moveTo(Vertex.ROULETTE).status());
        assertEquals(Vertex.START, api.getState().currentVertex());
        assertEquals(50, api.getState().tokens());
        assertEquals(RoundPhase.NONE, api.getRoundPhase());
    }

    @Test
    void shouldNotChargeWhenTableIsPermanentlyUnavailable() {
        // Pretend the factory can never build this table. Compare the session with its state before the request.
        GameApi api = new GameSession(new Graph(), type -> null);
        GameState before = api.getState();

        assertEquals(MoveStatus.TABLE_UNAVAILABLE, api.moveTo(Vertex.ROULETTE).status());
        assertEquals(before, api.getState());
        assertEquals(RoundPhase.NONE, api.getRoundPhase());
        assertNull(api.getRoundView());
        assertEquals(StartStatus.NOT_AT_TABLE, api.startRound().status());
    }

    @Test
    void shouldKeepTheFinishedRoundWhenTheNextTableIsUnavailable() {
        // Finish Roulette normally and make only Poker unavailable.
        var factory = new DemoTableFactory();
        GameApi api = new GameSession(new Graph(), type -> type == TableType.POKER ? null : factory.create(type));
        RoundView finishedView = playRound(api, Vertex.ROULETTE).round();
        GameState before = api.getState();

        assertEquals(MoveStatus.TABLE_UNAVAILABLE, api.moveTo(Vertex.POKER).status());
        assertEquals(before, api.getState());
        assertEquals(RoundPhase.FINISHED, api.getRoundPhase());
        // The frontend should still get the exact same final view it had before the failed move.
        assertSame(finishedView, api.getRoundView());
    }

    @Test
    void shouldRejectTheWrongTableTypeBeforeCharging() {
        // The factory returns a real object, but it is a Poker table when we asked for Roulette.
        var factory = new DemoTableFactory();
        GameApi api = new GameSession(new Graph(), type -> factory.create(TableType.POKER));
        GameState before = api.getState();

        assertEquals(MoveStatus.TABLE_ERROR, api.moveTo(Vertex.ROULETTE).status());
        assertEquals(before, api.getState());
        assertEquals(RoundPhase.NONE, api.getRoundPhase());
        assertNull(api.getRoundView());
    }

    @Test
    void shouldKeepTheFinishedRoundWhenTheFactoryThrows() {
        var factory = new DemoTableFactory();
        var failure = new IllegalStateException("Factory could not create Poker");
        GameApi api = new GameSession(new Graph(), type -> {
            if (type == TableType.POKER) {
                throw failure;
            }
            return factory.create(type);
        });
        RoundView finishedView = playRound(api, Vertex.ROULETTE).round();
        GameState before = api.getState();

        // The factory runs before the checkpoint, the charge and the move.
        assertEquals(MoveStatus.TABLE_ERROR, api.moveTo(Vertex.POKER).status());
        assertRestored(api, before, RoundPhase.FINISHED, finishedView);
    }

    @Test
    void shouldKeepTheFinishedRoundWhenTheTableTypeCheckThrows() {
        var factory = new DemoTableFactory();
        var brokenTable = new ScriptedTable(TableType.POKER, 1, 0, RoundOutcome.LOST) {
            @Override
            public TableType type() {
                throw new IllegalStateException("Could not read the table type");
            }
        };
        GameApi api = new GameSession(new Graph(),
                type -> type == TableType.POKER ? brokenTable : factory.create(type));
        RoundView finishedView = playRound(api, Vertex.ROULETTE).round();
        GameState before = api.getState();

        // Getting a table back is not enough if we cannot verify its type before charging.
        assertEquals(MoveStatus.TABLE_ERROR, api.moveTo(Vertex.POKER).status());
        assertRestored(api, before, RoundPhase.FINISHED, finishedView);
    }

    @Test
    void shouldRetryTheMoveWhenAFactoryCannotCreateTheTableYet() {
        // The first factory call returns null. The second makes the table available.
        var attempts = new AtomicInteger();
        var factory = new DemoTableFactory();
        GameApi api = new GameSession(new Graph(),
                type -> attempts.getAndIncrement() == 0 ? null : factory.create(type));
        GameState before = api.getState();
        assertEquals(MoveStatus.TABLE_UNAVAILABLE, api.moveTo(Vertex.ROULETTE).status());
        assertEquals(before, api.getState());
        assertEquals(RoundPhase.NONE, api.getRoundPhase());
        assertNull(api.getRoundView());

        // We retry the move first because the failed request did not create or pay for a round.
        assertTrue(api.moveTo(Vertex.ROULETTE).success());
        assertEquals(RoundPhase.READY, api.getRoundPhase());
        assertEquals(35, api.getState().tokens());

        assertTrue(api.startRound().success());
        assertEquals(35, api.getState().tokens());
        assertEquals(2, attempts.get());
    }

    @Test
    void shouldRejectInvalidActionsWithoutChangingTheRound() {
        GameApi api = demo();
        assertTrue(api.moveTo(Vertex.ROULETTE).success());
        RoundView initialView = api.startRound().round();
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

        // The rejected actions left the same paid round open for a valid action.
        ActionResult completed = api.playAction(DemoAction.BET_RED);
        assertTrue(completed.finished());
        assertEquals(15, completed.paidOut());
        assertEquals(50, api.getState().tokens());
    }

    @Test
    void shouldDelegateTheActionAndCreditTheGrossPayoutOnlyAtCompletion() {
        var table = new ScriptedTable(TableType.ROULETTE, 2, 30, RoundOutcome.WON);
        GameApi api = new GameSession(new Graph(), type -> table);
        assertTrue(api.moveTo(Vertex.ROULETTE).success());
        var start = api.startRound();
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

        assertEquals(StartStatus.ROUND_ALREADY_FINISHED, api.startRound().status());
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
        assertTrue(api.startRound().success());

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
        var firstTable = new ScriptedTable(TableType.ROULETTE, 1, 15, RoundOutcome.WON);
        var secondTable = new ScriptedTable(TableType.ROULETTE, 1, 20, RoundOutcome.DRAW);
        var tables = new ArrayDeque<>(List.of(firstTable, secondTable));
        var seeds = new ArrayDeque<>(List.of(42L, 99L));
        GameApi api = new GameSession(new Graph(), type -> tables.removeFirst(), seeds::removeFirst);
        playRound(api, Vertex.ROULETTE);
        assertEquals(42L, firstTable.receivedSeed);
        assertEquals(50, api.getState().tokens());
        assertEquals(1, api.getState().winStreak());

        // Trying to start the finished round must leave the next seed for the next paid entry.
        assertEquals(StartStatus.ROUND_ALREADY_FINISHED, api.startRound().status());
        assertEquals(1, seeds.size());

        // Moving to Roulette again uses the second table in the queue and charges a new entry.
        assertTrue(api.moveTo(Vertex.ROULETTE).success());
        assertNull(api.getRoundView());
        assertEquals(35, api.getState().tokens());
        assertTrue(tables.isEmpty());
        assertTrue(api.startRound().success());
        assertEquals(99L, secondTable.receivedSeed);
        assertTrue(seeds.isEmpty());
        assertEquals(35, api.getState().tokens());
        assertEquals(RoundOutcome.DRAW, api.playAction(ScriptedTable.Action.ADVANCE).round().outcome());
        assertEquals(55, api.getState().tokens());
        assertEquals(0, api.getState().winStreak());
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, Integer.MAX_VALUE})
    void shouldRestoreTheEntryWhenTheGrossPayoutIsInvalid(int payout) {
        var table = new ScriptedTable(TableType.ROULETTE, 1, payout, RoundOutcome.WON);
        GameApi api = new GameSession(new Graph(), type -> table);
        GameState before = api.getState();
        assertTrue(api.moveTo(Vertex.ROULETTE).success());
        assertTrue(api.startRound().success());

        // The table finished, but neither a negative amount nor an overflowing prize can be paid.
        assertTableActionError(api.playAction(ScriptedTable.Action.ADVANCE), null);
        assertRestored(api, before, RoundPhase.NONE, null);
        assertEquals(ActionStatus.NO_ACTIVE_ROUND, api.playAction(ScriptedTable.Action.ADVANCE).status());
        assertEquals(50, api.getState().tokens());
        assertEquals(1, table.payoutCalls);
    }

    @Test
    void shouldCompleteALossWithZeroPayout() {
        GameApi api = new GameSession(new Graph(),
                type -> new ScriptedTable(type, 1, 0, RoundOutcome.LOST));

        ActionResult result = playRound(api, Vertex.ROULETTE);

        assertEquals(0, result.paidOut());
        assertEquals(RoundOutcome.LOST, result.round().outcome());
        assertEquals(RoundPhase.FINISHED, api.getRoundPhase());
        assertEquals(Set.of(Vertex.ROULETTE), api.getState().playedTables());
        assertEquals(35, api.getState().tokens());
    }

    private enum StartFailure {
        START, INITIAL_VIEW, ALREADY_FINISHED
    }

    @ParameterizedTest
    @EnumSource(StartFailure.class)
    void shouldRestoreFromAStartFailureAndAllowAManualRetry(StartFailure failure) {
        var brokenTable = new ScriptedTable(TableType.ROULETTE, 1, 0, RoundOutcome.LOST) {
            @Override
            public void start(int stake, long seed) {
                super.start(stake, seed);
                if (failure == StartFailure.START) {
                    throw new IllegalStateException("Start failed");
                }
            }

            @Override
            public boolean isFinished() {
                return failure == StartFailure.ALREADY_FINISHED || super.isFinished();
            }

            @Override
            public RoundView view() {
                if (failure == StartFailure.INITIAL_VIEW) {
                    throw new IllegalStateException("Initial view failed");
                }
                return super.view();
            }
        };
        var replacement = new ScriptedTable(TableType.ROULETTE, 1, 30, RoundOutcome.WON);
        var tables = new ArrayDeque<InspectableTable>(List.of(brokenTable, replacement));
        var seeds = new ArrayDeque<>(List.of(42L, 99L));
        GameApi api = new GameSession(new Graph(), type -> tables.removeFirst(), seeds::removeFirst);
        GameState before = api.getState();
        assertTrue(api.moveTo(Vertex.ROULETTE).success());

        StartResult failedStart = api.startRound();
        assertEquals(StartStatus.TABLE_ERROR, failedStart.status());
        assertNull(failedStart.round());
        assertRestored(api, before, RoundPhase.NONE, null);
        assertEquals(StartStatus.NOT_AT_TABLE, api.startRound().status());
        assertEquals(0, replacement.startCalls);
        assertEquals(42L, brokenTable.receivedSeed);

        // A manual move prepares a new table. Its start uses the next seed, even after the earlier failure.
        assertEquals(30, playRound(api, Vertex.ROULETTE).paidOut());
        assertEquals(65, api.getState().tokens());
        assertEquals(1, brokenTable.startCalls);
        assertEquals(1, replacement.startCalls);
        assertEquals(99L, replacement.receivedSeed);
        assertTrue(seeds.isEmpty());
    }

    @Test
    void shouldRestoreThePreviousRoundWhenTheSeedSourceThrows() {
        var roulette = new ScriptedTable(TableType.ROULETTE, 1, 30, RoundOutcome.WON);
        var poker = new ScriptedTable(TableType.POKER, 1, 0, RoundOutcome.LOST);
        var seedRequests = new AtomicInteger();
        GameApi api = new GameSession(new Graph(), type -> type == TableType.ROULETTE ? roulette : poker, () -> {
            if (seedRequests.incrementAndGet() == 2) {
                throw new IllegalStateException("Seed source failed");
            }
            return 42L;
        });
        RoundView previousView = playRound(api, Vertex.ROULETTE).round();
        GameState before = api.getState();
        assertTrue(api.moveTo(Vertex.POKER).success());
        assertEquals(40, api.getState().tokens());

        // The seed source fails before Poker starts, but the session has already charged the entry.
        StartResult result = api.startRound();
        assertEquals(StartStatus.TABLE_ERROR, result.status());
        assertSame(previousView, result.round());
        assertRestored(api, before, RoundPhase.FINISHED, previousView);
        assertEquals(0, poker.startCalls);
        assertEquals(2, seedRequests.get());
    }

    @Test
    void shouldDeliverTheSameSeedsInSessionsWithEquivalentSources() {
        assertEquals(seedsFromTwoRouletteRounds(42L), seedsFromTwoRouletteRounds(42L));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void shouldRestoreWhenTheTableReportsAnInvalidFinishedTurn(boolean accepted) {
        var table = new ScriptedTable(TableType.ROULETTE, 1, 30, RoundOutcome.WON) {
            @Override
            public TurnResult act(PlayerAction action) {
                super.act(action);
                // Report either a result that disagrees with the table or a rejected action that closed it.
                return new TurnResult(accepted, !accepted, "Inconsistent turn");
            }
        };
        GameApi api = new GameSession(new Graph(), type -> table);
        GameState before = api.getState();
        assertTrue(api.moveTo(Vertex.ROULETTE).success());
        assertTrue(api.startRound().success());

        assertTableActionError(api.playAction(ScriptedTable.Action.ADVANCE), null);
        assertRestored(api, before, RoundPhase.NONE, null);
        assertEquals(0, table.payoutCalls);
    }

    private enum ClosingFailure {
        VIEW_THROWS, PAYOUT_THROWS, WRONG_TABLE, WRONG_FINISHED, PENDING_OUTCOME, ACTIONS_ON_FINISHED_VIEW
    }

    @ParameterizedTest
    @EnumSource(ClosingFailure.class)
    void shouldRestoreWhenTheClosingViewOrPayoutFails(ClosingFailure failure) {
        var table = new ScriptedTable(TableType.ROULETTE, 1, 30, RoundOutcome.WON) {
            @Override
            public RoundView view() {
                RoundView view = super.view();
                if (!view.finished()) {
                    return view;
                }
                if (failure == ClosingFailure.VIEW_THROWS) {
                    throw new IllegalStateException("Closing view failed");
                }
                return new RoundView(
                        failure == ClosingFailure.WRONG_TABLE ? TableType.POKER : view.table(),
                        view.title(), view.message(), failure != ClosingFailure.WRONG_FINISHED,
                        failure == ClosingFailure.PENDING_OUTCOME ? RoundOutcome.PENDING : view.outcome(),
                        view.items(), failure == ClosingFailure.ACTIONS_ON_FINISHED_VIEW
                                ? List.of(new ActionOption(Action.ADVANCE, "Advance")) : view.actions());
            }

            @Override
            public int payout() {
                int payout = super.payout();
                if (failure == ClosingFailure.PAYOUT_THROWS) {
                    throw new IllegalStateException("Payout failed");
                }
                return payout;
            }
        };
        GameApi api = new GameSession(new Graph(), type -> table);
        GameState before = api.getState();
        assertTrue(api.moveTo(Vertex.ROULETTE).success());
        assertTrue(api.startRound().success());

        assertTableActionError(api.playAction(ScriptedTable.Action.ADVANCE), null);
        assertRestored(api, before, RoundPhase.NONE, null);
        assertEquals(failure == ClosingFailure.PAYOUT_THROWS ? 1 : 0, table.payoutCalls);
    }

    @Test
    void shouldRestoreThePreviousFinishedRoundWhenTheNextTableThrowsAfterSeveralTurns() {
        var firstTable = new ScriptedTable(TableType.ROULETTE, 1, 30, RoundOutcome.WON);
        var brokenTable = new ScriptedTable(TableType.POKER, 3, 50, RoundOutcome.WON) {
            @Override
            public TurnResult act(PlayerAction action) {
                TurnResult result = super.act(action);
                if (result.finished()) {
                    throw new IllegalStateException("Poker action failed after changing the table");
                }
                return result;
            }
        };
        GameApi api = new GameSession(new Graph(), type -> type == TableType.ROULETTE ? firstTable : brokenTable);
        RoundView previousView = playRound(api, Vertex.ROULETTE).round();
        GameState before = api.getState();
        assertEquals(65, before.tokens());
        assertEquals(1, before.winStreak());
        assertTrue(api.moveTo(Vertex.POKER).success());
        assertTrue(api.startRound().success());
        assertEquals(40, api.getState().tokens());
        assertTrue(api.playAction(ScriptedTable.Action.ADVANCE).accepted());
        assertTrue(api.playAction(ScriptedTable.Action.ADVANCE).accepted());

        // Restore the previous round, not the last view produced by the faulty table.
        assertTableActionError(api.playAction(ScriptedTable.Action.ADVANCE), previousView);
        assertRestored(api, before, RoundPhase.FINISHED, previousView);
        assertEquals(ActionStatus.NO_ACTIVE_ROUND, api.playAction(ScriptedTable.Action.ADVANCE).status());
        assertEquals(65, api.getState().tokens());
        assertEquals(0, brokenTable.payoutCalls);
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
        assertTrue(api.startRound().success());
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
        RoundView view = api.startRound().round();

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

    private static void assertRestored(GameApi api, GameState state, RoundPhase phase, RoundView view) {
        assertEquals(state, api.getState());
        assertEquals(phase, api.getRoundPhase());
        assertSame(view, api.getRoundView());
    }

    private static void assertTableActionError(ActionResult result, RoundView view) {
        assertEquals(ActionStatus.TABLE_ERROR, result.status());
        assertFalse(result.accepted());
        assertFalse(result.finished());
        assertEquals(0, result.paidOut());
        assertSame(view, result.round());
    }

    private static List<Long> seedsFromTwoRouletteRounds(long initialSeed) {
        var firstTable = new ScriptedTable(TableType.ROULETTE, 1, 15, RoundOutcome.DRAW);
        var secondTable = new ScriptedTable(TableType.ROULETTE, 1, 15, RoundOutcome.DRAW);
        var tables = new ArrayDeque<>(List.of(firstTable, secondTable));
        GameApi api = new GameSession(new Graph(), type -> tables.removeFirst(), new Random(initialSeed)::nextLong);
        playRound(api, Vertex.ROULETTE);
        playRound(api, Vertex.ROULETTE);
        // The test tables record the actual values passed to start, without simulating Roulette.
        return List.of(firstTable.receivedSeed, secondTable.receivedSeed);
    }

    private static ActionResult playRound(GameApi api, Vertex destination) {
        assertTrue(api.moveTo(destination).success());
        assertTrue(api.startRound().success());
        ActionResult result = api.playAction(api.getRoundView().actions().getFirst().action());
        assertTrue(result.accepted());
        assertTrue(result.finished());
        return result;
    }
}
