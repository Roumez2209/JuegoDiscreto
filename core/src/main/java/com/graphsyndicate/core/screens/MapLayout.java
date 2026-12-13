package com.graphsyndicate.core.screens;

import com.badlogic.gdx.math.Vector2;
import com.graphsyndicate.domain.map.Graph;
import com.graphsyndicate.domain.map.Vertex;

import java.util.ArrayList;
import java.util.List;

import static com.graphsyndicate.domain.map.Vertex.*;

/** Fixed positions and clearance for the casino board, in DesignStage units. */
final class MapLayout {
    static final float WIDTH = 862;
    static final float HEIGHT = 442;
    static final float ROUTE_CLEARANCE = 52;
    private static final List<Vertex> VERTICES = List.of(Vertex.values());

    record Edge(Vertex from, Vertex to, int weight, MapCurve curve) {
        boolean loop() {
            return from == to;
        }
    }

    private MapLayout() {}

    static List<Vertex> vertices() {
        return VERTICES;
    }

    static Vector2 position(Vertex vertex) {
        return switch (vertex) {
            case START -> new Vector2(68, 220);
            case ROULETTE -> new Vector2(225, 220);
            case POKER -> new Vector2(510, 357);
            case BLACKJACK -> new Vector2(510, 83);
            case ORACLE -> new Vector2(781, 220);
            case SLOT -> new Vector2(448, 220);
        };
    }

    static List<Edge> edges(Graph graph) {
        List<Edge> edges = new ArrayList<>();
        for (Vertex from : vertices()) {
            if (from == SLOT) continue;
            for (Vertex to : vertices()) {
                if (to != SLOT && graph.existsEdge(from, to)) {
                    edges.add(new Edge(from, to, graph.getEdgeWeight(from, to),
                            curve(from, to, graph.existsEdge(to, from))));
                }
            }
        }
        return List.copyOf(edges);
    }

    private static MapCurve curve(Vertex from, Vertex to, boolean paired) {
        Vector2 start = position(from);
        Vector2 end = position(to);
        if (from == to) {
            float angle = switch (from) {
                case ROULETTE -> 106;
                case POKER -> 40;
                case BLACKJACK -> -28;
                case ORACLE -> 105;
                default -> 90;
            };
            Vector2 outward = new Vector2(1, 0).setAngleDeg(angle);
            Vector2 sideways = outward.cpy().rotate90(1);
            // Blackjack's return points at the right rim, clear of the nameplate below.
            float sweep = from == BLACKJACK ? -68 : 68;
            return new MapCurve(start, start.cpy().mulAdd(outward, 124).mulAdd(sideways, sweep),
                    end.cpy().mulAdd(outward, 124).mulAdd(sideways, -sweep), end, .5f, 0);
        }
        Vector2 across = end.cpy().sub(start).nor().rotate90(1);
        float spread = paired ? (from == ROULETTE || to == ROULETTE ? 18 : 29) : 7;
        return new MapCurve(start, start.cpy().lerp(end, 1f / 3).mulAdd(across, spread),
                start.cpy().lerp(end, 2f / 3).mulAdd(across, spread), end, .5f, 0);
    }
}
