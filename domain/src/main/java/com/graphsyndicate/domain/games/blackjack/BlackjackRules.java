package com.graphsyndicate.domain.games.blackjack;

import com.graphsyndicate.domain.games.poker.PokerCard;
import com.graphsyndicate.domain.games.poker.Rank;
import java.util.List;

public record BlackjackRules(int entry, int win, int draw, int loss, int dealerStandsAt) {
    public static final BlackjackRules BASIC = new BlackjackRules(20, 40, 20, 0, 17);

    public BlackjackRules {
        if (entry <= 0 || win < 0 || draw < 0 || loss < 0 || dealerStandsAt < 1 || dealerStandsAt > 21)
            throw new IllegalArgumentException("Invalid blackjack rules");
    }

    public static int score(List<PokerCard> hand) {
        int total = 0;
        int aces = 0;
        for (PokerCard card : hand) {
            if (card.rank() == Rank.ACE) {
                aces++;
                total += 11;
            } else {
                total += Math.min(10, card.rank().getValue());
            }
        }
        // Lower one ace at a time so the hand keeps its highest playable total.
        while (total > 21 && aces > 0) {
            total -= 10;
            aces--;
        }
        return total;
    }
}
