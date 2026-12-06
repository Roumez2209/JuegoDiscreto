package com.graphsyndicate.domain.table;

import java.util.List;
import java.util.Objects;

/** Immutable snapshot of the information that the player can see. */
public record RoundView(TableType table, String title, String message, boolean finished,
                        RoundOutcome outcome, List<ViewItem> items, List<ActionOption> actions) {
    public RoundView {
        Objects.requireNonNull(table, "table");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(message, "message");
        Objects.requireNonNull(outcome, "outcome");
        items = List.copyOf(items);
        actions = List.copyOf(actions);
    }
}
