package com.graphsyndicate.domain.table;

public interface Table {

    TableType type();

    /** Opens a round with the entry already paid by the session. */
    void start(int stake, long seed);

    boolean isFinished();

    /** Returns the gross reward for a finished round. */
    int payout();

    /** Rejected actions leave table state unchanged. */
    TurnResult act(PlayerAction action);


}
