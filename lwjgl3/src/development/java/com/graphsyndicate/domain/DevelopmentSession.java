package com.graphsyndicate.domain;

import com.graphsyndicate.core.character.CharacterDefinition;
import com.graphsyndicate.core.session.SessionController;
import com.graphsyndicate.core.session.UiStep;
import com.graphsyndicate.domain.map.Graph;
import com.graphsyndicate.domain.map.Vertex;
import com.graphsyndicate.domain.table.TableFactory;
import com.graphsyndicate.domain.table.TableType;

import java.util.Random;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.LongStream;

/** Prepares a fresh session using the normal graph, table entry and settlement. */
public final class DevelopmentSession {
    private DevelopmentSession() {
    }

    public static SessionController prepare(Graph graph, TableFactory casino, TableType target, long seed) {
        return prepare(graph, casino, target, seed, null);
    }

    public static SessionController prepare(Graph graph, TableFactory casino, TableType target, long seed,
                                            CharacterDefinition character) {
        Vertex origin = switch (target) {
            case ROULETTE, SLOT -> Vertex.START;
            case POKER, BLACKJACK -> Vertex.ROULETTE;
            case ORACLE -> Vertex.BLACKJACK;
        };
        Set<Vertex> completed = target == TableType.ORACLE
                ? Set.of(Vertex.ROULETTE, Vertex.POKER, Vertex.BLACKJACK) : Set.of();
        boolean bonus = target == TableType.SLOT;
        AtomicBoolean triggerBonus = new AtomicBoolean(bonus);
        // Keep the selected seed for the selected table. The setup spin is independent of it.
        Random followingSeeds = new Random(seed);
        var initialSeeds = (bonus ? LongStream.of(0L, seed) : LongStream.of(seed)).iterator();
        var session = new GameSession(graph,
                type -> type == TableType.SLOT ? new SlotTable() : casino.create(type),
                () -> initialSeeds.hasNext() ? initialSeeds.nextLong() : followingSeeds.nextLong(),
                vertex -> triggerBonus.getAndSet(false),
                new Player(1000), origin, completed);
        if (bonus) {
            var entry = session.moveTo(Vertex.ROULETTE);
            if (!entry.success()) throw new IllegalStateException(entry.message());
            var round = session.startRound();
            if (!round.success()) throw new IllegalStateException(round.message());
            var result = session.playAction(round.round().actions().getFirst().action());
            if (!result.finished() || session.getCurrentVertex() != Vertex.SLOT
                    || session.getBonusOrigin() != Vertex.ROULETTE || session.getRoundPhase() != RoundPhase.READY) {
                throw new IllegalStateException("No se pudo activar el bonus SLOT desde Ruleta");
            }
            return new SessionController(session, character);
        }

        var controller = new SessionController(session, character);
        var destination = Vertex.valueOf(target.name());
        var route = controller.availableMoves().stream()
                .filter(move -> move.destination() == destination)
                .findFirst().orElseThrow();
        var entry = controller.move(route);
        if (entry.kind() != UiStep.Kind.OPEN_TABLE) throw new IllegalStateException(entry.message());
        return controller;
    }
}
