package com.graphsyndicate.domain;

import com.graphsyndicate.core.session.GameApiFactories;
import com.graphsyndicate.core.session.UiStep;
import com.graphsyndicate.domain.games.blackjack.BlackjackAction;
import com.graphsyndicate.domain.games.oracle.OracleAction;
import com.graphsyndicate.domain.games.oracle.OraclePuzzle;
import com.graphsyndicate.domain.games.poker.HoldemAction;
import com.graphsyndicate.domain.games.roulette.RouletteAction;
import com.graphsyndicate.domain.map.Graph;
import com.graphsyndicate.domain.map.Vertex;
import com.graphsyndicate.domain.table.ActionOption;
import com.graphsyndicate.domain.table.RoundOutcome;
import com.graphsyndicate.domain.table.TableType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.*;

class DevelopmentSessionTest {
    @ParameterizedTest
    @EnumSource(TableType.class)
    void preparesAndPlaysEveryActualTable(TableType table) {
        var session = DevelopmentSession.prepare(new Graph(), GameApiFactories.casinoTables(), table, 123);
        assertEquals(Vertex.valueOf(table.name()), session.state().currentVertex());
        assertEquals(RoundPhase.READY, session.roundPhase());
        if (table != TableType.SLOT) {
            assertEquals(1000 - session.acceptedEntryCost(), session.state().tokens());
        }

        var start = session.enterRound();
        assertEquals(UiStep.Kind.SHOW_ROUND, start.kind());
        assertEquals(table, start.round().table());
        var action = switch (table) {
            case ORACLE -> {
                assertEquals(EnumSet.of(Vertex.ROULETTE, Vertex.POKER, Vertex.BLACKJACK), session.state().playedTables());
                var solution = OraclePuzzle.generate(123).challenge().truthTable().stream()
                        .filter(row -> row.value()).findFirst().orElseThrow();
                yield new ActionOption(new OracleAction(solution.assignment()), "Confirmar");
            }
            case POKER -> start.round().actions().stream()
                    .filter(option -> option.action().equals(new HoldemAction(HoldemAction.Kind.FOLD)))
                    .findFirst().orElseThrow();
            case BLACKJACK -> new ActionOption(BlackjackAction.STAND, "Plantarse");
            case ROULETTE -> {
                assertInstanceOf(RouletteAction.class, start.round().actions().getFirst().action());
                yield start.round().actions().getFirst();
            }
            case SLOT -> {
                assertEquals(Vertex.ROULETTE, session.state().bonusOrigin());
                assertTrue(session.state().playedTables().contains(Vertex.ROULETTE));
                yield start.round().actions().getFirst();
            }
        };
        int before = session.state().tokens();
        var result = session.act(action);
        assertEquals(UiStep.Kind.ROUND_FINISHED, result.kind());
        assertNotEquals(RoundOutcome.DEMO, result.round().outcome());
        assertEquals(before + result.paidOut(), session.state().tokens());
        if (table == TableType.SLOT) {
            assertEquals(Vertex.ROULETTE, session.state().currentVertex());
            assertNull(session.state().bonusOrigin());
            assertFalse(session.slotBonusReady());
            assertTrue(session.availableMoves().stream().noneMatch(move -> move.destination() == Vertex.SLOT));
            assertEquals(UiStep.Kind.RETURN_TO_MAP, session.act(action).kind());
            assertEquals(before + result.paidOut(), session.state().tokens());
        }
        if (table == TableType.ORACLE) assertEquals(GameStatus.WON, session.gameStatus());
    }

    @Test
    void slotSeedReplaysTheSameSpinAndAllowsBothOutcomesAcrossSeeds() {
        var replay = spin(123);
        assertEquals(replay.round(), spin(123).round());
        var loss = spin(0);
        assertEquals(RoundOutcome.LOST, loss.round().outcome());
        assertEquals(0, loss.paidOut());
        var pair = spin(3);
        assertEquals(RoundOutcome.WON, pair.round().outcome());
        assertEquals(15, pair.paidOut());
        assertEquals(60, spin(6).paidOut());
    }

    private UiStep spin(long seed) {
        var session = DevelopmentSession.prepare(new Graph(), GameApiFactories.casinoTables(), TableType.SLOT, seed);
        return session.act(session.enterRound().round().actions().getFirst());
    }
}
