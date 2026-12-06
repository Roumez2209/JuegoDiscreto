
package com.graphsyndicate.domain;

import com.graphsyndicate.domain.table.RoundOutcome;

import com.graphsyndicate.domain.map.Graph;
import com.graphsyndicate.domain.map.Vertex;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GameSessionTest {
    //manages the game: validates moves, collects tokens, records results, and modifies the state.

    private final Graph graph = new Graph();
    private final GameSession session = new GameSession(graph,
            type -> new ScriptedTable(type, 1, 0, RoundOutcome.LOST));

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
        completeRoundWithoutPayout();
        session.moveTo(Vertex.POKER);    // 35 - 25 = 10
        completeRoundWithoutPayout();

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


    @Test
    void shouldReturnSuccessWhenMovementIsValid() {

        MoveResult result = session.moveTo(Vertex.ROULETTE);

        assertEquals(MoveStatus.SUCCESS, result.status());
        assertEquals(Vertex.ROULETTE, session.getCurrentVertex());
        assertEquals(35, session.getTokens());
    }

    @Test
    void shouldReturnNoEdgeWithoutChangingState() {

        MoveResult result = session.moveTo(Vertex.POKER);

        assertEquals(MoveStatus.NO_EDGE, result.status());

        assertEquals(Vertex.START, session.getCurrentVertex());
        assertEquals(50, session.getTokens());
    }
    @Test
    void shouldReturnInsufficientTokens(){

        session.moveTo(Vertex.ROULETTE); // 50 - 15 = 35
        completeRoundWithoutPayout();
        session.moveTo(Vertex.POKER); // 35 - 25 = 10
        completeRoundWithoutPayout();

        MoveResult result = session.moveTo(Vertex.ORACLE);
        assertEquals(MoveStatus.INSUFFICIENT_TOKENS, result.status());
        assertEquals(Vertex.POKER, session.getCurrentVertex());
        assertEquals(10, session.getTokens());
    }

    @Test
    void  shouldRejectVoluntaryMovementToSlotTwo(){
        MoveResult firstMove = session.moveTo(Vertex.ROULETTE);

        assertEquals(MoveStatus.SUCCESS, firstMove.status());

        // ROULETTE -> SLOT sí es una arista de costo cero,
        // pero no se permite usarla voluntariamente.
        MoveResult result = session.moveTo(Vertex.SLOT);

        assertEquals(MoveStatus.BONUS_NOT_ALLOWED, result.status());
        assertEquals(Vertex.ROULETTE, session.getCurrentVertex());
        assertEquals(35, session.getTokens());
    }

    private void completeRoundWithoutPayout() {
        assertEquals(StartStatus.STARTED, session.startRound().status());
        ActionResult result = session.playAction(ScriptedTable.Action.ADVANCE);
        assertTrue(result.accepted());
        assertTrue(result.finished());
        assertEquals(0, result.paidOut());
    }

}
