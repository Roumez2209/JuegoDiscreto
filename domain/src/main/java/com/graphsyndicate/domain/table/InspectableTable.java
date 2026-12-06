package com.graphsyndicate.domain.table;

/** A table that supplies the public data needed to render its round. */
public interface InspectableTable extends Table {
    /**
     * Returns a snapshot for a started round. The view contains only player-visible data
     * and immutable actions. Its type and finished flag agree with the table.
     */
    RoundView view();
}
