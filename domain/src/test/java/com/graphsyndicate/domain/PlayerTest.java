package com.graphsyndicate.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PlayerTest {

    private final Player player = new Player();

    @Test
    void shouldInitializePlayerWithCorrectName() {
        assertEquals("Tralalerito Fiu Fiu", player.getName());
    }

    @Test
    void shouldStartWith50Tokens() {
        assertEquals(50, player.getTokens());
    }

    @Test
    void shouldAffordValidAmount() {
        assertTrue(player.canAfford(20));
    }

    @Test
    void shouldNotAffordAmountGreaterThanBalance() {
        assertFalse(player.canAfford(80));
    }

    @Test
    void shouldAffordZeroTokens() {
        assertTrue(player.canAfford(0));
    }

    @Test
    void shouldRejectNegativeAmountInCanAfford() {
        assertThrows(
                IllegalArgumentException.class,
                () -> player.canAfford(-10)
        );
    }

    @Test
    void shouldSpendTokensCorrectly() {
        player.spendTokens(20);

        assertEquals(30, player.getTokens());
    }

    @Test
    void shouldRejectSpendingMoreThanAvailable() {
        assertThrows(
                IllegalStateException.class,
                () -> player.spendTokens(80)
        );

        assertEquals(50, player.getTokens());
    }

    @Test
    void shouldRejectNegativeSpending() {
        assertThrows(
                IllegalArgumentException.class,
                () -> player.spendTokens(-10)
        );

        assertEquals(50, player.getTokens());
    }

    @Test
    void shouldAddTokensCorrectly() {
        player.addTokens(25);

        assertEquals(75, player.getTokens());
    }

    @Test
    void shouldRejectNegativeTokenRewards() {
        assertThrows(
                IllegalArgumentException.class,
                () -> player.addTokens(-10)
        );

        assertEquals(50, player.getTokens());
    }
}
