package com.graphsyndicate.domain.table;

import java.util.Objects;

public record ViewItem(String id, String label, String value, ViewKind kind) {
    public ViewItem {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(label, "label");
        Objects.requireNonNull(value, "value");
        Objects.requireNonNull(kind, "kind");
    }
}
