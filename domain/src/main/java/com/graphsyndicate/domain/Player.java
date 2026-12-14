package com.graphsyndicate.domain;

public class Player {
    private static final String PLAYER_NAME = "Tralalerito Fiu Fiu";
    private static final int INITIAL_TOKENS = 50;

    private final String name;
    private int tokens;

    /*Empty Contstructor because when we instantiate a new player, as we only have one
    * defined player and a defined quantity of tokens when we start we dont need to
    * write any different thing*/
    public Player() {
        this(INITIAL_TOKENS);
    }

    Player(int initialTokens) {
        if (initialTokens < 0) throw new IllegalArgumentException("Initial tokens cannot be negative");
        this.name = PLAYER_NAME;
        this.tokens = initialTokens;
    }

    public String getName() {
        return name;
    }

    public int getTokens() {
        return tokens;
    }

    //Methods to work with the tokens

    public boolean canAfford(int amount){
        if(amount >= 0 ) {
            return (getTokens() - amount) >= 0;
        }else{
            throw new IllegalArgumentException("\"Amount cannot be negative\"");
        }
    }

    void spendTokens(int amount){
        if(canAfford(amount)){
            tokens = getTokens()-amount;
        }else {
            throw new IllegalStateException("Insufficient tokens");
        }
    }

    void addTokens(int amount){
        if(amount >= 0){
            tokens = Math.addExact(tokens, amount);
        }else{
            throw new IllegalArgumentException("\"Amount cannot be negative\"");
        }
    }
}
