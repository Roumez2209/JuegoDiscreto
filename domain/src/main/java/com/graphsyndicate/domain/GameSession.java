package com.graphsyndicate.domain;

import java.util.EnumSet;

public class GameSession {

    private final Graph graph;
    private final Player player;
    private Vertex currentVertex;
    private final EnumSet<Vertex> playedTables; //Like an ArrayList of enums duo=plicates are not allowes
    private Vertex bonusOrigin; //Before going to the bonus we need to keep the vertex where we have to return
    private int winStreak;

    //CONSTRUCTOR
    public GameSession(Graph graph) {
        this.graph = java.util.Objects.requireNonNull(graph, "Graph cannot be null");
        this.player = new Player();
        this.currentVertex = Vertex.START;
        this.playedTables = EnumSet.noneOf(Vertex.class);
        this.bonusOrigin = null;
        this.winStreak = 0; //New round = streak 0
    }

    //GETTERS
    public Vertex getCurrentVertex() {
        return currentVertex;
    }

    public int getTokens() {
        return player.getTokens();
    }

    public String getPlayerName() {
        return player.getName();
    }

    public EnumSet<Vertex> getPlayedTables() {
        //Returns a Copy because an EnumSet is mutable so in that way we avoid that other class edit it
        return EnumSet.copyOf(playedTables);
    }

    public Vertex getBonusOrigin() {
        return bonusOrigin;
    }

    public int getWinStreak() {
        return winStreak;
    }

    //METHODS



    public boolean canMoveTo(Vertex destiny) {
        if (destiny == Vertex.SLOT) {
            return false;
            //no voluntary move to Slot
        }
        // Check whether the edge exists.
        if (!graph.existsEdge(currentVertex, destiny)) {
            return false;
        }
        // Check whether the player can afford the movement.
        int amount = graph.getEdgeWeight(currentVertex, destiny);
        return player.canAfford(amount);
    }

    public void moveTo(Vertex destiny){
        if (!canMoveTo(destiny)) {
            return;
        }
        int cost = graph.getEdgeWeight(currentVertex, destiny);
        player.spendTokens(cost);
        currentVertex = destiny;
    }


    public GameState getState() {
        return new GameState(
                currentVertex,
                player.getTokens(),
                playedTables,
                bonusOrigin,
                winStreak
        );
    }
}