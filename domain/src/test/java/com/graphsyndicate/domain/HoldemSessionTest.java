package com.graphsyndicate.domain;

import com.graphsyndicate.domain.games.poker.HoldemAction;
import com.graphsyndicate.domain.games.poker.HoldemTable;
import com.graphsyndicate.domain.map.Graph;
import com.graphsyndicate.domain.map.Vertex;
import com.graphsyndicate.domain.table.CasinoTableFactory;
import com.graphsyndicate.domain.table.TableType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HoldemSessionTest {
    @Test
    void alternatesButtonAndSettlesGlobalBalanceOncePerHand() {
        var factory = new CasinoTableFactory();
        var game = new GameSession(new Graph(), type -> type == TableType.POKER
                ? new HoldemTable() : factory.create(type), () -> 42);
        assertTrue(game.moveTo(Vertex.ROULETTE).success());
        assertTrue(game.startRound().success());
        var number = game.getRoundView().actions().stream().filter(action -> action.label().equals("Number 14"))
                .findFirst().orElseThrow();
        assertEquals(540, game.playAction(number.action()).paidOut());
        for (String button : new String[]{"Tú", "Rival"}) {
            int before = game.getTokens();
            assertTrue(game.moveTo(Vertex.POKER).success());
            assertFalse(game.moveTo(Vertex.POKER).success());
            assertTrue(game.startRound().success());
            assertEquals(before - 25, game.getTokens());
            assertTrue(game.getRoundView().items().stream().anyMatch(item -> item.id().equals("holdem.button")
                    && item.value().startsWith(button)));
            while (game.getRoundPhase() == RoundPhase.ACTIVE) {
                var action = game.getRoundView().actions().stream().filter(option ->
                        ((HoldemAction) option.action()).kind() == HoldemAction.Kind.ALL_IN)
                        .findFirst().orElse(game.getRoundView().actions().getFirst()).action();
                var result = game.playAction(action);
                assertTrue(result.accepted());
                assertEquals(before - 25 + result.paidOut(), game.getTokens());
                if (result.finished()) {
                    assertEquals(ActionStatus.NO_ACTIVE_ROUND, game.playAction(action).status());
                    assertEquals(before - 25 + result.paidOut(), game.getTokens());
                }
            }
        }
    }
}
