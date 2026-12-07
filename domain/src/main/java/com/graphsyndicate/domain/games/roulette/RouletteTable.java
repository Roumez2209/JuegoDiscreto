package com.graphsyndicate.domain.games.roulette;

import com.graphsyndicate.domain.table.*;
import java.util.List;

public class RouletteTable implements InspectableTable {

    private boolean started = false;
    private int result = -1;
    private RouletteBet bet;
    private RouletteRules rules;

    @Override
    public TableType type() {
        return TableType.ROULETTE;
    }

    @Override
    public void start(int stake, long seed) {

        if (started) {
            throw new IllegalStateException(
                    "The round has already started"
            );
        }

        if (stake != RouletteRules.STAKE) {
            throw new IllegalArgumentException(
                    "Invalid roulette stake"
            );
        }

        rules = new RouletteRules(seed);
        result = -1;
        bet = null;
        started = true;
    }

    @Override
    public boolean isFinished() {
        return result != -1;
    }

    @Override
    public int payout() {

        if (!isFinished()) {
            throw new IllegalStateException(
                    "The round has not finished"
            );
        }

        return rules.calculatePayout(bet, result);
    }

    @Override
    public TurnResult act(PlayerAction action) {

        if (!started) {
            return new TurnResult(
                    false,
                    false,
                    "The round has not started"
            );
        }

        if (isFinished()) {
            return new TurnResult(
                    false,
                    true,
                    "The round has already finished"
            );
        }

        if (!(action instanceof RouletteAction rouletteAction)) {
            return new TurnResult(
                    false,
                    false,
                    "Invalid roulette action"
            );
        }

        RouletteBet selectedBet = rouletteAction.getBet();

        if (!rules.getAllBets().contains(selectedBet)) {
            return new TurnResult(
                    false,
                    false,
                    "Invalid roulette bet"
            );
        }

        bet = selectedBet;
        result = rules.spin();

        String message = bet.wins(result)
                ? "You won!"
                : "You lost!";

        return new TurnResult(
                true,
                true,
                message
        );
    }

    @Override
    public RoundView view() {

        if (!started) {
            throw new IllegalStateException(
                    "The round has not started"
            );
        }

        if (!isFinished()) {

            List<ActionOption> actions = rules.getAllBets()
                    .stream()
                    .map(availableBet -> new ActionOption(
                            new RouletteAction(availableBet),
                            availableBet.name()
                    ))
                    .toList();

            List<ViewItem> items = List.of(
                    new ViewItem(
                            "stake",
                            "Entry cost",
                            String.valueOf(RouletteRules.STAKE),
                            ViewKind.NUMBER
                    )
            );

            return new RoundView(
                    type(),
                    "Roulette",
                    "Choose your bet",
                    false,
                    RoundOutcome.PENDING,
                    items,
                    actions
            );
        }

        boolean won = bet.wins(result);

        List<ViewItem> items = List.of(
                new ViewItem(
                        "bet",
                        "Selected bet",
                        bet.name(),
                        ViewKind.TEXT
                ),
                new ViewItem(
                        "result",
                        "Winning number",
                        String.valueOf(result),
                        ViewKind.NUMBER
                ),
                new ViewItem(
                        "payout",
                        "Gross reward",
                        String.valueOf(payout()),
                        ViewKind.NUMBER
                )
        );

        return new RoundView(
                type(),
                "Roulette",
                won ? "You won!" : "You lost!",
                true,
                won ? RoundOutcome.WON : RoundOutcome.LOST,
                items,
                List.of()
        );
    }
}