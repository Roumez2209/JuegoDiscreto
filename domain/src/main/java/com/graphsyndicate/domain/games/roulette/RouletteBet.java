package com.graphsyndicate.domain.games.roulette;

import java.util.Set;

public record RouletteBet(
        RouletteBetType type,
        String name,
        Set<Integer> favorableNumbers
) {

    public RouletteBet {
        favorableNumbers = Set.copyOf(favorableNumbers);
    }

    public boolean wins(int result) {
        return favorableNumbers.contains(result);
    }

    public int cardinality() {
        return favorableNumbers.size();
    }
}