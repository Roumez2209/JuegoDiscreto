package com.graphsyndicate.core.screens;

import com.badlogic.gdx.math.Vector2;
import com.graphsyndicate.domain.Vertex;

import java.util.EnumMap;
import java.util.Map;

/** Screen positions of the map vertices inside the map area. Pure presentation data. */
final class MapLayout {

    static final float WIDTH = 760f;
    static final float HEIGHT = 440f;

    private static final Map<Vertex, Vector2> POSITIONS = new EnumMap<>(Vertex.class);

    static {
        POSITIONS.put(Vertex.START, new Vector2(70, 220));
        POSITIONS.put(Vertex.ROULETTE, new Vector2(250, 220));
        POSITIONS.put(Vertex.POKER, new Vector2(470, 360));
        POSITIONS.put(Vertex.BLACKJACK, new Vector2(470, 80));
        POSITIONS.put(Vertex.SLOT, new Vector2(470, 220));
        POSITIONS.put(Vertex.ORACLE, new Vector2(680, 220));
    }

    private MapLayout() {
    }

    /** Center of the vertex node. Returns a copy. */
    static Vector2 position(Vertex vertex) {
        return new Vector2(POSITIONS.get(vertex));
    }
}
