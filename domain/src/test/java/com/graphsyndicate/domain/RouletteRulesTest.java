package com.graphsyndicate.domain;

import com.graphsyndicate.domain.games.roulette.RouletteBet;
import com.graphsyndicate.domain.games.roulette.RouletteBetType;
import com.graphsyndicate.domain.games.roulette.RouletteRules;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RouletteRulesTest {

    private static final long SEED = 42L;

    private final RouletteRules rules =
            new RouletteRules(SEED);

    @Test
    void shouldHave49Bets() {
        assertEquals(49, rules.getAllBets().size());
    }

    @Test
    void shouldNotHaveDuplicateBets() {

        List<RouletteBet> bets = rules.getAllBets();

        assertEquals(49, new HashSet<>(bets).size());
    }

    @Test
    void shouldHaveCorrectNumberOfBetsByType() {

        List<RouletteBet> bets = rules.getAllBets();

        for (RouletteBetType type : RouletteBetType.values()) {

            long count = bets.stream()
                    .filter(bet -> bet.type() == type)
                    .count();

            int expected = switch (type) {
                case NUMBER -> 37;
                case COLOR, PARITY, HALF -> 2;
                case DOZEN, COLUMN -> 3;
            };

            assertEquals(expected, count);
        }
    }

    @Test
    void shouldHaveCorrectCardinalities() {

        for (RouletteBet bet : rules.getAllBets()) {

            int expected = switch (bet.type()) {
                case NUMBER -> 1;
                case COLOR, PARITY, HALF -> 18;
                case DOZEN, COLUMN -> 12;
            };

            assertEquals(expected, bet.cardinality());
        }
    }

    @Test
    void shouldOnlyContainValidNumbers() {

        for (RouletteBet bet : rules.getAllBets()) {
            for (int number : bet.favorableNumbers()) {
                assertTrue(number >= 0 && number <= 36);
            }
        }
    }

    @Test
    void zeroShouldOnlyWinOnNumberZero() {

        for (RouletteBet bet : rules.getAllBets()) {

            boolean expected =
                    bet.type() == RouletteBetType.NUMBER
                            && bet.name().equals("Number 0");

            assertEquals(expected, bet.wins(0));
        }
    }

    @Test
    void shouldHaveCorrectFavorableNumbers() {

        Set<Integer> redNumbers = Set.of(
                1, 3, 5, 7, 9, 12, 14, 16, 18,
                19, 21, 23, 25, 27, 30, 32, 34, 36
        );

        for (RouletteBet bet : rules.getAllBets()) {
            for (int n = 0; n <= 36; n++) {

                boolean expected = switch (bet.type()) {

                    case NUMBER ->
                            bet.name().equals("Number " + n);

                    case COLOR ->
                            n != 0 && (bet.name().equals("Red")
                                    == redNumbers.contains(n));

                    case PARITY ->
                            n != 0 && (bet.name().equals("Even")
                                    == (n % 2 == 0));

                    case DOZEN ->
                            n != 0 && bet.name().equals(
                                    "Dozen " + ((n - 1) / 12 + 1)
                            );

                    case HALF ->
                            n != 0 && (bet.name().equals("Low")
                                    == (n <= 18));

                    case COLUMN ->
                            n != 0 && bet.name().equals(
                                    "Column " + ((n - 1) % 3 + 1)
                            );
                };

                assertEquals(expected, bet.wins(n),
                        bet.name() + " - Result: " + n);
            }
        }
    }

    @Test
    void shouldCalculateAllPayoutsCorrectly() {

        for (RouletteBet bet : rules.getAllBets()) {
            for (int result = 0; result <= 36; result++) {

                int expected = 0;

                if (bet.wins(result)) {
                    expected = switch (bet.type()) {
                        case NUMBER -> 540;
                        case COLOR, PARITY, HALF -> 30;
                        case DOZEN, COLUMN -> 45;
                    };
                }

                assertEquals(
                        expected,
                        rules.calculatePayout(bet, result),
                        bet.name() + " - Result: " + result
                );
            }
        }
    }

    @Test
    void shouldGenerateValidResults() {

        for (int i = 0; i < 1000; i++) {

            int result = rules.spin();

            assertTrue(result >= 0 && result <= 36);
        }
    }

    @Test
    void shouldGenerateReproducibleResults() {

        RouletteRules first = new RouletteRules(SEED);
        RouletteRules second = new RouletteRules(SEED);

        for (int i = 0; i < 100; i++) {
            assertEquals(first.spin(), second.spin());
        }
    }

    @Test
    void shouldRejectInvalidResults() {

        RouletteBet bet = rules.getAllBets().get(0);

        assertThrows(
                IllegalArgumentException.class,
                () -> rules.calculatePayout(bet, -1)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> rules.calculatePayout(bet, 37)
        );
    }
}