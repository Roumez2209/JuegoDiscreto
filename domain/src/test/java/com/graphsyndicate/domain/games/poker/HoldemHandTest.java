package com.graphsyndicate.domain.games.poker;

import org.junit.jupiter.api.Test;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HoldemHandTest {
    @Test
    void coversAllRanksAndWheelInAscendingStrength() {
        var examples = List.of("AS KD JH 8C 4H", "AS AD JH 8C 4H", "AS AD JH JC 4H",
                "AS AD AH 8C 4H", "AS 2D 3H 4C 5H", "AS JS 8S 6S 2S", "AS AD AH 8C 8H",
                "AS AD AH AC 4H", "AS KS QS JS TS");
        for (int i = 0; i < examples.size(); i++) {
            var hand = HoldemHand.best(cards(examples.get(i)));
            assertEquals(HoldemHand.Category.values()[i], hand.category());
            if (i > 0) assertTrue(hand.compareTo(HoldemHand.best(cards(examples.get(i - 1)))) > 0);
        }
        assertEquals(List.of(5), HoldemHand.best(cards(examples.get(4))).ranks());
        assertEquals("Escalera real", HoldemHand.best(cards(examples.getLast())).label());
    }

    @Test
    void comparesKickersAndAllowsPlayingTheBoard() {
        var high = HoldemHand.best(cards("AS AD KH JC 9H 5S 2H"));
        var low = HoldemHand.best(cards("AS AD QH JC 9H 5S 2H"));
        assertTrue(high.compareTo(low) > 0);
        var first = HoldemHand.best(cards("AS KS QS JS TS 4D 8H"));
        var second = HoldemHand.best(cards("AS KS QS JS TS 5D 9H"));
        assertEquals(0, first.compareTo(second));
        assertEquals(cards("AS KS QS JS TS"), first.cards());
        assertThrows(IllegalArgumentException.class, () -> HoldemHand.best(cards("AS AS QS JS TS")));
    }

    private List<PokerCard> cards(String input) {
        return Arrays.stream(input.split(" ")).map(card -> new PokerCard(
                Rank.values()["23456789TJQKA".indexOf(card.charAt(0))],
                Suit.values()["HDCS".indexOf(card.charAt(1))])).toList();
    }
}
