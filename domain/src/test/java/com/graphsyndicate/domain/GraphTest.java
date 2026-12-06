package com.graphsyndicate.domain;

import com.graphsyndicate.domain.map.Graph;
import com.graphsyndicate.domain.map.Vertex;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GraphTest {
    private final Graph graph = new Graph();

    @Test
    void shouldFindEdgeFromStartToRoulette() {
        assertTrue(graph.existsEdge(Vertex.START, Vertex.ROULETTE));
    }

    @Test
    void shouldFindEdgeFromRouletteToPoker(){
        assertTrue(graph.existsEdge(Vertex.ROULETTE, Vertex.POKER));
    }

    @Test
    void shouldFindEdgeFromPokerToBlackJack(){
        assertFalse(graph.existsEdge(Vertex.POKER, Vertex.BLACKJACK));
    }
    @Test
    void weightBetweenStartToRoulette(){
        int weight = graph.getEdgeWeight(Vertex.START, Vertex.ROULETTE);
        assertEquals (15,weight)  ;
    }
    @Test
    void weightBetweenSlotToPoker(){
        int weight = graph.getEdgeWeight(Vertex.SLOT, Vertex.POKER);
        assertEquals (0,weight)  ;
    }
    @Test
    void weightBetweenPokerToBlackJack(){
        int weight = graph.getEdgeWeight(Vertex.POKER, Vertex.BLACKJACK);
        assertEquals (-1,weight)  ;
    }


}