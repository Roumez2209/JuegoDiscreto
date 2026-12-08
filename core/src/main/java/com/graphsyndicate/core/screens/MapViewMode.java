package com.graphsyndicate.core.screens;

/** Presentation emphasis over a single, unchanged directed graph. */
enum MapViewMode {
    PLAYER, MATHEMATICAL;

    boolean showsWeight(boolean offered, boolean focused) {
        return this == MATHEMATICAL || offered || focused;
    }
}
