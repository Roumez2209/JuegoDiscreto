package com.graphsyndicate.domain;

import com.graphsyndicate.domain.games.poker.PokerBestHand;
import com.graphsyndicate.domain.games.poker.PokerCard;
import com.graphsyndicate.domain.games.poker.PokerHandEvaluator;
import com.graphsyndicate.domain.games.poker.PokerHandValue;
import com.graphsyndicate.domain.games.poker.Rank;
import com.graphsyndicate.domain.games.poker.Suit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import static com.graphsyndicate.domain.games.poker.PokerHandCategory.HIGH_CARD;
import static com.graphsyndicate.domain.games.poker.PokerHandCategory.PAIR;
import static com.graphsyndicate.domain.games.poker.PokerHandCategory.TRIPS;
import static com.graphsyndicate.domain.games.poker.Rank.ACE;
import static com.graphsyndicate.domain.games.poker.Rank.FIVE;
import static com.graphsyndicate.domain.games.poker.Rank.FOUR;
import static com.graphsyndicate.domain.games.poker.Rank.JACK;
import static com.graphsyndicate.domain.games.poker.Rank.KING;
import static com.graphsyndicate.domain.games.poker.Rank.NINE;
import static com.graphsyndicate.domain.games.poker.Rank.QUEEN;
import static com.graphsyndicate.domain.games.poker.Rank.SEVEN;
import static com.graphsyndicate.domain.games.poker.Rank.SIX;
import static com.graphsyndicate.domain.games.poker.Rank.THREE;
import static com.graphsyndicate.domain.games.poker.Rank.TWO;
import static com.graphsyndicate.domain.games.poker.Suit.CLUBS;
import static com.graphsyndicate.domain.games.poker.Suit.DIAMONDS;
import static com.graphsyndicate.domain.games.poker.Suit.HEARTS;
import static com.graphsyndicate.domain.games.poker.Suit.SPADES;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PokerHandEvaluatorTest {
    private static PokerHandValue hand(Rank first, Rank second, Rank third) {
        return PokerHandEvaluator.evaluateThree(List.of(new PokerCard(first, HEARTS),
                new PokerCard(second, CLUBS), new PokerCard(third, DIAMONDS)));
    }

    @Test void categoriesAndTieBreakersHaveTheirPublishedOrder() {
        assertTrue(hand(TWO, TWO, TWO).compareTo(hand(ACE, ACE, KING)) > 0);
        assertTrue(hand(TWO, TWO, THREE).compareTo(hand(ACE, KING, QUEEN)) > 0);
        assertTrue(hand(THREE, THREE, THREE).compareTo(hand(TWO, TWO, TWO)) > 0);
        assertTrue(hand(THREE, THREE, TWO).compareTo(hand(TWO, TWO, ACE)) > 0);
        assertTrue(hand(ACE, NINE, NINE).compareTo(hand(NINE, NINE, SEVEN)) > 0);
        assertEquals(List.of(9, 14), hand(ACE, NINE, NINE).tieBreakers());
        assertTrue(hand(ACE, FIVE, TWO).compareTo(hand(KING, QUEEN, JACK)) > 0);
        assertTrue(hand(ACE, SIX, TWO).compareTo(hand(ACE, FIVE, FOUR)) > 0);
        assertTrue(hand(ACE, SIX, THREE).compareTo(hand(ACE, SIX, TWO)) > 0);
        assertEquals(0, hand(ACE, SIX, THREE).compareTo(hand(SIX, THREE, ACE)));
    }

    @Test void findsTheOnlyWinningTripleInEveryOneOfTheTwentyPositions() {
        var trips = List.of(new PokerCard(TWO, HEARTS), new PokerCard(TWO, CLUBS), new PokerCard(TWO, SPADES));
        var others = List.of(new PokerCard(ACE, CLUBS), new PokerCard(KING, CLUBS), new PokerCard(QUEEN, CLUBS));
        for (int i = 0; i < 4; i++) {
            for (int j = i + 1; j < 5; j++) {
                for (int k = j + 1; k < 6; k++) {
                    var six = new ArrayList<>(others);
                    six.add(i, trips.get(0));
                    six.add(j, trips.get(1));
                    six.add(k, trips.get(2));
                    var best = PokerHandEvaluator.bestHand(six);
                    assertEquals(new PokerHandValue(TRIPS, List.of(2)), best.value());
                    assertEquals(trips, best.cards());
                }
            }
        }
    }

    @Test void bestHandOfSevenMatchesBruteForce() {
        var deck = new ArrayList<PokerCard>();
        for (Suit suit : Suit.values()) {
            for (Rank rank : Rank.values()) deck.add(new PokerCard(rank, suit));
        }
        var random = new Random(7);
        for (int round = 0; round < 2000; round++) {
            Collections.shuffle(deck, random);
            var seven = List.copyOf(deck.subList(0, 7));
            PokerHandValue expected = null;
            int combinations = 0;
            // Cada máscara de tres bits es una de las 35 combinaciones.
            for (int mask = 0; mask < 1 << 7; mask++) {
                if (Integer.bitCount(mask) != 3) continue;
                var three = new ArrayList<PokerCard>();
                for (int i = 0; i < 7; i++) {
                    if ((mask & 1 << i) != 0) three.add(seven.get(i));
                }
                var value = PokerHandEvaluator.evaluateThree(three);
                if (expected == null || value.compareTo(expected) > 0) expected = value;
                combinations++;
            }
            assertEquals(35, combinations);
            assertEquals(expected, PokerHandEvaluator.bestHand(seven).value());
        }
    }

    @Test void bestHandAcceptsThreeToSevenCardsOnly() {
        var cards = Arrays.stream(Rank.values()).limit(8).map(rank -> new PokerCard(rank, HEARTS)).toList();
        for (int size = 3; size <= 7; size++) {
            assertEquals(3, PokerHandEvaluator.bestHand(cards.subList(0, size)).cards().size());
        }
        assertThrows(IllegalArgumentException.class, () -> PokerHandEvaluator.bestHand(cards));
    }

    @Test void rejectsMalformedHandsAndContradictoryValues() {
        var a = new PokerCard(ACE, HEARTS);
        var b = new PokerCard(KING, CLUBS);
        var c = new PokerCard(QUEEN, SPADES);
        assertThrows(NullPointerException.class, () -> PokerHandEvaluator.bestHand(null));
        assertThrows(NullPointerException.class, () -> PokerHandEvaluator.evaluateThree(Arrays.asList(a, b, null)));
        assertThrows(IllegalArgumentException.class, () -> PokerHandEvaluator.bestHand(List.of(a, b)));
        assertThrows(IllegalArgumentException.class, () -> PokerHandEvaluator.evaluateThree(List.of(a, b)));
        assertThrows(IllegalArgumentException.class, () -> PokerHandEvaluator.evaluateThree(List.of(a, b, a)));
        assertThrows(IllegalArgumentException.class, () -> PokerHandEvaluator.bestHand(List.of(a, b, c, a, b, c)));
        assertThrows(IllegalArgumentException.class, () -> new PokerHandValue(PAIR, List.of(9)));
        assertThrows(NullPointerException.class, () -> new PokerHandValue(null, List.of(9)));
        var high = new PokerHandValue(HIGH_CARD, List.of(14, 13, 12));
        assertThrows(IllegalArgumentException.class, () -> new PokerBestHand(high, List.of(a, b, a)));
        assertThrows(IllegalArgumentException.class, () -> new PokerBestHand(high, List.of(a, b)));
        assertThrows(NullPointerException.class, () -> new PokerBestHand(high, null));
        assertThrows(IllegalArgumentException.class, () -> new PokerBestHand(hand(TWO, TWO, TWO), List.of(a, b, c)));
    }
}
