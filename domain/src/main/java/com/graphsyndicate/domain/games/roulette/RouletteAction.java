package com.graphsyndicate.domain.games.roulette;
import java.util.Objects;
import com.graphsyndicate.domain.table.PlayerAction;

public class RouletteAction implements PlayerAction {
    private final RouletteBet bet;

    public RouletteAction(RouletteBet bet) {
        this.bet = Objects.requireNonNull(bet);
    }

    public RouletteBet getBet() {
        return bet;
    }
}
