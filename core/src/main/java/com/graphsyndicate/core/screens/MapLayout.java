package com.graphsyndicate.core.screens;

import com.badlogic.gdx.math.Vector2;
import com.graphsyndicate.domain.map.Vertex;

import java.util.EnumMap;
import java.util.Map;

/** Screen positions of the map vertices inside the map area. Pure presentation data. */
final class MapLayout {

    static final float WIDTH = 795f;
    static final float HEIGHT = 430f;

    private static final Map<Vertex, Vector2> POSITIONS = new EnumMap<>(Vertex.class);

    static {
        POSITIONS.put(Vertex.START, new Vector2(86, 220));
        POSITIONS.put(Vertex.ROULETTE, new Vector2(276, 219));
        POSITIONS.put(Vertex.POKER, new Vector2(488, 342));
        POSITIONS.put(Vertex.BLACKJACK, new Vector2(488, 106));
        POSITIONS.put(Vertex.SLOT, new Vector2(691, 106));
        POSITIONS.put(Vertex.ORACLE, new Vector2(691, 342));
    }

    private MapLayout() {
    }

    /** Center of the vertex node. Returns a copy. */
    static Vector2 position(Vertex vertex) {
        return new Vector2(POSITIONS.get(vertex));
    }
}
