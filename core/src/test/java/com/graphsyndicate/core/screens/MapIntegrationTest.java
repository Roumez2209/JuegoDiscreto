package com.graphsyndicate.core.screens;

import com.badlogic.gdx.math.Circle;
import com.badlogic.gdx.math.Intersector;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.graphsyndicate.core.session.GameApiFactories;
import com.graphsyndicate.core.session.SessionController;
import com.graphsyndicate.core.ui.DisplayText;
import com.graphsyndicate.domain.GameSession;
import com.graphsyndicate.domain.GameState;
import com.graphsyndicate.domain.MoveOption;
import com.graphsyndicate.domain.MoveResult;
import com.graphsyndicate.domain.MoveStatus;
import com.graphsyndicate.domain.RoundPhase;
import com.graphsyndicate.domain.demo.DemoTableFactory;
import com.graphsyndicate.domain.map.Graph;
import com.graphsyndicate.domain.map.Vertex;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.graphsyndicate.domain.map.Vertex.*;
import static org.junit.jupiter.api.Assertions.*;

class MapIntegrationTest {
    private final Graph graph = new Graph();

    @Test
    void showsEachOfficialVertexAndEachDirectedWeightExactlyOnce() {
        assertEquals(Set.of(START, ROULETTE, POKER, BLACKJACK, ORACLE, SLOT),
                new HashSet<>(MapLayout.vertices()));
        assertEquals(6, MapLayout.vertices().size());
        assertEquals(6, MapLayout.vertices().stream().map(MapLayout::position).distinct().count());

        Map<List<Vertex>, Integer> directed = new HashMap<>();
        for (MapLayout.Edge edge : MapLayout.edges(graph)) {
            assertEquals(edge.from() == SLOT || edge.to() == SLOT, edge.bonus());
            assertEquals(!edge.bonus(), MapViewMode.PLAYER.showsRoute(edge));
            assertTrue(MapViewMode.MATHEMATICAL.showsRoute(edge));
            assertNull(directed.put(List.of(edge.from(), edge.to()), edge.weight()));
        }
        assertEquals(19, directed.size());
        assertEquals(6, MapLayout.edges(graph).stream().filter(MapLayout.Edge::bonus).count());
        for (Vertex from : Vertex.values()) {
            for (Vertex to : Vertex.values()) {
                Integer shown = directed.get(List.of(from, to));
                if (graph.existsEdge(from, to)) {
                    assertEquals(graph.getEdgeWeight(from, to), shown, from + " → " + to);
                } else {
                    assertNull(shown, from + " → " + to);
                }
            }
        }
    }

    @Test
    void pairedCurvesHaveTheirOwnBadgesAndArrowsPointIntoTheDestination() {
        List<MapLayout.Edge> edges = MapLayout.edges(graph);
        for (MapLayout.Edge edge : edges) {
            MapCurve curve = edge.curve();
            Vector2[] points = curve.visible();
            Vector2 start = MapLayout.position(edge.from());
            Vector2 destination = MapLayout.position(edge.to());
            Vector2 tip = points[points.length - 1];
            assertEquals(start, curve.at(new Vector2(), 0));
            assertEquals(destination, curve.at(new Vector2(), 1));
            assertTrue(tip.dst(destination) >= MapLayout.ROUTE_CLEARANCE);
            assertTrue(destination.cpy().sub(tip).dot(curve.heading()) > 0);
            assertTrue(List.of(points).stream().anyMatch(point -> point.dst2(curve.badgeAnchor()) < 10),
                    "Badge must follow the curve " + edge.from() + " → " + edge.to());

            if (edge.loop()) {
                assertTrue(curve.badge().dst(start) > MapLayout.ROUTE_CLEARANCE + 24);
                assertTrue(points[0].dst(tip) > 35);
            } else {
                edges.stream().filter(reverse -> reverse.from() == edge.to() && reverse.to() == edge.from())
                        .findFirst().ifPresent(reverse -> {
                            Vector2 axis = destination.cpy().sub(start);
                            float left = axis.crs(curve.badge().cpy().sub(start));
                            float right = axis.crs(reverse.curve().badge().cpy().sub(start));
                            assertTrue(left * right < 0);
                            assertTrue(Math.abs(curve.badge().x - reverse.curve().badge().x) > 32
                                    || Math.abs(curve.badge().y - reverse.curve().badge().y) > 22);
                            assertTrue(curve.badge().dst(curve.badgeAnchor()) <= 8.01f);
                        });
            }
        }
        assertEquals(4, edges.stream().filter(MapLayout.Edge::loop).count());
    }

    @Test
    void weightPlatesFitOnTheBoardAndDirectedPathsDoNotIntersect() {
        List<MapLayout.Edge> edges = MapLayout.edges(graph);
        for (int i = 0; i < edges.size(); i++) {
            MapLayout.Edge edge = edges.get(i);
            Rectangle badge = plate(edge);
            assertTrue(badge.x >= 0 && badge.y >= 0);
            assertTrue(badge.x + badge.width <= MapLayout.WIDTH);
            assertTrue(badge.y + badge.height <= MapLayout.HEIGHT);
            Vector2[] points = edge.curve().visible();
            for (Vertex vertex : MapLayout.vertices()) {
                Vector2 center = MapLayout.position(vertex);
                assertFalse(Intersector.overlaps(new Circle(center, 45), badge),
                        edge.from() + " → " + edge.to() + " on " + vertex);
                if (edge.from() != vertex && edge.to() != vertex) {
                    assertTrue(List.of(points).stream().noneMatch(point -> point.dst2(center) < 49 * 49));
                }
            }
            for (MapLayout.Edge other : edges.subList(i + 1, edges.size())) {
                assertFalse(badge.overlaps(plate(other)), edge + " vs " + other);
                Vector2[] otherPoints = other.curve().visible();
                for (int a = 1; a < points.length; a++) {
                    for (int b = 1; b < otherPoints.length; b++) {
                        assertFalse(Intersector.intersectSegments(points[a - 1], points[a],
                                otherPoints[b - 1], otherPoints[b], null), () -> edge + " vs " + other);
                    }
                }
            }
        }
    }

    private static Rectangle plate(MapLayout.Edge edge) {
        Vector2 center = edge.curve().badge();
        return new Rectangle(center.x - 16, center.y - 11, 32, 22);
    }

    @Test
    void academicModeShowsEveryWeightWhilePlayerModeEmphasizesOfferedRoutes() {
        CountingSession api = new CountingSession(graph);
        GameState before = api.getState();
        assertEquals(19, MapLayout.edges(graph).stream()
                .filter(edge -> MapViewMode.MATHEMATICAL.showsWeight(false, false)).count());
        long playerWeights = MapLayout.edges(graph).stream()
                .filter(MapViewMode.PLAYER::showsRoute)
                .filter(edge -> MapViewMode.PLAYER.showsWeight(edge.from() == before.currentVertex()
                        && api.getAvailableMoves().stream().anyMatch(move -> move.destination() == edge.to()), false))
                .count();
        assertEquals(1, playerWeights);
        assertTrue(MapViewMode.PLAYER.showsWeight(false, true));
        assertEquals(before, api.getState());
        assertEquals(0, api.requests);
    }

    @Test
    void confirmsPositionBalanceAndSingleChargeAcrossTheHandoff() {
        CountingSession api = new CountingSession(graph);
        SessionController session = new SessionController(api);
        MapTravel travel = new MapTravel();
        GameState before = session.state();
        MoveOption option = session.availableMoves().get(0);
        assertEquals(ROULETTE, option.destination());
        assertEquals(MoveStatus.SUCCESS, travel.request(session, option));

        MapTravel.Arrival moving = travel.arrival();
        assertTrue(travel.locked());
        assertEquals(before, moving.before());
        assertEquals(ROULETTE, moving.confirmed().currentVertex());
        assertEquals(35, moving.confirmed().tokens());
        assertEquals(RoundPhase.READY, session.roundPhase());
        assertEquals(graph.getEdgeWeight(START, ROULETTE), moving.charged());
        MapCurve route = MapLayout.edges(graph).get(0).curve();
        assertEquals(MapLayout.position(ROULETTE), route.at(new Vector2(), 1));

        assertNull(travel.request(session, option));
        assertEquals(moving, travel.finish());
        // MapScreen keeps this same travel instance during the delay before navigation.
        assertTrue(travel.locked());
        assertNull(travel.finish());
        assertNull(travel.request(session, option));
        assertEquals(1, api.requests);
        assertEquals(moving.confirmed(), session.state());
    }

    @Test
    void domainRejectionLeavesPositionAndBalanceUntouched() {
        CountingSession api = new CountingSession(graph);
        SessionController session = new SessionController(api);
        MapTravel travel = new MapTravel();
        GameState before = session.state();

        assertEquals(MoveStatus.NO_EDGE,
                travel.request(session, new MoveOption(ORACLE, 0, true, MoveStatus.SUCCESS)));
        assertEquals(1, api.requests);
        assertFalse(travel.locked());
        assertNull(travel.finish());
        assertEquals(before, session.state());
    }

    @Test
    void insufficientTokensAreReportedByTheSession() {
        Graph expensiveRoute = new Graph() {
            @Override
            public int getEdgeWeight(Vertex origin, Vertex destination) {
                return origin == START && destination == ROULETTE ? 51 : super.getEdgeWeight(origin, destination);
            }
        };
        CountingSession api = new CountingSession(expensiveRoute);
        SessionController session = new SessionController(api);
        MapTravel travel = new MapTravel();
        GameState before = session.state();
        MoveOption disabled = session.availableMoves().get(0);
        assertFalse(disabled.enabled());
        assertEquals(MoveStatus.INSUFFICIENT_TOKENS, disabled.reason());
        assertEquals("Fichas insuficientes", DisplayText.moveReason(disabled.reason()));
        assertEquals(MoveStatus.INSUFFICIENT_TOKENS, travel.request(session, disabled));
        assertNull(travel.arrival());
        assertFalse(travel.locked());
        assertEquals(before, session.state());
    }

    @Test
    void customTablesUseTheWeightsOfTheGraphSuppliedToTheFactory() {
        Graph custom = new Graph() {
            @Override
            public int getEdgeWeight(Vertex origin, Vertex destination) {
                return origin == START && destination == ROULETTE ? 17 : super.getEdgeWeight(origin, destination);
            }
        };
        var factory = GameApiFactories.withTables(custom, new DemoTableFactory());
        var session = factory.get();
        MoveOption option = session.getAvailableMoves().get(0);
        MapLayout.Edge edge = MapLayout.edges(custom).stream()
                .filter(route -> route.from() == START && route.to() == option.destination())
                .findFirst().orElseThrow();

        assertEquals(17, edge.weight());
        assertEquals(edge.weight(), option.cost());
        assertTrue(session.moveTo(option.destination()).success());
        assertEquals(33, session.getState().tokens());
        assertEquals(50, factory.get().getState().tokens());
    }

    @Test
    void oracleBlockComesFromTheSessionAndKeepsThePlayerAtPoker() {
        CountingSession api = new CountingSession(graph);
        SessionController session = new SessionController(api);
        finishDemoRound(session, ROULETTE);
        finishDemoRound(session, POKER);
        GameState before = session.state();
        MoveOption oracle = option(session, ORACLE);
        assertFalse(oracle.enabled());
        assertEquals(MoveStatus.ORACLE_LOCKED, oracle.reason());
        assertEquals("Oráculo bloqueado", DisplayText.moveReason(oracle.reason()));

        MapTravel travel = new MapTravel();
        assertEquals(MoveStatus.ORACLE_LOCKED, travel.request(session, oracle));
        assertFalse(travel.locked());
        assertNull(travel.finish());
        assertEquals(before, session.state());
    }

    private static void finishDemoRound(SessionController session, Vertex table) {
        session.move(option(session, table));
        session.enterRound();
        session.act(session.roundView().actions().get(0));
        assertEquals(RoundPhase.FINISHED, session.roundPhase());
    }

    private static MoveOption option(SessionController session, Vertex destination) {
        return session.availableMoves().stream().filter(move -> move.destination() == destination)
                .findFirst().orElseThrow();
    }

    private static final class CountingSession extends GameSession {
        private int requests;

        private CountingSession(Graph graph) {
            super(graph, new DemoTableFactory());
        }

        @Override
        public synchronized MoveResult moveTo(Vertex destination) {
            requests++;
            return super.moveTo(destination);
        }
    }
}
