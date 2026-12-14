package com.graphsyndicate.domain;

import com.graphsyndicate.core.session.SessionController;
import com.graphsyndicate.core.session.UiStep;
import com.graphsyndicate.domain.games.blackjack.BlackjackAction;
import com.graphsyndicate.domain.games.oracle.OracleAction;
import com.graphsyndicate.domain.games.oracle.OraclePuzzle;
import com.graphsyndicate.domain.games.poker.PokerAction;
import com.graphsyndicate.domain.map.Graph;
import com.graphsyndicate.domain.map.Vertex;
import com.graphsyndicate.domain.table.ActionOption;
import com.graphsyndicate.domain.table.CasinoTableFactory;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FinaleFlowTest {
    @Test
    void losingOneRoundCannotConsumeTheFinale() {
        var game = session();
        var screen = new SessionController(game);
        for (int i = 0; i < 3; i++) {
            enter(game, screen, Vertex.ROULETTE);
            screen.act(bet(screen, 0));
            assertEquals(i == 2 ? GameStatus.LOST : GameStatus.IN_PROGRESS, screen.gameStatus());
            assertEquals(i == 2, screen.consumeFinale());
        }
        assertFalse(screen.consumeFinale());
    }

    @Test
    void oracleVictoryAllowsExactlyOneFinale() {
        var game = session();
        var screen = new SessionController(game);
        enter(game, screen, Vertex.ROULETTE);
        screen.act(bet(screen, 14));
        enter(game, screen, Vertex.POKER);
        screen.act(new ActionOption(PokerAction.CONTINUE, "Continuar"));
        enter(game, screen, Vertex.ROULETTE);
        screen.act(bet(screen, 0));
        enter(game, screen, Vertex.BLACKJACK);
        screen.act(new ActionOption(BlackjackAction.STAND, "Plantarse"));
        assertFalse(screen.consumeFinale());
        enter(game, screen, Vertex.ORACLE);
        var rows = OraclePuzzle.generate(42).challenge().truthTable();
        var wrong = rows.stream().filter(row -> !row.value()).findFirst().orElseThrow().assignment();
        var right = rows.stream().filter(row -> row.value()).findFirst().orElseThrow().assignment();
        int paidBalance = screen.state().tokens();
        var retry = screen.act(new ActionOption(new OracleAction(wrong), "Presentar teoría"));
        assertEquals(UiStep.Kind.SHOW_ROUND, retry.kind());
        assertFalse(retry.round().finished());
        assertEquals(paidBalance, screen.state().tokens());
        assertFalse(screen.consumeFinale());
        var victory = screen.act(new ActionOption(new OracleAction(right), "Presentar teoría"));
        assertEquals(UiStep.Kind.ROUND_FINISHED, victory.kind());
        assertEquals(paidBalance, screen.state().tokens());
        assertEquals(GameStatus.WON, screen.gameStatus());
        assertTrue(screen.consumeFinale());
        assertFalse(screen.consumeFinale());
    }

    private GameSession session() {
        return new GameSession(new Graph(), new CasinoTableFactory(), () -> 42);
    }

    private void enter(GameSession game, SessionController screen, Vertex vertex) {
        assertTrue(game.moveTo(vertex).success());
        assertEquals(RoundPhase.READY, game.getRoundPhase());
        assertNotNull(screen.enterRound().round());
        assertEquals(RoundPhase.ACTIVE, game.getRoundPhase());
    }

    private ActionOption bet(SessionController screen, int number) {
        return screen.roundView().actions().stream().filter(option -> option.label().equals("Number " + number))
                .findFirst().orElseThrow();
    }
}
