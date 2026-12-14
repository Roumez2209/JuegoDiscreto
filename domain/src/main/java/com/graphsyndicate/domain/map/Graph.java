package com.graphsyndicate.domain.map;

/** Directed, weighted casino map. Matrix indices follow the declaration order of {@link Vertex}. */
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
     */
    private final int[][] graphMap = {
            {-1, 15, -1, -1, -1, -1},
            {-1, 15, 25, 20, -1,  0},
            {-1, 15, 25, -1, 40,  0},
            {-1, 15, -1, 20, 40,  0},
            {-1, -1, 25, 20, 40, -1},
            {-1,  0,  0,  0, -1, -1}
    };

    /**
     * Checks adjacency in constant time, including free edges and self-loops.
     *
     * @param origin vertex at which the edge starts
     * @param destination vertex at which the edge ends
     * @return whether the matrix contains an edge for the ordered pair
     */
    public boolean existsEdge(Vertex origin, Vertex destination) {
        return graphMap[origin.ordinal()][destination.ordinal()] != NO_EDGE;
    }

    /**
     * Reads the entry cost in constant time.
     *
     * @param origin vertex at which the edge starts
     * @param destination vertex at which the edge ends
     * @return edge cost, or -1 if the vertices are not adjacent in this direction
     */
    public int getEdgeWeight(Vertex origin, Vertex destination) {
        return graphMap[origin.ordinal()][destination.ordinal()];
    }
}