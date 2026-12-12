package com.graphsyndicate.domain;

import com.graphsyndicate.domain.games.poker.PokerBestHand;
import com.graphsyndicate.domain.games.poker.PokerCard;
import com.graphsyndicate.domain.games.poker.PokerHandEvaluator;
import com.graphsyndicate.domain.games.poker.PokerHandValue;
import com.graphsyndicate.domain.games.poker.Rank;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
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
                    var best = PokerHandEvaluator.bestOfSix(six);
                    assertEquals(new PokerHandValue(TRIPS, List.of(2)), best.value());
                    assertEquals(trips, best.cards());
                }
            }
        }
    }

    @Test void rejectsMalformedHandsAndContradictoryValues() {
        var a = new PokerCard(ACE, HEARTS);
        var b = new PokerCard(KING, CLUBS);
        var c = new PokerCard(QUEEN, SPADES);
        assertThrows(NullPointerException.class, () -> PokerHandEvaluator.bestOfSix(null));
        assertThrows(NullPointerException.class, () -> PokerHandEvaluator.evaluateThree(Arrays.asList(a, b, null)));
        assertThrows(IllegalArgumentException.class, () -> PokerHandEvaluator.bestOfSix(List.of(a, b, c)));
        assertThrows(IllegalArgumentException.class, () -> PokerHandEvaluator.evaluateThree(List.of(a, b)));
        assertThrows(IllegalArgumentException.class, () -> PokerHandEvaluator.evaluateThree(List.of(a, b, a)));
        assertThrows(IllegalArgumentException.class, () -> PokerHandEvaluator.bestOfSix(List.of(a, b, c, a, b, c)));
        assertThrows(IllegalArgumentException.class, () -> new PokerHandValue(PAIR, List.of(9)));
        assertThrows(NullPointerException.class, () -> new PokerHandValue(null, List.of(9)));
        var high = new PokerHandValue(HIGH_CARD, List.of(14, 13, 12));
        assertThrows(IllegalArgumentException.class, () -> new PokerBestHand(high, List.of(a, b, a)));
        assertThrows(IllegalArgumentException.class, () -> new PokerBestHand(high, List.of(a, b)));
        assertThrows(NullPointerException.class, () -> new PokerBestHand(high, null));
        assertThrows(IllegalArgumentException.class, () -> new PokerBestHand(hand(TWO, TWO, TWO), List.of(a, b, c)));
    }
}
