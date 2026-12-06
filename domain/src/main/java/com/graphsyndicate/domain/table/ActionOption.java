package com.graphsyndicate.domain.table;

import java.util.Objects;

/** A display label and the immutable action to send back to the session. */
public record ActionOption(PlayerAction action, String label) {
    public ActionOption {
        Objects.requireNonNull(action, "action");
        Objects.requireNonNull(label, "label");
    }
}
