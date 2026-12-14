package com.graphsyndicate.domain.games.poker;

import com.graphsyndicate.domain.table.RoundOutcome;
import com.graphsyndicate.domain.table.ViewKind;
import org.junit.jupiter.api.Test;
import java.util.List;

import static com.graphsyndicate.domain.games.poker.HoldemAction.Kind.*;
import static org.junit.jupiter.api.Assertions.*;

class HoldemTableTest {
    @Test
    void blindOptionThenCheckDownRevealsThreeOneOneAndKeepsHoleCardsPrivate() {
        var table = passiveTable();
        table.start(25, 41);
        assertEquals("3", value(table, "holdem.pot"));
        assertEquals("1", value(table, "holdem.call"));
        assertFalse(table.act(new HoldemAction(RAISE, 3)).accepted());
        assertTrue(table.act(new HoldemAction(CALL)).accepted());
        assertEquals("Flop", value(table, "holdem.street"));
        assertEquals(3, community(table));
        assertEquals("HIDDEN", value(table, "house.card.0"));
        assertTrue(table.act(new HoldemAction(CHECK)).accepted());
        assertEquals("Turn", value(table, "holdem.street"));
        assertEquals(4, community(table));
        assertTrue(table.act(new HoldemAction(CHECK)).accepted());
        assertEquals(5, community(table));
        assertEquals("River", value(table, "holdem.street"));
        assertTrue(table.act(new HoldemAction(CHECK)).finished());
        assertEquals("Showdown", value(table, "holdem.street"));
        assertEquals(9, table.view().items().stream().filter(i -> i.kind() == ViewKind.CARD)
                .map(i -> i.value()).distinct().count());
        assertEquals(50, table.payout() + Integer.parseInt(value(table, "holdem.rival")));
        assertFalse(table.act(new HoldemAction(CHECK)).accepted());
    }

    @Test
    void raisesAndAllInRespectTheEffectiveStackAndAClosedHandCannotPayAgain() {
        var table = passiveTable();
        table.start(25, 73);
        assertTrue(table.act(new HoldemAction(RAISE, 4)).accepted());
        assertEquals("8", value(table, "holdem.pot"));
        assertFalse(table.act(new HoldemAction(BET, 1)).accepted());
        assertTrue(table.act(new HoldemAction(BET, 2)).accepted());
        assertTrue(table.act(new HoldemAction(ALL_IN)).finished());
        assertEquals(50, table.payout() + Integer.parseInt(value(table, "holdem.rival")));
        assertTrue(List.of(0, 25, 50).contains(table.payout()));
    }

    @Test
    void foldReturnsUnmatchedBlindWithoutRevealingRival() {
        var table = new HoldemTable();
        table.start(25, 9);
        assertTrue(table.act(new HoldemAction(FOLD)).finished());
        assertEquals(RoundOutcome.FOLD, table.view().outcome());
        assertEquals(24, table.payout());
        assertEquals("HIDDEN", value(table, "house.card.0"));
    }

    @Test
    void rivalIsReproducibleAndCompletesAHandAcrossSeeds() {
        for (int seed = 0; seed < 12; seed++) {
            var left = new HoldemTable();
            var right = new HoldemTable();
            left.playerOnButton(seed % 2 == 0);
            right.playerOnButton(seed % 2 == 0);
            left.start(25, seed);
            right.start(25, seed);
            int actions = 0;
            while (!left.isFinished()) {
                assertEquals(left.view(), right.view());
                var action = left.view().actions().getFirst().action();
                assertEquals(left.act(action), right.act(action));
                assertTrue(++actions < 20);
            }
            assertEquals(left.view(), right.view());
            assertEquals(50, left.payout() + Integer.parseInt(value(left, "holdem.rival")));
        }
    }

    private HoldemTable passiveTable() {
        return new HoldemTable(new HoldemOpponent() {
            @Override HoldemAction choose(Context context, List<HoldemAction> options) {
                return options.getFirst();
            }
        });
    }

    private long community(HoldemTable table) {
        return table.view().items().stream().filter(i -> i.id().startsWith("community.card.")).count();
    }

    private String value(HoldemTable table, String id) {
        return table.view().items().stream().filter(i -> i.id().equals(id)).findFirst().orElseThrow().value();
    }
}
