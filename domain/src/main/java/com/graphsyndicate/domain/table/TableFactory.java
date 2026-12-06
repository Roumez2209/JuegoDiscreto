package com.graphsyndicate.domain.table;

@FunctionalInterface
public interface TableFactory {
    /** Creates a fresh table for one round, or returns null if the type is unavailable. */
    InspectableTable create(TableType type);
}
