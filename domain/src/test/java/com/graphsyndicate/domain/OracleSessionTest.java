package com.graphsyndicate.domain;

import com.graphsyndicate.domain.demo.DemoTableFactory;
import com.graphsyndicate.domain.games.blackjack.BlackjackTable;
import com.graphsyndicate.domain.games.oracle.OracleAction;
import com.graphsyndicate.domain.games.oracle.OracleChallengeGenerator;
import com.graphsyndicate.domain.games.oracle.OracleTable;
import com.graphsyndicate.domain.games.poker.PokerTable;
import com.graphsyndicate.domain.games.roulette.RouletteTable;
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
    void factoryRegistersRealTablesAndPreservesSlot() {
        var factory = new CasinoTableFactory();
        assertInstanceOf(OracleTable.class, factory.create(TableType.ORACLE));
        assertInstanceOf(RouletteTable.class, factory.create(TableType.ROULETTE));
        assertInstanceOf(PokerTable.class, factory.create(TableType.POKER));
        assertInstanceOf(BlackjackTable.class, factory.create(TableType.BLACKJACK));
        var slot = factory.create(TableType.SLOT);
        var demo = new DemoTableFactory().create(TableType.SLOT);
        slot.start(15, SEED);
        demo.start(15, SEED);
        assertEquals(demo.view(), slot.view());
    }

    @Test
    void onlyCompletedRoundsUnlockOracleAndVictoryIsTerminal() {
        var session = session(30);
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
        var expected = new OracleChallengeGenerator().generate(SEED);
        assertEquals(expected.formula().toString(), view.items().getFirst().value());
        assertEquals(expected.variables(), view.items().subList(1, view.items().size()).stream()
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
    void completeWrongAnswerFinishesOnlyTheRound() {
        var session = eligible(30);
        assertTrue(session.moveTo(Vertex.ORACLE).success());
        assertTrue(session.startRound().success());
        var items = session.getRoundView().items();
        var result = session.playAction(answer(false));
        assertEquals(RoundOutcome.LOST, result.round().outcome());
        assertEquals(items, result.round().items());
        assertEquals(GameStatus.IN_PROGRESS, session.getGameStatus());
        assertEquals(0, result.paidOut());
        assertEquals(ActionStatus.NO_ACTIVE_ROUND, session.playAction(answer(true)).status());
    }

    @Test
    void rejectsEntryWithoutTokensEvenWithAllThreeTablesCompleted() {
        var session = eligible(15);
        assertTrue(session.getPlayedTables().containsAll(java.util.Set.of(Vertex.ROULETTE, Vertex.POKER, Vertex.BLACKJACK)));
        var before = session.getState();
        assertEquals(MoveStatus.INSUFFICIENT_TOKENS, session.moveTo(Vertex.ORACLE).status());
        assertEquals(before, session.getState());
    }

    private OracleAction answer(boolean value) {
        var challenge = new OracleChallengeGenerator().generate(SEED);
        return new OracleAction(challenge.truthTable().stream().filter(row -> row.value() == value)
                .findFirst().orElseThrow().assignment());
    }

    private GameSession eligible(int payout) {
        var session = session(payout);
        finish(session, Vertex.ROULETTE);
        finish(session, Vertex.POKER);
        finish(session, Vertex.ROULETTE);
        finish(session, Vertex.BLACKJACK);
        return session;
    }

    private GameSession session(int payout) {
        var factory = new CasinoTableFactory();
        return new GameSession(new Graph(), type -> type == TableType.ORACLE ? factory.create(type)
                : new ScriptedTable(type, 1, payout, RoundOutcome.LOST), () -> SEED);
    }

    private void finish(GameSession session, Vertex vertex) {
        assertTrue(session.moveTo(vertex).success());
        assertTrue(session.startRound().success());
        assertTrue(session.playAction(ScriptedTable.Action.ADVANCE).finished());
    }
}
