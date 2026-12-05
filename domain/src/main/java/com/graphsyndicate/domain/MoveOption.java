package com.graphsyndicate.domain;

/** A voluntary graph route with the current cost and session validation result. */
public record MoveOption(Vertex destination, int cost, boolean enabled, MoveStatus reason) {
}
