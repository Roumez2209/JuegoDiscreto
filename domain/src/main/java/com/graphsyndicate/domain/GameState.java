package com.graphsyndicate.domain;

import com.graphsyndicate.domain.map.Vertex;

import com.graphsyndicate.domain.map.Vertex;

import java.util.Set;

public record GameState(
        Vertex currentVertex,
        int tokens,
        Set<Vertex> playedTables,
        Vertex bonusOrigin,
        int winStreak
) {
    public GameState {
        /*We use a compact constructor to create an immutable copy of playedTables,
         * because even if a record has final attributes, a Set can still be modified.
         * In this way, other classes cannot change the played tables through GameState,
         * and the original state remains independent of future changes.*/
        playedTables = Set.copyOf(playedTables);
    }
}