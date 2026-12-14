package com.graphsyndicate.core.screens.table;

import com.graphsyndicate.domain.table.RoundView;
import com.graphsyndicate.domain.table.ViewItem;
import com.graphsyndicate.domain.table.ViewKind;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/** Formats only the three positions selected by the table. Never selects a hand or a winner. */
final class PokerHandCaption {
    static List<String> faces(RoundView view, boolean player) {
        String owner = player ? "player" : "house";
        var faces = new ArrayList<String>();
        for (int index = 0; index < 3; index++) {
            String marker = owner + ".best." + index;
            String id = view.items().stream().filter(item -> marker.equals(item.id()))
                    .map(ViewItem::value).findFirst().orElse("");
            view.items().stream().filter(item -> item.kind() == ViewKind.CARD && id.equals(item.id()))
                    .map(ViewItem::value).filter(PokerCardActor::hasFace).findFirst()
                    .ifPresent(faces::add);
        }
        return List.copyOf(faces);
    }

    static String describe(RoundView view, boolean player) {
        return text(view, (player ? "player" : "house") + ".best.description", "");
    }

    static String reason(RoundView view) {
        String call = closeCall(view);
        int bonus = tripsBonus(view);
        return (call == null ? "" : call + " ") + text(view, "showdown.reason", view.message())
                + (bonus > 0 ? " Bono Trío: +" + bonus + "." : "");
    }

    static int tripsBonus(RoundView view) {
        return Integer.parseInt(text(view, "bonus.trips", "0"));
    }

    static String closeCall(RoundView view) {
        return text(view, "showdown.close", null);
    }

    // Solo ordena la animación: las cartas que la mesa marcó como mejor mano se voltean al final.
    static List<Integer> houseFlipOrder(RoundView view) {
        var decisive = view.items().stream().filter(item -> item.id().startsWith("house.best."))
                .map(ViewItem::value).toList();
        return IntStream.range(0, PokerRoundRenderer.PRIVATE_SLOTS).boxed()
                .sorted(Comparator.comparing((Integer index) -> decisive.contains("house.card." + index)))
                .toList();
    }

    private static String text(RoundView view, String id, String fallback) {
        return view.items().stream().filter(item -> id.equals(item.id()))
                .map(ViewItem::value).findFirst().orElse(fallback);
    }
}