package com.graphsyndicate.core.screens.table;

import com.graphsyndicate.domain.table.TableType;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/** Chooses the renderer for a table type, falling back to the generic one. */
public final class RoundRenderers {

    private final Map<TableType, RoundRenderer> specialized = new EnumMap<>(TableType.class);
    private final RoundRenderer fallback;

    public RoundRenderers(RoundRenderer fallback) {
        this.fallback = Objects.requireNonNull(fallback, "fallback");
    }

    /** Registers a specialized renderer for one minigame. */
    public RoundRenderers register(TableType type, RoundRenderer renderer) {
        specialized.put(Objects.requireNonNull(type, "type"), Objects.requireNonNull(renderer, "renderer"));
        return this;
    }

    public RoundRenderer forTable(TableType type) {
        return specialized.getOrDefault(type, fallback);
    }
}
