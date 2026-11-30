package com.graphsyndicate.domain;

public interface Table {

    TableType type();

    void start(int stake, long seed);

    boolean isFinished();

    int payout();
    TurnResult act(PlayerAction action);


}
