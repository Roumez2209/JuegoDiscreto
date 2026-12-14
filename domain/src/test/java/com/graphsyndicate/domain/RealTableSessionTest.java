package com.graphsyndicate.domain;

import com.graphsyndicate.domain.games.blackjack.BlackjackAction;
import com.graphsyndicate.domain.games.oracle.OracleAction;
import com.graphsyndicate.domain.games.oracle.OracleChallengeGenerator;
import com.graphsyndicate.domain.games.poker.PokerAction;
import com.graphsyndicate.domain.games.roulette.RouletteAction;
import com.graphsyndicate.domain.map.Graph;
import com.graphsyndicate.domain.map.Vertex;
import com.graphsyndicate.domain.table.CasinoTableFactory;
import com.graphsyndicate.domain.table.PlayerAction;
import com.graphsyndicate.domain.table.RoundOutcome;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;

import static com.graphsyndicate.domain.map.Vertex.*;
import static org.junit.jupiter.api.Assertions.*;

class RealTableSessionTest {
    @ParameterizedTest
    @CsvSource({"true,WON,540", "false,LOST,0"})
    void rouletteSettlesFromZero(boolean winning, RoundOutcome outcome, int prize) {
        var game = session(new Graph(), 42L, 0L, 42L);
        loseRoulette(game);
        enter(game, BLACKJACK, 20);
        settle(game, BlackjackAction.STAND, RoundOutcome.LOST, 0);
        enter(game, ROULETTE, 15);
        assertActiveAtZero(game);
        settle(game, bet(game, winning ? 14 : 0), outcome, prize);
        assertEquals(winning ? GameStatus.IN_PROGRESS : GameStatus.LOST, game.getGameStatus());
        assertEquals(winning, game.canMoveTo(ROULETTE));
    }

    @ParameterizedTest
    @CsvSource({"3,WON,50", "42,DRAW,25", "0,LOST,0"})
    void pokerSettlesFromZero(long seed, RoundOutcome outcome, int prize) {
        var game = session(new Graph(), 42L, 15L, 42L, 42L, seed);
        loseRoulette(game);
        enter(game, BLACKJACK, 20);
        settle(game, BlackjackAction.STAND, RoundOutcome.WON, 40);
        loseRoulette(game);
        loseRoulette(game);
        enter(game, POKER, 25);
        assertActiveAtZero(game);
        settle(game, PokerAction.CONTINUE, outcome, prize);
        assertEquals(prize == 0 ? GameStatus.LOST : GameStatus.IN_PROGRESS, game.getGameStatus());
    }

    @ParameterizedTest
    @CsvSource({"1,WON,40", "29,DRAW,20", "0,LOST,0"})
    void blackjackSettlesFromZeroIncludingAnOpenTurn(long seed, RoundOutcome outcome, int prize) {
        var game = session(new Graph(), 42L, 42L, seed);
        loseRoulette(game);
        loseRoulette(game);
        enter(game, BLACKJACK, 20);
        assertActiveAtZero(game);
        if (seed == 1) {
            var hit = game.playAction(BlackjackAction.HIT);
            assertTrue(hit.accepted());
            assertFalse(hit.finished());
            assertEquals(0, hit.paidOut());
            assertActiveAtZero(game);
        }
        settle(game, BlackjackAction.STAND, outcome, prize);
        assertEquals(prize == 0 ? GameStatus.LOST : GameStatus.IN_PROGRESS, game.getGameStatus());
    }

    @ParameterizedTest
    @CsvSource({"true,WON,WON", "false,LOST,LOST"})
    void realCasinoTourReachesOracleWithExactEntry(boolean winning, RoundOutcome round, GameStatus status) {
        var game = session(oraclePrice(560), 42L, 42L, 42L, 29L, 73L);
        enter(game, ROULETTE, 15);
        settle(game, bet(game, 14), RoundOutcome.WON, 540);
        enter(game, POKER, 25);
        settle(game, PokerAction.CONTINUE, RoundOutcome.DRAW, 25);
        enter(game, ROULETTE, 15);
        settle(game, bet(game, 0), RoundOutcome.LOST, 0);
        enter(game, BLACKJACK, 20);
        settle(game, BlackjackAction.STAND, RoundOutcome.DRAW, 20);
        assertEquals(560, game.getTokens());
        enter(game, ORACLE, 560);
        assertActiveAtZero(game);
        var challenge = new OracleChallengeGenerator().generate(73L);
        assertEquals(challenge.formula().toString(), game.getRoundView().items().getFirst().value());
        assertEquals(ActionStatus.REJECTED_BY_TABLE, game.playAction(new OracleAction(Map.of())).status());
        assertActiveAtZero(game);
        var assignment = challenge.truthTable().stream().filter(row -> row.value() == winning)
                .findFirst().orElseThrow().assignment();
        settle(game, new OracleAction(assignment), round, 0);
        assertEquals(status, game.getGameStatus());
        assertFalse(game.moveTo(ORACLE).success());
        assertFalse(game.startRound().success());
        assertEquals(0, game.getTokens());
    }

    private static GameSession session(Graph graph, Long... seeds) {
        return new GameSession(graph, new CasinoTableFactory(), new ArrayDeque<>(List.of(seeds))::remove);
    }

    /** Adjusts the Oracle entry for the terminal-priority fixture. */
    private static Graph oraclePrice(int oracle) {
        return new Graph() {
            @Override public int getEdgeWeight(Vertex from, Vertex to) {
                if (to == ORACLE && existsEdge(from, to)) return oracle;
                return super.getEdgeWeight(from, to);
            }
        };
    }

    private static void enter(GameSession game, Vertex vertex, int fee) {
        int remaining = game.getTokens() - fee;
        assertTrue(game.moveTo(vertex).success());
        assertEquals(remaining, game.getTokens());
        assertEquals(GameStatus.IN_PROGRESS, game.getGameStatus());
        assertEquals(MoveStatus.ROUND_NOT_STARTED, game.moveTo(vertex).status());
        assertTrue(game.startRound().success());
        assertEquals(StartStatus.ROUND_ALREADY_ACTIVE, game.startRound().status());
        assertEquals(remaining, game.getTokens());
    }

    private static void loseRoulette(GameSession game) {
        enter(game, ROULETTE, 15);
        settle(game, bet(game, 0), RoundOutcome.LOST, 0);
    }

    private static void assertActiveAtZero(GameSession game) {
        assertEquals(0, game.getTokens());
        assertEquals(RoundPhase.ACTIVE, game.getRoundPhase());
        assertEquals(GameStatus.IN_PROGRESS, game.getGameStatus());
    }

    private static PlayerAction bet(GameSession game, int number) {
        return game.getRoundView().actions().stream().map(option -> (RouletteAction) option.action())
                .filter(action -> action.getBet().name().equals("Number " + number)).findFirst().orElseThrow();
    }

    private static void settle(GameSession game, PlayerAction action, RoundOutcome outcome, int prize) {
        int before = game.getTokens();
        var result = game.playAction(action);
        assertTrue(result.finished(), result.message());
        assertEquals(outcome, result.round().outcome());
        assertEquals(prize, result.paidOut());
        assertEquals(before + prize, game.getTokens());
        assertEquals(RoundPhase.FINISHED, game.getRoundPhase());
        assertEquals(ActionStatus.NO_ACTIVE_ROUND, game.playAction(action).status());
        assertEquals(before + prize, game.getTokens());
        assertNull(game.getBonusOrigin());
    }
}
