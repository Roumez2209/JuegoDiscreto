package com.graphsyndicate.domain.table;

public enum TableType { //enum represents a set of defined constants
    POKER("Mesa de Poker"),
    ROULETTE("Mesa de Ruleta") ,
    BLACKJACK("Mesa de BlackJack") ,
    SLOT("Mesa de tragaperras"),
    ORACLE("El Oráculo") ;

    private final String displayName;      //Gives the name of the table depends of the choice

    TableType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}