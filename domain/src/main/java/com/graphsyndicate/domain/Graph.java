package com.graphsyndicate.domain;

public class Graph {

    // -1 means that no edge exists between two vertices.
    private static final int NO_EDGE = -1;

    /*
     * Weighted adjacency matrix.
     *
     * Vertex order:
     * 0 = START
     * 1 = ROULETTE
     * 2 = POKER
     * 3 = BLACKJACK
     * 4 = ORACLE
     * 5 = SLOT
     *
     *                START  ROULETTE  POKER  BLACKJACK  ORACLE  SLOT
     * START       [  -1,      15,     -1,        -1,     -1,   -1 ]
     * ROULETTE    [  -1,      15,     25,        20,     -1,    0 ]
     * POKER       [  -1,      15,     25,        -1,     40,    0 ]
     * BLACKJACK   [  -1,      15,     -1,        20,     40,    0 ]
     * ORACLE      [  -1,      -1,     25,        20,     40,   -1 ]
     * SLOT        [  -1,       0,      0,         0,     -1,   -1 ]
     *
     * -1 = No edge exists between the vertices.
     *  0 = An edge exists with zero cost.
     * >0 = An edge exists with the specified cost.
     *
     * A weight of 0 represents a valid edge with no cost.
     */
    private final int[][] graphMap = {
            {-1, 15, -1, -1, -1, -1},
            {-1, 15, 25, 20, -1,  0},
            {-1, 15, 25, -1, 40,  0},
            {-1, 15, -1, 20, 40,  0},
            {-1, -1, 25, 20, 40, -1},
            {-1,  0,  0,  0, -1, -1}
    };

    public boolean existsEdge(Vertex origin, Vertex destination) {
        return graphMap[origin.ordinal()][destination.ordinal()] != NO_EDGE;
    }

    public int getEdgeWeight(Vertex origin, Vertex destination) {
        return graphMap[origin.ordinal()][destination.ordinal()];
    }
}