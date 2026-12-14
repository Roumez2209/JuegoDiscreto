package com.graphsyndicate.domain;

import com.graphsyndicate.domain.map.Graph;
import com.graphsyndicate.domain.map.Vertex;
import com.graphsyndicate.domain.table.RoundOutcome;
import com.graphsyndicate.domain.table.TableType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static com.graphsyndicate.domain.ScriptedTable.Action.ADVANCE;
import static org.junit.jupiter.api.Assertions.*;

class SessionEndgameTest {
    @Test
    void productionBonusChecksTwentyPercentAndLeavesARoundBetweenBonuses() {
        for (int draw : List.of(19, 20)) {
            var calls = new AtomicInteger();
            var random = new java.util.Random(42) {
                @Override public int nextInt(int bound) {
                    assertEquals(100, bound);
                    calls.incrementAndGet();
                    return draw;
                }
            };
            var game = GameSession.withSlotBonus(new Graph(),
                    type -> new ScriptedTable(type, 1, 0, RoundOutcome.LOST), random);
            assertTrue(game.moveTo(Vertex.ROULETTE).success());
            assertTrue(game.startRound().success());
            assertEquals(0, calls.get());
            assertTrue(game.playAction(ADVANCE).finished());
            assertEquals(1, calls.get());
            assertEquals(35, game.getTokens());
            assertEquals(draw == 19 ? Vertex.SLOT : Vertex.ROULETTE, game.getCurrentVertex());
            if (draw == 19) {
                assertEquals(Vertex.ROULETTE, game.getBonusOrigin());
                assertTrue(game.startRound().success());
                assertTrue(game.playAction(ADVANCE).finished());
                assertEquals(Vertex.ROULETTE, game.getCurrentVertex());
                assertEquals(35, game.getTokens());
                assertEquals(1, calls.get());
                finish(game, Vertex.ROULETTE);
                assertEquals(Vertex.ROULETTE, game.getCurrentVertex());
                assertEquals(1, calls.get(), "The first round after a bonus is excluded");
                finish(game, Vertex.ROULETTE);
                assertEquals(Vertex.SLOT, game.getCurrentVertex());
                assertEquals(2, calls.get());
            }
        }
    }

    @Test
    void slotReturnsToEveryMainTableAndCreditsOnlyTheGrossPayout() {
        for (Vertex origin : List.of(Vertex.ROULETTE, Vertex.POKER, Vertex.BLACKJACK)) {
            var slot = new ScriptedTable(TableType.SLOT, 2, 32, RoundOutcome.WON);
            var decisions = new AtomicInteger();
            var game = new GameSession(new Graph(), type -> type == TableType.SLOT ? slot
                    : new ScriptedTable(type, 1, 0, RoundOutcome.DRAW), () -> 1, vertex -> {
                decisions.incrementAndGet();
                return vertex == origin;
            });
            if (origin != Vertex.ROULETTE) finish(game, Vertex.ROULETTE);
            finish(game, origin);
            int paidBalance = game.getTokens();
            int completedDecisions = decisions.get();

            assertEquals(Vertex.SLOT, game.getCurrentVertex());
            assertEquals(origin, game.getState().bonusOrigin());
            assertEquals(RoundPhase.READY, game.getRoundPhase());
            assertEquals(GameStatus.IN_PROGRESS, game.getGameStatus());
            assertFalse(game.canMoveTo(Vertex.SLOT));
            assertFalse(game.moveTo(Vertex.SLOT).success());
            assertTrue(game.getAvailableMoves().stream().noneMatch(MoveOption::enabled));
            assertEquals(MoveStatus.ROUND_NOT_STARTED, game.moveTo(Vertex.ROULETTE).status());
            assertTrue(game.startRound().success());
            assertEquals(0, slot.receivedStake);
            assertEquals(paidBalance, game.getTokens());
            assertEquals(MoveStatus.ROUND_IN_PROGRESS, game.moveTo(Vertex.POKER).status());
            assertFalse(game.playAction(ADVANCE).finished());
            assertEquals(0, slot.payoutCalls);
            assertEquals(paidBalance, game.getTokens());

            assertEquals(32, game.playAction(ADVANCE).paidOut());
            assertEquals(origin, game.getCurrentVertex());
            assertEquals(TableType.SLOT, game.getRoundView().table());
            assertNull(game.getBonusOrigin());
            assertEquals(RoundPhase.FINISHED, game.getRoundPhase());
            assertEquals(GameStatus.IN_PROGRESS, game.getGameStatus());
            assertEquals(paidBalance + 32, game.getTokens());
            assertTrue(game.getState().playedTables().contains(origin));
            assertFalse(game.canMoveTo(Vertex.ORACLE));
            assertEquals(completedDecisions, decisions.get());
            assertFalse(game.startRound().success());
            assertFalse(game.playAction(ADVANCE).accepted());
            assertEquals(1, slot.payoutCalls);
            assertEquals(paidBalance + 32, game.getTokens());
        }
    }

    @Test
    void exactBalanceCanFinishAndAFreeSlotEdgeDoesNotPreventLoss() {
        var game = exactEntryGame(0, false, 0);
        assertTrue(game.moveTo(Vertex.ROULETTE).success());
        assertEquals(0, game.getTokens());
        assertEquals(GameStatus.IN_PROGRESS, game.getGameStatus());
        assertTrue(game.startRound().success());
        assertEquals(GameStatus.IN_PROGRESS, game.getGameStatus());
        assertFalse(game.playAction(null).accepted());
        assertTrue(game.getPlayedTables().isEmpty());
        assertTrue(game.playAction(ADVANCE).finished());
        assertEquals(GameStatus.LOST, game.getGameStatus());
        assertTrue(game.getAvailableMoves().contains(
                new MoveOption(Vertex.ROULETTE, 15, false, MoveStatus.INSUFFICIENT_TOKENS)));
        assertFalse(game.moveTo(Vertex.ROULETTE).success());
        assertFalse(game.startRound().success());
        assertFalse(game.playAction(ADVANCE).accepted());
        assertEquals(0, game.getTokens());
        assertEquals(GameStatus.LOST, game.getGameStatus());
    }

    @Test
    void payoutAndPayableReplayKeepTheGameAlive() {
        var game = exactEntryGame(15, false, 0);
        finish(game, Vertex.ROULETTE);
        assertEquals(15, game.getTokens());
        assertEquals(GameStatus.IN_PROGRESS, game.getGameStatus());
        assertTrue(game.canMoveTo(Vertex.ROULETTE));
        assertTrue(game.moveTo(Vertex.ROULETTE).success());
        assertEquals(0, game.getTokens());
        assertTrue(game.startRound().success());
        assertTrue(game.playAction(ADVANCE).finished());
        assertEquals(15, game.getTokens());
    }

    @Test
    void pendingBonusDefersLossUntilItReturns() {
        var game = exactEntryGame(0, true, 0);
        finish(game, Vertex.ROULETTE);
        assertEquals(GameStatus.IN_PROGRESS, game.getGameStatus());
        assertEquals(0, game.getTokens());
        assertTrue(game.startRound().success());
        assertEquals(GameStatus.IN_PROGRESS, game.getGameStatus());
        assertTrue(game.playAction(ADVANCE).finished());
        assertEquals(Vertex.ROULETTE, game.getCurrentVertex());
        assertNull(game.getBonusOrigin());
        assertEquals(GameStatus.LOST, game.getGameStatus());
    }

    @Test
    void slotPayoutCanRestoreEnoughBalanceToRepeatAtTheOrigin() {
        var game = exactEntryGame(0, true, 15);
        finish(game, Vertex.ROULETTE);
        assertTrue(game.startRound().success());
        assertTrue(game.playAction(ADVANCE).finished());
        assertEquals(Vertex.ROULETTE, game.getCurrentVertex());
        assertEquals(15, game.getTokens());
        assertEquals(GameStatus.IN_PROGRESS, game.getGameStatus());
        assertTrue(game.canMoveTo(Vertex.ROULETTE));
    }

    @Test
    void affordableButLockedOracleDoesNotPreventLoss() {
        var graph = new Graph() {
            @Override public boolean existsEdge(Vertex origin, Vertex destination) {
                if (origin == Vertex.ROULETTE) return destination == Vertex.ORACLE || destination == Vertex.SLOT;
                return super.existsEdge(origin, destination);
            }

            @Override public int getEdgeWeight(Vertex origin, Vertex destination) {
                return destination == Vertex.ORACLE ? 1 : super.getEdgeWeight(origin, destination);
            }
        };
        var game = new GameSession(graph, type -> new ScriptedTable(type, 1, 0, RoundOutcome.LOST));
        finish(game, Vertex.ROULETTE);
        assertEquals(GameStatus.LOST, game.getGameStatus());
        assertEquals(List.of(new MoveOption(Vertex.ORACLE, 1, false, MoveStatus.ORACLE_LOCKED)),
                game.getAvailableMoves());
        assertFalse(game.canMoveTo(Vertex.ORACLE));
    }

    @Test
    void slotErrorsRestoreOriginWithoutRefundingTheMainEntry() {
        for (boolean failAtStart : List.of(true, false)) {
            var game = new GameSession(new Graph(), type -> type == TableType.SLOT
                    ? new ScriptedTable(type, 1, Integer.MAX_VALUE, RoundOutcome.WON) {
                        @Override public void start(int stake, long seed) {
                            if (failAtStart) throw new IllegalStateException("broken bonus start");
                            super.start(stake, seed);
                        }
                    }
                    : new ScriptedTable(type, 1, 5, RoundOutcome.WON), () -> 1, vertex -> true);
            finish(game, Vertex.ROULETTE);
            if (failAtStart) {
                assertEquals(StartStatus.TABLE_ERROR, game.startRound().status());
            } else {
                assertTrue(game.startRound().success());
                assertEquals(ActionStatus.TABLE_ERROR, game.playAction(ADVANCE).status());
            }
            assertEquals(40, game.getTokens());
            assertEquals(Vertex.ROULETTE, game.getCurrentVertex());
            assertEquals(TableType.ROULETTE, game.getRoundView().table());
            assertEquals(1, game.getWinStreak());
            assertNull(game.getBonusOrigin());
            assertFalse(game.getPlayedTables().contains(Vertex.SLOT));
            assertTrue(game.canMoveTo(Vertex.ROULETTE));
        }
    }

    @Test
    void oracleVictoryHasPriorityAndDefeatWithNoRoutesIsTerminal() {
        for (RoundOutcome outcome : List.of(RoundOutcome.LOST, RoundOutcome.WON)) {
            var graph = new Graph() {
                @Override public int getEdgeWeight(Vertex origin, Vertex destination) {
                    if (destination == Vertex.ORACLE) return 50;
                    return origin == Vertex.ORACLE ? super.getEdgeWeight(origin, destination) : 0;
                }
            };
            var game = new GameSession(graph, type -> new ScriptedTable(type, 1, 0,
                    type == TableType.ORACLE ? outcome : RoundOutcome.WON));
            for (Vertex vertex : List.of(Vertex.ROULETTE, Vertex.POKER, Vertex.ROULETTE, Vertex.BLACKJACK)) {
                finish(game, vertex);
                assertEquals(GameStatus.IN_PROGRESS, game.getGameStatus());
            }
            assertTrue(game.moveTo(Vertex.ORACLE).success());
            assertEquals(0, game.getTokens());
            assertTrue(game.startRound().success());
            assertTrue(game.playAction(ADVANCE).finished());
            assertEquals(outcome == RoundOutcome.WON ? GameStatus.WON : GameStatus.LOST, game.getGameStatus());
            assertFalse(game.moveTo(Vertex.ORACLE).success());
            assertFalse(game.startRound().success());
        }
    }

    private GameSession exactEntryGame(int payout, boolean bonus, int bonusPayout) {
        var graph = new Graph() {
            @Override public int getEdgeWeight(Vertex from, Vertex to) {
                return from == Vertex.START && to == Vertex.ROULETTE ? 50 : super.getEdgeWeight(from, to);
            }
        };
        return new GameSession(graph, type -> new ScriptedTable(type, 1,
                type == TableType.SLOT ? bonusPayout : payout, RoundOutcome.LOST), () -> 1, vertex -> bonus);
    }

    private void finish(GameSession game, Vertex target) {
        assertTrue(game.moveTo(target).success());
        assertTrue(game.startRound().success());
        assertTrue(game.playAction(ADVANCE).finished());
    }
}
