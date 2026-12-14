package com.graphsyndicate.domain.games.roulette;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import java.util.Random;

/** European roulette with one zero and 36 numbered red or black pockets. */
public class RouletteRules {

    public static final int STAKE = 15;
    public static final int OUTCOMES = 37;

    private static final Set<Integer> RED_NUMBERS = Set.of(
            1, 3, 5, 7, 9, 12, 14, 16, 18,
            19, 21, 23, 25, 27, 30, 32, 34, 36
    );

    private final Random random;

    public RouletteRules(long seed) {
        this.random = new Random(seed);
    }

    public int spin() {
        return random.nextInt(OUTCOMES);
    }

    public List<RouletteBet> getAllBets() {

        List<RouletteBet> bets = new ArrayList<>();

        // Individual numbers
        for (int i = 0; i <= 36; i++) {
            bets.add(new RouletteBet(
                    RouletteBetType.NUMBER,
                    "Number " + i,
                    Set.of(i)
            ));
        }

        // Colors
        Set<Integer> blackNumbers = new HashSet<>();

        for (int i = 1; i <= 36; i++) {
            if (!RED_NUMBERS.contains(i)) {
                blackNumbers.add(i);
            }
        }

        bets.add(new RouletteBet(
                RouletteBetType.COLOR,
                "Red",
                RED_NUMBERS
        ));

        bets.add(new RouletteBet(
                RouletteBetType.COLOR,
                "Black",
                blackNumbers
        ));

        // Parity
        bets.add(new RouletteBet(
                RouletteBetType.PARITY,
                "Even",
                createSequence(2, 36, 2)
        ));

        bets.add(new RouletteBet(
                RouletteBetType.PARITY,
                "Odd",
                createSequence(1, 35, 2)
        ));

        // Dozens
        for (int i = 0; i < 3; i++) {
            bets.add(new RouletteBet(
                    RouletteBetType.DOZEN,
                    "Dozen " + (i + 1),
                    createSequence(
                            i * 12 + 1,
                            (i + 1) * 12,
                            1
                    )
            ));
        }

        // Halves
        bets.add(new RouletteBet(
                RouletteBetType.HALF,
                "Low",
                createSequence(1, 18, 1)
        ));

        bets.add(new RouletteBet(
                RouletteBetType.HALF,
                "High",
                createSequence(19, 36, 1)
        ));

        // Columns
        for (int i = 1; i <= 3; i++) {
            bets.add(new RouletteBet(
                    RouletteBetType.COLUMN,
                    "Column " + i,
                    createSequence(i, 36, 3)
            ));
        }

        return List.copyOf(bets);
    }

    private Set<Integer> createSequence(
            int start,
            int end,
            int step
    ) {
        Set<Integer> numbers = new HashSet<>();

        for (int i = start; i <= end; i += step) {
            numbers.add(i);
        }

        return numbers;
    }

    /**
     * Computes the gross return for a fixed stake. A winning bet covering k of
     * the 37 pockets pays 36 times the stake divided by k, including the stake.
     *
     * @param bet selected wager and its set of winning pockets
     * @param result number drawn by the wheel
     * @return gross payout in tokens
     * @throws IllegalArgumentException if the wheel result is outside 0 through 36
     */
    public int calculatePayout(
            RouletteBet bet,
            int result
    ) {
        if (result < 0 || result >= OUTCOMES) {
            throw new IllegalArgumentException(
                    "Invalid roulette result"
            );
        }

        if (!bet.wins(result)) {
            return 0;
        }

        return 36 * STAKE / bet.cardinality();
    }
}