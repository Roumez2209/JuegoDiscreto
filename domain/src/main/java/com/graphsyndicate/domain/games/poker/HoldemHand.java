package com.graphsyndicate.domain.games.poker;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/** The strongest five-card subset, with lexicographic kickers. */
public record HoldemHand(Category category, List<Integer> ranks, List<PokerCard> cards)
        implements Comparable<HoldemHand> {
    public enum Category {
        HIGH_CARD("Carta alta"), PAIR("Pareja"), TWO_PAIR("Doble pareja"), TRIPS("Trío"),
        STRAIGHT("Escalera"), FLUSH("Color"), FULL_HOUSE("Full house"), QUADS("Póker"),
        STRAIGHT_FLUSH("Escalera de color");

        private final String label;
        Category(String label) { this.label = label; }
    }

    public HoldemHand {
        ranks = List.copyOf(ranks);
        cards = List.copyOf(cards);
    }

    /**
     * Compares all five-card subsets, including all 21 subsets of a seven-card hand.
     * The mask scan takes O(n × 2ⁿ) time and uses O(1) auxiliary space for the
     * fixed-size candidate hand and ranking data.
     *
     * @param available private and visible community cards available to this player
     * @return the highest category and kicker sequence among all subsets
     * @throws IllegalArgumentException if the input does not contain five to seven distinct cards
     */
    public static HoldemHand best(List<PokerCard> available) {
        if (available.size() < 5 || available.size() > 7 || available.stream().distinct().count() != available.size()) {
            throw new IllegalArgumentException("Five to seven distinct cards are required");
        }
        HoldemHand best = null;
        for (int mask = 0; mask < (1 << available.size()); mask++) {
            if (Integer.bitCount(mask) != 5) continue;
            List<PokerCard> subset = new ArrayList<>(5);
            for (int i = 0; i < available.size(); i++) {
                if ((mask & (1 << i)) != 0) subset.add(available.get(i));
            }
            HoldemHand candidate = score(subset);
            if (best == null || candidate.compareTo(best) > 0) best = candidate;
        }
        return best;
    }

    private static HoldemHand score(List<PokerCard> cards) {
        int[] counts = new int[15];
        for (PokerCard card : cards) counts[card.rank().getValue()]++;
        List<Integer> groups = IntStream.rangeClosed(2, 14).filter(rank -> counts[rank] != 0).boxed()
                .sorted(Comparator.<Integer>comparingInt(rank -> counts[rank])
                        .thenComparingInt(rank -> rank).reversed()).toList();
        int high = groups.getFirst();
        // The wheel treats the ace as low and compares as a five-high straight.
        int straight = groups.size() != 5 ? 0
                : high - groups.getLast() == 4 ? high
                : groups.equals(List.of(14, 5, 4, 3, 2)) ? 5 : 0;
        boolean flush = cards.stream().allMatch(card -> card.suit() == cards.getFirst().suit());
        Category category;
        if (flush && straight > 0) category = Category.STRAIGHT_FLUSH;
        else if (counts[high] == 4) category = Category.QUADS;
        else if (counts[high] == 3 && groups.size() == 2) category = Category.FULL_HOUSE;
        else if (flush) category = Category.FLUSH;
        else if (straight > 0) category = Category.STRAIGHT;
        else if (counts[high] == 3) category = Category.TRIPS;
        else if (counts[high] == 2 && groups.size() == 3) category = Category.TWO_PAIR;
        else if (counts[high] == 2) category = Category.PAIR;
        else category = Category.HIGH_CARD;
        return new HoldemHand(category, straight > 0 ? List.of(straight) : groups, cards);
    }

    public String label() {
        return category == Category.STRAIGHT_FLUSH && ranks.getFirst() == 14 ? "Escalera real" : category.label;
    }

    @Override public int compareTo(HoldemHand other) {
        int result = category.compareTo(other.category);
        for (int i = 0; result == 0 && i < ranks.size(); i++) {
            result = Integer.compare(ranks.get(i), other.ranks.get(i));
        }
        return result;
    }
}
