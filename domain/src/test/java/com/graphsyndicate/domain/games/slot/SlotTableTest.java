package com.graphsyndicate.domain.games.slot;

import com.graphsyndicate.domain.table.RoundOutcome;
import com.graphsyndicate.domain.table.ViewItem;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Checks the free spin through the same result and action contract used by the frontend. */
class SlotTableTest {
    /** Uses distinct published triples to verify the complete paytable without counting repeated samples. */
    @Test
    void verifiesAllOrderedTriplesAndRejectsASecondSpin() {
        var outcomes = new HashMap<List<String>, Integer>();
        int spaceSize = 125;
        for (long seed = 0; seed < 4096 && outcomes.size() < spaceSize; seed++) {
            var table = new SlotTable();
            table.start(0, seed);
            var spin = table.view().actions().getFirst().action();
            assertTrue(table.act(spin).accepted());

            var result = table.view();
            var reels = result.items().stream().map(ViewItem::value).toList();
            assertEquals(3, reels.size());
            assertTrue(SlotRules.SYMBOLS.containsAll(reels));
            String first = reels.get(0);
            String second = reels.get(1);
            String third = reels.get(2);
            boolean triple = first.equals(second) && second.equals(third);
            boolean match = first.equals(second) || second.equals(third) || third.equals(first);
            int expected = triple ? 60 : match ? 15 : 0;
            assertEquals(expected, table.payout(), reels.toString());
            assertEquals(match ? RoundOutcome.WON : RoundOutcome.LOST, result.outcome());
            assertTrue(result.actions().isEmpty());
            assertFalse(table.act(spin).accepted());
            assertEquals(result, table.view());
            outcomes.put(reels, table.payout());
        }
        var counts = new HashMap<Integer, Integer>();
        outcomes.values().forEach(payout -> counts.merge(payout, 1, Integer::sum));
        assertEquals(Map.of(0, 60, 15, 60, 60, 5), counts);
    }
}
