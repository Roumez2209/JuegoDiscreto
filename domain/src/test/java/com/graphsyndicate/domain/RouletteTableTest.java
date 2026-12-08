package com.graphsyndicate.domain;

import com.graphsyndicate.domain.games.roulette.*;
import com.graphsyndicate.domain.table.*;

import org.junit.jupiter.api.Test;

import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RouletteTableTest {

    @Test
    void shouldStartRound() {

        RouletteTable table = new RouletteTable();

        table.start(15, 42L);

        assertEquals(TableType.ROULETTE, table.type());
        assertFalse(table.isFinished());
        assertEquals(RoundOutcome.PENDING, table.view().outcome());
        assertEquals(49, table.view().actions().size());
    }

    @Test
    void shouldFinishWithWinningBet() {

        long seed = 42L;

        RouletteTable table = new RouletteTable();
        table.start(15, seed);

        int winningNumber = new Random(seed).nextInt(37);

        RouletteBet bet = table.view().actions()
                .stream()
                .map(option -> ((RouletteAction) option.action()).getBet())
                .filter(b -> b.name().equals("Number " + winningNumber))
                .findFirst()
                .orElseThrow();

        TurnResult result = table.act(new RouletteAction(bet));

        assertTrue(result.accepted());
        assertTrue(result.finished());
        assertTrue(table.isFinished());
        assertEquals(540, table.payout());
        assertEquals(RoundOutcome.WON, table.view().outcome());
        assertTrue(table.view().actions().isEmpty());
    }

    @Test
    void shouldFinishWithLosingBet() {

        long seed = 42L;

        RouletteTable table = new RouletteTable();
        table.start(15, seed);

        int winningNumber = new Random(seed).nextInt(37);
        int losingNumber = (winningNumber + 1) % 37;

        RouletteBet bet = new RouletteBet(
                RouletteBetType.NUMBER,
                "Number " + losingNumber,
                Set.of(losingNumber)
        );

        TurnResult result = table.act(new RouletteAction(bet));

        assertTrue(result.accepted());
        assertTrue(table.isFinished());
        assertEquals(0, table.payout());
        assertEquals(RoundOutcome.LOST, table.view().outcome());
    }

    @Test
    void shouldRejectInvalidBet() {

        RouletteTable table = new RouletteTable();
        table.start(15, 42L);

        RouletteBet invalidBet = new RouletteBet(
                RouletteBetType.NUMBER,
                "Number 37",
                Set.of(37)
        );

        TurnResult result = table.act(
                new RouletteAction(invalidBet)
        );

        assertFalse(result.accepted());
        assertFalse(table.isFinished());
        assertEquals(49, table.view().actions().size());
    }

    @Test
    void shouldRejectInvalidStake() {

        RouletteTable table = new RouletteTable();

        assertThrows(
                IllegalArgumentException.class,
                () -> table.start(14, 42L)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> table.start(16, 42L)
        );
    }

    @Test
    void shouldRejectSecondAction() {

        RouletteTable table = new RouletteTable();
        table.start(15, 42L);

        PlayerAction action = table.view().actions()
                .get(0).action();

        assertTrue(table.act(action).accepted());

        int payout = table.payout();

        assertFalse(table.act(action).accepted());
        assertEquals(payout, table.payout());
    }

    @Test
    void shouldGenerateReproducibleRounds() {

        RouletteTable first = new RouletteTable();
        RouletteTable second = new RouletteTable();

        first.start(15, 42L);
        second.start(15, 42L);

        PlayerAction action = first.view().actions()
                .get(0).action();

        first.act(action);
        second.act(action);

        assertEquals(first.payout(), second.payout());
        assertEquals(first.view(), second.view());
    }

    @Test
    void shouldProcessAll49BetsAnd37Results() {

        long[] seeds = new long[37];
        boolean[] found = new boolean[37];

        int remaining = 37;

        for (long seed = 0; remaining > 0; seed++) {

            int number = new Random(seed).nextInt(37);

            if (!found[number]) {
                found[number] = true;
                seeds[number] = seed;
                remaining--;
            }
        }

        RouletteRules rules = new RouletteRules(42L);

        for (RouletteBet bet : rules.getAllBets()) {
            for (int number = 0; number < 37; number++) {

                RouletteTable table = new RouletteTable();
                table.start(15, seeds[number]);

                TurnResult result = table.act(
                        new RouletteAction(bet)
                );

                assertTrue(result.accepted());
                assertTrue(table.isFinished());

                int expected = bet.wins(number)
                        ? switch (bet.type()) {
                    case NUMBER -> 540;
                    case COLOR, PARITY, HALF -> 30;
                    case DOZEN, COLUMN -> 45;
                }
                        : 0;

                assertEquals(expected, table.payout());
            }
        }
    }
}