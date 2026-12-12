package com.graphsyndicate.domain.games.poker;

import com.graphsyndicate.domain.table.RoundOutcome;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class PokerShowdownTest {
    @Test void equalPairsCompareTheAceWithTheSeven() {
        var nines = List.of(new PokerCard(Rank.NINE, Suit.CLUBS), new PokerCard(Rank.NINE, Suit.HEARTS));
        var player = PokerHandEvaluator.evaluateThree(List.of(nines.getFirst(), nines.getLast(), new PokerCard(Rank.ACE, Suit.SPADES)));
        var house = PokerHandEvaluator.evaluateThree(List.of(nines.getFirst(), nines.getLast(), new PokerCard(Rank.SEVEN, Suit.DIAMONDS)));
        assertEquals("Desempate: A supera a 7.", PokerShowdown.reason(RoundOutcome.WON, player, house));
        assertEquals("Pareja de nueves · desempate: A", PokerShowdown.describe(player));
        assertEquals("Misma categoría y mismos rangos.", PokerShowdown.reason(RoundOutcome.DRAW, house, house));
        var trips = new PokerHandValue(PokerHandCategory.TRIPS, List.of(2));
        assertEquals("Trío supera a pareja.", PokerShowdown.reason(RoundOutcome.LOST, player, trips));
    }
}
