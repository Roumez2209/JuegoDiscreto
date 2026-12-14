package com.graphsyndicate.domain.games.poker;

import java.util.List;

/** Receives only the rival's cards and the public state of the hand. */
class HoldemOpponent {
    record Context(List<PokerCard> hole, List<PokerCard> board, int pot, int toCall,
                   int stack, List<String> history) {
        Context {
            hole = List.copyOf(hole);
            board = List.copyOf(board);
            history = List.copyOf(history);
        }
    }

    void start(long seed) { }

    HoldemAction choose(Context context, List<HoldemAction> options) {
        return options.getFirst();
    }
}
