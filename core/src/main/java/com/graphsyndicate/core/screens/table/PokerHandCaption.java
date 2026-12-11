package com.graphsyndicate.core.screens.table;

import com.graphsyndicate.domain.table.RoundView;
import com.graphsyndicate.domain.table.ViewItem;
import com.graphsyndicate.domain.table.ViewKind;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Formats only the three positions selected by the table. Never selects a hand or a winner. */
final class PokerHandCaption {
    private static final String RANKS = "23456789TJQKA";
    private static final List<String> NAMES = List.of("doses", "treses", "cuatros", "cincos",
            "seises", "sietes", "ochos", "nueves", "dieces", "jotas", "damas", "reyes", "ases");

    static String describe(RoundView view, boolean player, String category) {
        String owner = player ? "player" : "house";
        var ranks = new ArrayList<String>();
        for (int index = 0; index < 3; index++) {
            String marker = owner + ".best." + index;
            String id = view.items().stream().filter(item -> marker.equals(item.id()))
                    .map(ViewItem::value).findFirst().orElse("");
            view.items().stream().filter(item -> item.kind() == ViewKind.CARD && id.equals(item.id()))
                    .map(ViewItem::value).filter(PokerCardActor::hasFace).findFirst()
                    .map(face -> face.substring(0, face.length() - 1).replace("10", "T")).ifPresent(ranks::add);
        }
        if (ranks.size() != 3) return category;
        ranks.sort(Comparator.comparingInt((String rank) -> RANKS.indexOf(rank)).reversed());
        String middle = ranks.get(1);
        String name = NAMES.get(RANKS.indexOf(middle));
        return switch (category) {
            case "TRIPS" -> "Trío de " + name;
            case "PAIR" -> "Pareja de " + name + " · desempate: "
                    + display(ranks.get(0).equals(middle) ? ranks.get(2) : ranks.get(0));
            case "HIGH_CARD" -> "Carta alta · " + display(String.join(" · ", ranks));
            default -> category;
        };
    }

    private static String display(String ranks) {
        return ranks.replace("T", "10");
    }
}
