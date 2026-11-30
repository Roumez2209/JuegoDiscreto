package com.graphsyndicate.domain;

public enum TableType { //enum represents a set of defined constants
    POKER("Mesa de Poker"),
    ROULETTE("Mesa de Ruleta") ,
    BLACKJACK("Mesa de BlackJack") ,
    SLOT("Mesa de tragaperras");

    private final String displayName;      //Gives the name of the table depends of the choice

    TableType(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}