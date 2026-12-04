
package com.graphsyndicate.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GameSessionTest {
    //manages the game: validates moves, collects tokens, records results, and modifies the state.

    private final Graph graph = new Graph();
    private final GameSession session = new GameSession(graph);

    @Test
    void shouldStartAtStartVertex() {
        assertEquals(Vertex.START, session.getCurrentVertex());
    }

    @Test
    void shouldStartWith50Tokens() {
        assertEquals(50, session.getTokens());
    }

    @Test
    void shouldStartWithEmptyPlayedTables() {
        assertTrue(session.getPlayedTables().isEmpty());
    }

    @Test
    void shouldStartWithZeroWinStreak() {
        assertEquals(0, session.getWinStreak());
    }

    @Test
    void shouldStartWithoutBonusOrigin() {
        assertNull(session.getBonusOrigin());
    }

    @Test
    void shouldAllowValidMovement() {
        assertTrue(session.canMoveTo(Vertex.ROULETTE));
    }

    @Test
    void shouldRejectNonexistentEdge() {
        assertFalse(session.canMoveTo(Vertex.POKER));
    }

    @Test
    void shouldMoveAndDeductTokens() {
        session.moveTo(Vertex.ROULETTE);

        assertEquals(Vertex.ROULETTE, session.getCurrentVertex());
        assertEquals(35, session.getTokens());
    }


    @Test
    void shouldRejectMovementWithoutEnoughTokens() {
        session.moveTo(Vertex.ROULETTE); // 50 - 15 = 35
        session.moveTo(Vertex.POKER);    // 35 - 25 = 10

        assertFalse(session.canMoveTo(Vertex.ORACLE));

        session.moveTo(Vertex.ORACLE);

        assertEquals(Vertex.POKER, session.getCurrentVertex());
        assertEquals(10, session.getTokens());
    }


    @Test
    void shouldRejectVoluntaryMovementToSlot() {
        session.moveTo(Vertex.ROULETTE);

        assertFalse(session.canMoveTo(Vertex.SLOT));

        session.moveTo(Vertex.SLOT);

        assertEquals(Vertex.ROULETTE, session.getCurrentVertex());
        assertEquals(35, session.getTokens());
    }

    @Test
    void shouldProtectPlayedTablesFromExternalChanges() {
        session.getPlayedTables().add(Vertex.POKER);

        assertTrue(session.getPlayedTables().isEmpty());
    }
}
