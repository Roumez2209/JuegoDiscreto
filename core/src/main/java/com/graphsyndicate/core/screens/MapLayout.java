package com.graphsyndicate.core.screens;

import com.badlogic.gdx.math.Vector2;
import com.graphsyndicate.domain.map.Graph;
import com.graphsyndicate.domain.map.Vertex;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Screen positions of the map vertices inside the map area. Pure presentation data. */
final class MapLayout {

    static final float WIDTH = 850f;
    static final float HEIGHT = 414f;

    private static final Map<Vertex, Vector2> POSITIONS = new EnumMap<>(Vertex.class);

    static {
        POSITIONS.put(Vertex.START, new Vector2(68, 199));
        POSITIONS.put(Vertex.ROULETTE, new Vector2(221, 199));
        POSITIONS.put(Vertex.POKER, new Vector2(511, 309));
        POSITIONS.put(Vertex.BLACKJACK, new Vector2(511, 84));
        POSITIONS.put(Vertex.SLOT, new Vector2(396, 197));
        POSITIONS.put(Vertex.ORACLE, new Vector2(754, 199));
    }

    /** One visual path per pair. A missing direction has no weight. */
    record Path(Vertex a, Vertex b, Integer forward, Integer reverse) {
        boolean loop() {
            return a == b;
        }
    }

    static List<Vertex> vertices() {
        return List.of(Vertex.values());
    }

    static List<Path> paths(Graph graph) {
        List<Path> paths = new ArrayList<>();
        List<Vertex> vertices = vertices();
        for (Vertex a : vertices) {
            for (Vertex b : vertices.subList(a.ordinal(), vertices.size())) {
                Integer forward = weight(graph, a, b);
                Integer reverse = a == b ? null : weight(graph, b, a);
                if (forward != null || reverse != null) {
                    paths.add(new Path(a, b, forward, reverse));
                }
            }
        }
        return List.copyOf(paths);
    }

    private static Integer weight(Graph graph, Vertex from, Vertex to) {
        return graph.existsEdge(from, to) ? graph.getEdgeWeight(from, to) : null;
    }

    static List<Vector2> trail(Vertex from, Vertex to) {
        Vector2 at = position(from);
        if (from != to) {
            return List.of(at, position(to));
        }
        return List.of(at, at.cpy().add(-24, 42), at.cpy().add(-24, 82),
                at.cpy().add(24, 82), at.cpy().add(24, 42), at.cpy());
    }

    private MapLayout() {
    }

    /** Center of the vertex node. Returns a copy. */
    static Vector2 position(Vertex vertex) {
        return new Vector2(POSITIONS.get(vertex));
    }
}
