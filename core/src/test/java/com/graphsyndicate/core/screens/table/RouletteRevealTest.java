package com.graphsyndicate.core.screens.table;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RouletteRevealTest {
    @Test
    void trajectorySlowsAndStopsAtTheEndOfTheVisualReveal() {
        float interval = RouletteReveal.SECONDS / 4;
        float first = RouletteReveal.position(interval);
        float second = RouletteReveal.position(2 * interval) - first;
        float third = RouletteReveal.position(3 * interval) - RouletteReveal.position(2 * interval);
        float fourth = RouletteReveal.position(4 * interval) - RouletteReveal.position(3 * interval);

        assertTrue(first > second && second > third && third > fourth && fourth > 0);
        assertEquals(0, RouletteReveal.position(-1), .0001f);
        assertEquals(RouletteReveal.TURNS, RouletteReveal.position(RouletteReveal.SECONDS + 1), .0001f);
    }
}
