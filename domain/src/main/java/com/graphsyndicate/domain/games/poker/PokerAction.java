package com.graphsyndicate.domain.games.poker;

import com.graphsyndicate.domain.table.PlayerAction;

public enum PokerAction implements PlayerAction{
    CONTINUE ("The player continues"),
    FOLD ("The player folds") ;

    private final String actionName;

    PokerAction(String actionName) {
        this.actionName = actionName;
    }

    public String actionName() {
        return actionName;
    }
}
