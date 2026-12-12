package com.graphsyndicate.domain;

import com.graphsyndicate.domain.games.poker.PokerAction;
import com.graphsyndicate.domain.games.poker.PokerTable;
import com.graphsyndicate.domain.table.RoundOutcome;
import com.graphsyndicate.domain.table.RoundView;
import com.graphsyndicate.domain.table.TableType;
import com.graphsyndicate.domain.table.ViewItem;
import com.graphsyndicate.domain.table.ViewKind;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PokerTableTest {
    @Test void foldPaysTenAndKeepsHouseCardsCovered() {
        var table = new PokerTable();
        assertThrows(IllegalArgumentException.class, () -> table.start(15, 42));
        table.start(25, 42);
        assertEquals(RoundOutcome.PENDING, table.view().outcome());
        assertTrue(table.act(PokerAction.FOLD).accepted());
        var view = table.view();
        assertEquals(RoundOutcome.FOLD, view.outcome());
        assertEquals(10, table.payout());
        for (int i = 0; i < 2; i++) {
            assertEquals("HIDDEN", value(view, "house.card." + i));
            assertNotEquals("HIDDEN", value(view, "community.card." + i));
        }
        assertTrue(view.items().stream().noneMatch(item -> item.id().contains(".best.")));
        assertClosed(table, view);
    }

    // Seed 42 shares A/K/10 as the best three ranks on both sides.
    @Test void showdownPublishesNineCardsAndBothBestCombinations() {
        var table = new PokerTable();
        table.start(25, 42);
        assertTrue(table.act(PokerAction.CONTINUE).accepted());
        var view = table.view();
        assertEquals(RoundOutcome.DRAW, view.outcome());
        assertEquals(25, table.payout());
        var cards = view.items().stream().filter(item -> item.kind() == ViewKind.CARD)
                .collect(Collectors.toMap(ViewItem::id, ViewItem::value));
        assertEquals(9, cards.size());
        assertEquals(9, new HashSet<>(cards.values()).size());
        for (String zone : Set.of("house", "player", "community")) {
            for (int i = 0; i < 3; i++) assertTrue(value(view, zone + ".card." + i).matches("(10|[2-9JQKA])[SHDC]"));
        }
        for (String owner : Set.of("player", "house")) {
            assertTrue(Set.of("TRIPS", "PAIR", "HIGH_CARD").contains(value(view, owner + ".best.category")));
            Set<String> selected = new HashSet<>();
            for (int i = 0; i < 3; i++) {
                String id = value(view, owner + ".best." + i);
                assertTrue(cards.containsKey(id));
                assertTrue(id.startsWith(owner + ".card.") || id.startsWith("community.card."));
                assertTrue(selected.add(id));
            }
        }
        assertClosed(table, view);
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({
            "3,CONTINUE,WON,50",    // Pair of sixes with an ace beats fours with a king.
            "42,CONTINUE,DRAW,25",  // A/K/10 ties A/K/10.
            "0,CONTINUE,LOST,0",    // K/7/6 loses to A/K/Q.
            "42,FOLD,FOLD,10"
    })
    void sessionSettlesEachDealOnce(long seed, PokerAction action, RoundOutcome outcome, int payout) {
        var demo = new com.graphsyndicate.domain.demo.DemoTableFactory();
        var session = new GameSession(new com.graphsyndicate.domain.map.Graph(),
                type -> type == TableType.POKER ? new PokerTable() : demo.create(type), () -> seed);
        session.moveTo(com.graphsyndicate.domain.map.Vertex.ROULETTE);
        session.startRound();
        session.playAction(com.graphsyndicate.domain.demo.DemoAction.BET_RED);
        int before = session.getState().tokens();
        session.moveTo(com.graphsyndicate.domain.map.Vertex.POKER);
        session.startRound();
        assertEquals(before - 25, session.getState().tokens());
        var result = session.playAction(action);
        assertEquals(outcome, result.round().outcome());
        assertEquals(payout, result.paidOut());
        assertEquals(before - 25 + payout, session.getState().tokens());
        if (action == PokerAction.CONTINUE) {
            var expectedPlayer = switch (outcome) {
                case WON -> Set.of("6H", "6S", "AD");
                case LOST -> Set.of("KD", "7S", "6C");
                default -> Set.of("AS", "KS", "10D");
            };
            var expectedHouse = switch (outcome) {
                case WON -> Set.of("4C", "4S", "KC");
                case LOST -> Set.of("AH", "KD", "QD");
                default -> expectedPlayer;
            };
            assertEquals(expectedPlayer, markedFaces(result.round(), "player"));
            assertEquals(expectedHouse, markedFaces(result.round(), "house"));
        }
        var settled = session.getState();
        assertFalse(session.playAction(action).accepted());
        assertEquals(settled, session.getState());
        var repeated = new PokerTable();
        repeated.start(25, seed);
        repeated.act(action);
        assertEquals(result.round(), repeated.view());
    }

    private static Set<String> markedFaces(RoundView view, String owner) {
        Set<String> faces = new HashSet<>();
        for (int i = 0; i < 3; i++) faces.add(value(view, value(view, owner + ".best." + i)));
        return faces;
    }

    private static String value(RoundView view, String id) {
        return view.items().stream().filter(item -> item.id().equals(id)).findFirst().orElseThrow().value();
    }

    private static void assertClosed(PokerTable table, RoundView finalView) {
        assertTrue(finalView.finished());
        assertTrue(finalView.actions().isEmpty());
        int payout = table.payout();
        for (PokerAction action : PokerAction.values()) {
            assertFalse(table.act(action).accepted());
            assertEquals(finalView, table.view());
            assertEquals(payout, table.payout());
        }
    }
}
