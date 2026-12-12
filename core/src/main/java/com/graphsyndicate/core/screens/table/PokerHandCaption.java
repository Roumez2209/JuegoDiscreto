package com.graphsyndicate.core.screens.table;

import com.graphsyndicate.domain.table.RoundView;
import com.graphsyndicate.domain.table.ViewItem;
import com.graphsyndicate.domain.table.ViewKind;
import java.util.ArrayList;

import java.util.List;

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
        return text(view, "showdown.reason", view.message());
    }

    private static String text(RoundView view, String id, String fallback) {
        return view.items().stream().filter(item -> id.equals(item.id()))
                .map(ViewItem::value).findFirst().orElse(fallback);
    }
}