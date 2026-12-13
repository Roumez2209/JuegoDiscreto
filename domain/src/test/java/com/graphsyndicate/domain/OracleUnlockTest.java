package com.graphsyndicate.domain;

import com.graphsyndicate.domain.map.Graph;
import com.graphsyndicate.domain.map.Vertex;
import com.graphsyndicate.domain.table.RoundOutcome;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class OracleUnlockTest {
    @Test
    void allEightCompletionSetsAgreeAcrossMovementQueries() {
        var main = List.of(Vertex.ROULETTE, Vertex.POKER, Vertex.BLACKJACK);
        var graph = new Graph() {
            @Override public boolean existsEdge(Vertex from, Vertex to) {
                return main.contains(to) || to == Vertex.ORACLE;
            }

            @Override public int getEdgeWeight(Vertex from, Vertex to) {
                return to == Vertex.ORACLE ? 40 : 1;
            }
        };
        for (int mask = 0; mask < 8; mask++) {
            var session = new GameSession(graph, type -> new ScriptedTable(type, 1, 0, RoundOutcome.LOST));
            for (int i = 0; i < main.size(); i++) {
                if ((mask & (1 << i)) != 0) {
                    assertTrue(session.moveTo(main.get(i)).success());
                    assertTrue(session.startRound().success());
                    assertTrue(session.playAction(ScriptedTable.Action.ADVANCE).finished());
                }
            }
            boolean unlocked = mask == 7;
            var option = session.getAvailableMoves().stream().filter(move -> move.destination() == Vertex.ORACLE)
                    .findFirst().orElseThrow();
            var expected = unlocked ? MoveStatus.SUCCESS : MoveStatus.ORACLE_LOCKED;
            assertEquals(new MoveOption(Vertex.ORACLE, 40, unlocked, expected), option, "mask " + mask);
            assertEquals(unlocked, session.canMoveTo(Vertex.ORACLE), "mask " + mask);
            assertEquals(expected, session.moveTo(Vertex.ORACLE).status(), "mask " + mask);
        }
    }
}
