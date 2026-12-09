package com.graphsyndicate.core.screens;

import com.graphsyndicate.core.character.CharacterCatalog;
import com.graphsyndicate.core.session.GameApiFactories;
import com.graphsyndicate.core.session.SessionController;
import com.graphsyndicate.core.session.UiStep;
import com.graphsyndicate.domain.MoveStatus;
import com.graphsyndicate.domain.RoundPhase;
import com.graphsyndicate.domain.games.roulette.RouletteTable;
import com.graphsyndicate.domain.map.Graph;
import com.graphsyndicate.domain.map.Vertex;
import com.graphsyndicate.domain.table.RoundOutcome;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class RouletteReplayTest {
    private final Graph graph = new Graph();
    private final AtomicInteger rounds = new AtomicInteger();

    @Test
    void repeatUsesThePaidLoopOnceAndStartsAnIndependentRound() {
        var session = session();
        var character = session.character();
        enter(session);
        assertNull(MapTravel.repeatOption(session));
        var settled = finish(session, "Red"); // Seed 42 gives 14.
        assertEquals(RoundOutcome.WON, settled.round().outcome());
        assertEquals(30, settled.paidOut());
        assertEquals(65, session.state().tokens());
        assertEquals(settled.round(), session.enterRound().round());
        assertEquals(65, session.state().tokens());
        assertEquals(1, rounds.get());

        var replay = new MapTravel();
        var option = MapTravel.repeatOption(session);
        assertEquals(Vertex.ROULETTE, option.destination());
        assertEquals(graph.getEdgeWeight(Vertex.ROULETTE, Vertex.ROULETTE), option.cost());
        assertTrue(option.enabled());
        assertEquals(MoveStatus.SUCCESS, replay.request(session, option));
        assertNull(replay.request(session, option));
        var receipt = replay.finish();
        assertEquals(65, receipt.before().tokens());
        assertEquals(50, receipt.confirmed().tokens());
        assertEquals(option.cost(), receipt.charged());
        assertEquals(RoundPhase.READY, session.roundPhase());
        assertNull(MapTravel.repeatOption(session));
        assertNull(replay.request(session, option));
        assertNull(replay.finish());
        assertEquals(2, rounds.get());

        var next = session.enterRound();
        assertEquals(UiStep.Kind.SHOW_ROUND, next.kind());
        assertEquals(RoundOutcome.PENDING, next.round().outcome());
        assertEquals(49, next.round().actions().size());
        assertEquals(RoundPhase.ACTIVE, session.roundPhase());
        assertEquals(50, session.state().tokens());
        assertEquals(Vertex.ROULETTE, session.state().currentVertex());
        assertSame(character, session.character());
        assertEquals(1, session.state().winStreak());
    }

    @Test
    void insufficientTokensPublishADisabledLoopWithoutChangingTheRound() {
        var session = session();
        enter(session);
        for (int i = 0; i < 2; i++) {
            assertEquals(RoundOutcome.LOST, finish(session, "Black").round().outcome());
            assertEquals(MoveStatus.SUCCESS, new MapTravel().request(session, MapTravel.repeatOption(session)));
            session.enterRound();
        }
        var previous = finish(session, "Black");
        var before = session.state();
        assertEquals(5, before.tokens());
        var option = MapTravel.repeatOption(session);
        assertFalse(option.enabled());
        assertEquals(MoveStatus.INSUFFICIENT_TOKENS, option.reason());
        assertEquals(graph.getEdgeWeight(Vertex.ROULETTE, Vertex.ROULETTE), option.cost());
        var attempted = new MapTravel();
        assertEquals(option.reason(), attempted.request(session, option));
        assertFalse(attempted.locked());
        assertEquals(previous.round(), session.enterRound().round());
        assertEquals(before, session.state());
        assertEquals(3, rounds.get());
    }

    private SessionController session() {
        return new SessionController(GameApiFactories.withTables(graph, type -> {
            rounds.incrementAndGet();
            return new RouletteTable() {
                @Override public void start(int stake, long seed) { super.start(stake, 42); }
            };
        }).get(), CharacterCatalog.ALL.getFirst());
    }

    private static void enter(SessionController session) {
        assertEquals(UiStep.Kind.OPEN_TABLE, session.move(session.availableMoves().getFirst()).kind());
        assertEquals(UiStep.Kind.SHOW_ROUND, session.enterRound().kind());
    }

    private static UiStep finish(SessionController session, String bet) {
        return session.act(session.roundView().actions().stream().filter(option -> option.label().equals(bet))
                .findFirst().orElseThrow());
    }
}
