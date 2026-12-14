package com.graphsyndicate.domain;

import com.graphsyndicate.domain.games.blackjack.BlackjackTable;
import com.graphsyndicate.domain.games.oracle.OracleAction;
import com.graphsyndicate.domain.games.oracle.OraclePuzzle;
import com.graphsyndicate.domain.games.oracle.OracleTable;
import com.graphsyndicate.domain.games.poker.PokerTable;
import com.graphsyndicate.domain.games.roulette.RouletteTable;
import com.graphsyndicate.domain.games.slot.SlotTable;
import com.graphsyndicate.domain.map.Graph;
import com.graphsyndicate.domain.map.Vertex;
import com.graphsyndicate.domain.table.CasinoTableFactory;
import com.graphsyndicate.domain.table.RoundOutcome;
import com.graphsyndicate.domain.table.TableType;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class OracleSessionTest {
    private static final long SEED = 73;
    private static final int ORACLE_ENTRY = 40;

    @Test
    void factoryRegistersRealTablesAndRequiresFreeSlotEntry() {
        var factory = new CasinoTableFactory();
        assertInstanceOf(OracleTable.class, factory.create(TableType.ORACLE));
        assertInstanceOf(RouletteTable.class, factory.create(TableType.ROULETTE));
        assertInstanceOf(PokerTable.class, factory.create(TableType.POKER));
        assertInstanceOf(BlackjackTable.class, factory.create(TableType.BLACKJACK));
        var slot = assertInstanceOf(SlotTable.class, factory.create(TableType.SLOT));
        assertThrows(IllegalArgumentException.class, () -> slot.start(15, SEED));
        slot.start(0, SEED);
        assertEquals(RoundOutcome.PENDING, slot.view().outcome());
        assertEquals(3, slot.view().items().size());
        assertEquals(1, slot.view().actions().size());
    }

    @Test
    void onlyCompletedRoundsUnlockOracleAndVictoryIsTerminal() {
        var session = session(new Graph(), 30);
        assertFalse(session.moveTo(Vertex.ORACLE).success());
        finish(session, Vertex.ROULETTE);
        finish(session, Vertex.POKER);
        assertEquals(MoveStatus.ORACLE_LOCKED, session.moveTo(Vertex.ORACLE).status());
        finish(session, Vertex.ROULETTE);
        assertTrue(session.moveTo(Vertex.BLACKJACK).success());
        assertEquals(MoveStatus.ROUND_NOT_STARTED, session.moveTo(Vertex.ORACLE).status());
        assertFalse(session.getPlayedTables().contains(Vertex.BLACKJACK));
        assertTrue(session.startRound().success());
        assertEquals(MoveStatus.ROUND_IN_PROGRESS, session.moveTo(Vertex.ORACLE).status());
        assertTrue(session.playAction(ScriptedTable.Action.ADVANCE).finished());

        int before = session.getTokens();
        assertFalse(session.getPlayedTables().contains(Vertex.SLOT));
        assertTrue(session.moveTo(Vertex.ORACLE).success());
        assertEquals(before - ORACLE_ENTRY, session.getTokens());
        assertTrue(session.startRound().success());
        var view = session.getRoundView();
        var expected = OraclePuzzle.generate(SEED).challenge();
        assertEquals(OraclePuzzle.generate(SEED).title(), view.items().getFirst().value());
        assertEquals(expected.variables(), view.items().stream().filter(item -> item.id().startsWith("variable-"))
                .map(item -> item.value()).toList());
        assertFalse(session.startRound().success());
        assertSame(view, session.getRoundView());
        assertEquals(ActionStatus.REJECTED_BY_TABLE, session.playAction(new OracleAction(Map.of())).status());
        assertSame(view, session.getRoundView());

        var correct = answer(true);
        var result = session.playAction(correct);
        assertEquals(RoundOutcome.WON, result.round().outcome());
        assertEquals(GameStatus.WON, session.getGameStatus());
        assertEquals(0, result.paidOut());
        assertEquals(ActionStatus.NO_ACTIVE_ROUND, session.playAction(correct).status());
        assertFalse(session.startRound().success());
        assertFalse(session.moveTo(Vertex.ORACLE).success());
        assertFalse(session.moveTo(Vertex.POKER).success());
        assertTrue(session.getAvailableMoves().isEmpty());
        assertEquals(before - ORACLE_ENTRY, session.getTokens());
    }

    @Test
    void thirdWrongTheoryFinishesTheRoundAndReplayChargesTheGraphLoopOnce() {
        var graph = new Graph() {
            @Override public int getEdgeWeight(Vertex origin, Vertex destination) {
                int cost = super.getEdgeWeight(origin, destination);
                return origin == Vertex.ORACLE && destination == Vertex.ORACLE ? cost + 1 : cost;
            }
        };
        var session = eligible(graph, 45);
        assertTrue(session.moveTo(Vertex.ORACLE).success());
        assertTrue(session.startRound().success());
        int afterEntry = session.getTokens();
        assertEquals("3", item(session, "attempts-remaining"));
        var wrong = answer(false);
        var first = session.playAction(wrong);
        assertTrue(first.accepted());
        assertFalse(first.finished());
        assertEquals(RoundPhase.ACTIVE, session.getRoundPhase());
        assertEquals("2", item(session, "attempts-remaining"));
        assertEquals("", item(session, "contradiction"));
        assertEquals(afterEntry, session.getTokens());

        var second = session.playAction(wrong);
        assertTrue(second.accepted());
        assertFalse(second.finished());
        assertEquals("1", item(session, "attempts-remaining"));
        int index = Integer.parseInt(item(session, "contradiction"));
        assertFalse(OraclePuzzle.generate(SEED).clues().get(index).expression().evaluate(wrong.assignment()));
        assertEquals("", item(session, "reasoning"));
        assertEquals(afterEntry, session.getTokens());

        var result = session.playAction(wrong);
        assertTrue(result.finished());
        assertEquals(RoundPhase.FINISHED, session.getRoundPhase());
        assertEquals(RoundOutcome.LOST, result.round().outcome());
        assertEquals("0", item(session, "attempts-remaining"));
        assertEquals("", item(session, "reasoning"));
        assertEquals(GameStatus.IN_PROGRESS, session.getGameStatus());
        assertEquals(0, result.paidOut());
        assertEquals(ActionStatus.NO_ACTIVE_ROUND, session.playAction(answer(true)).status());
        assertEquals(StartStatus.ROUND_ALREADY_FINISHED, session.startRound().status());
        assertEquals(afterEntry, session.getTokens());

        int replayCost = graph.getEdgeWeight(Vertex.ORACLE, Vertex.ORACLE);
        assertTrue(session.moveTo(Vertex.ORACLE).success());
        assertEquals(afterEntry - replayCost, session.getTokens());
        assertEquals(MoveStatus.ROUND_NOT_STARTED, session.moveTo(Vertex.ORACLE).status());
        assertEquals(ActionStatus.NO_ACTIVE_ROUND, session.playAction(answer(true)).status());
        assertTrue(session.startRound().success());
        assertEquals(StartStatus.ROUND_ALREADY_ACTIVE, session.startRound().status());
        assertEquals(afterEntry - replayCost, session.getTokens());
        assertEquals(RoundOutcome.WON, session.playAction(answer(true)).round().outcome());
        assertEquals(GameStatus.WON, session.getGameStatus());
        assertEquals(afterEntry - replayCost, session.getTokens());
    }

    @Test
    void rejectsEntryWithoutTokensEvenWithAllThreeTablesCompleted() {
        var session = eligible(new Graph(), 15);
        assertTrue(session.getPlayedTables().containsAll(java.util.Set.of(Vertex.ROULETTE, Vertex.POKER, Vertex.BLACKJACK)));
        var before = session.getState();
        assertEquals(MoveStatus.INSUFFICIENT_TOKENS, session.moveTo(Vertex.ORACLE).status());
        assertEquals(before, session.getState());
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(ints = {0, 1, 2})
    void winsOnAnyOpportunityWithoutPayingAgain(int mistakes) {
        var session = eligible(new Graph(), 45);
        assertTrue(session.moveTo(Vertex.ORACLE).success());
        assertTrue(session.startRound().success());
        int paidBalance = session.getTokens();
        for (int i = 0; i < mistakes; i++) {
            assertFalse(session.playAction(answer(false)).finished());
        }
        assertEquals(ActionStatus.REJECTED_BY_TABLE, session.playAction(new OracleAction(Map.of("A", true))).status());
        var invalid = new java.util.HashMap<>(answer(true).assignment());
        invalid.replaceAll((key, value) -> null);
        assertEquals(ActionStatus.REJECTED_BY_TABLE, session.playAction(new OracleAction(invalid)).status());
        assertEquals(String.valueOf(3 - mistakes), item(session, "attempts-remaining"));
        assertEquals(RoundOutcome.WON, session.playAction(answer(true)).round().outcome());
        assertEquals(GameStatus.WON, session.getGameStatus());
        assertEquals(paidBalance, session.getTokens());
    }

    private static String item(GameSession session, String id) {
        return session.getRoundView().items().stream().filter(item -> item.id().equals(id))
                .map(com.graphsyndicate.domain.table.ViewItem::value).findFirst().orElse("");
    }

    private OracleAction answer(boolean value) {
        var challenge = OraclePuzzle.generate(SEED).challenge();
        return new OracleAction(challenge.truthTable().stream().filter(row -> row.value() == value)
                .findFirst().orElseThrow().assignment());
    }

    private GameSession eligible(Graph graph, int payout) {
        var session = session(graph, payout);
        finish(session, Vertex.ROULETTE);
        finish(session, Vertex.POKER);
        finish(session, Vertex.ROULETTE);
        finish(session, Vertex.BLACKJACK);
        return session;
    }

    private GameSession session(Graph graph, int payout) {
        var factory = new CasinoTableFactory();
        return new GameSession(graph, type -> type == TableType.ORACLE ? factory.create(type)
                : new ScriptedTable(type, 1, payout, RoundOutcome.LOST), () -> SEED);
    }

    private void finish(GameSession session, Vertex vertex) {
        assertTrue(session.moveTo(vertex).success());
        assertTrue(session.startRound().success());
        assertTrue(session.playAction(ScriptedTable.Action.ADVANCE).finished());
    }
}
