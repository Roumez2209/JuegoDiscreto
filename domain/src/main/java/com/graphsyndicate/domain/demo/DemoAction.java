package com.graphsyndicate.domain.demo;

import com.graphsyndicate.domain.table.PlayerAction;

/** Sample actions for frontend previews. */
public enum DemoAction implements PlayerAction {
    BET_RED,
    BET_BLACK,
    HIT,
    STAND,
    SPIN,
    ANSWER_TRUE,
    ANSWER_FALSE
}
