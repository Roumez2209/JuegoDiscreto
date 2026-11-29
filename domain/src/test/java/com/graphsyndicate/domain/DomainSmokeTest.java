
package com.graphsyndicate.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DomainSmokeTest {

    @Test
    void shouldCalculateSimpleCombination() {
        int combinations = (5 * 4) / (2 * 1);

        assertEquals(10, combinations);
    }
}
