package com.graphsyndicate.domain.games.poker;

import com.graphsyndicate.domain.table.RoundOutcome;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/** Describes the ordered tie breakers already computed by the evaluator. */
final class PokerShowdown {
    private static final List<String> NAMES = List.of("doses", "treses", "cuatros", "cincos",
            "seises", "sietes", "ochos", "nueves", "dieces", "jotas", "damas", "reyes", "ases");

    static String describe(PokerHandValue hand) {
        var ranks = hand.tieBreakers();
        return switch (hand.category()) {
            case TRIPS -> "Trío de " + name(ranks.getFirst());
            case PAIR -> "Pareja de " + name(ranks.getFirst()) + " · desempate: " + symbol(ranks.getLast());
            case HIGH_CARD -> "Carta alta · " + ranks.stream().map(PokerShowdown::symbol)
                    .collect(Collectors.joining(" · "));
        };
    }

    static String reason(RoundOutcome outcome, PokerHandValue player, PokerHandValue house) {
        if (outcome == RoundOutcome.DRAW) return "Misma categoría y mismos rangos.";
        var winner = outcome == RoundOutcome.WON ? player : house;
        var other = outcome == RoundOutcome.WON ? house : player;
        if (winner.category() != other.category()) {
            return category(winner) + " supera a " + category(other).toLowerCase(Locale.ROOT) + ".";
        }
        for (int i = 0; i < winner.tieBreakers().size(); i++) {
            int high = winner.tieBreakers().get(i);
            int low = other.tieBreakers().get(i);
            if (high == low) continue;
            if (i == 0 && winner.category() != PokerHandCategory.HIGH_CARD) {
                return category(winner) + " de " + name(high) + " sobre " + name(low) + ".";
            }
            return "Desempate: " + symbol(high) + " supera a " + symbol(low) + ".";
        }
        throw new IllegalStateException("A decisive outcome requires different hand values");
    }

    //"Casi": se pierde por el desempate, no por el rango principal de la mano
    static boolean isClose(RoundOutcome outcome, PokerHandValue player, PokerHandValue house) {
        return outcome == RoundOutcome.LOST
                && player.category() == house.category()
                && player.tieBreakers().getFirst().equals(house.tieBreakers().getFirst());
    }

    private static String category(PokerHandValue value) {
        return switch (value.category()) {
            case TRIPS -> "Trío";
            case PAIR -> "Pareja";
            case HIGH_CARD -> "Carta alta";
        };
    }

    private static String name(int rank) {
        return NAMES.get(rank - 2);
    }

    private static String symbol(int rank) {
        return rank <= 10 ? Integer.toString(rank) : String.valueOf("JQKA".charAt(rank - 11));
    }
}
