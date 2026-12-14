package com.graphsyndicate.domain;

import com.graphsyndicate.domain.games.poker.PokerAction;
import com.graphsyndicate.domain.games.poker.PokerCard;
import com.graphsyndicate.domain.games.poker.PokerHandEvaluator;
import com.graphsyndicate.domain.games.poker.PokerHandValue;
import com.graphsyndicate.domain.games.poker.Rank;
import com.graphsyndicate.domain.games.poker.Suit;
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

    // La semilla 33 deja K/6/6 como mejor mano de ambos lados.
    @Test void showdownPublishesElevenCardsAndBothBestCombinations() {
        var table = new PokerTable();
        table.start(25, 33);
        assertTrue(table.act(PokerAction.CONTINUE).accepted());
        var view = table.view();
        assertEquals(RoundOutcome.DRAW, view.outcome());
        assertEquals(25, table.payout());
        var cards = view.items().stream().filter(item -> item.kind() == ViewKind.CARD)
                .collect(Collectors.toMap(ViewItem::id, ViewItem::value));
        assertEquals(11, cards.size());
        assertEquals(11, new HashSet<>(cards.values()).size());
        for (String zone : Set.of("house", "player", "community")) {
            for (int i = 0; i < (zone.equals("community") ? 3 : 4); i++) {
                assertTrue(value(view, zone + ".card." + i).matches("(10|[2-9JQKA])[SHDC]"));
            }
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

    @Test void tripsBonusAddsTwentyFiveOnAnyShowdown() {
        int bonuses = 0;
        for (long seed = 0; seed < 400; seed++) {
            var table = new PokerTable();
            table.start(25, seed);
            table.act(PokerAction.CONTINUE);
            var view = table.view();
            int base = switch (view.outcome()) {
                case WON -> 50;
                case DRAW -> 25;
                default -> 0;
            };
            var bonus = item(view, "bonus.trips");
            if (value(view, "player.best.category").equals("TRIPS")) {
                assertEquals(new ViewItem("bonus.trips", "Bono Trío", "25", ViewKind.NUMBER), bonus.orElseThrow());
                assertEquals(base + 25, table.payout());
                bonuses++;
            } else {
                assertTrue(bonus.isEmpty());
                assertEquals(base, table.payout());
            }
        }
        assertTrue(bonuses > 0);
    }

    @Test void foldNeverPaysTheTripsBonus() {
        for (long seed = 0; seed < 5000; seed++) {
            var table = new PokerTable();
            table.start(25, seed);
            var view = table.view();
            var ranks = java.util.stream.Stream.of("player.card.0", "player.card.1", "community.card.0", "community.card.1")
                    .map(id -> value(view, id).replaceAll(".$", "")).toList();
            if (ranks.stream().noneMatch(rank -> java.util.Collections.frequency(ranks, rank) >= 3)) continue;
            table.act(PokerAction.FOLD);
            assertEquals(10, table.payout());
            assertTrue(item(table.view(), "bonus.trips").isEmpty());
            assertTrue(item(table.view(), "showdown.close").isEmpty());
            return;
        }
        org.junit.jupiter.api.Assertions.fail("No hay semilla con trío inicial");
    }

    @Test void closeLossIsPublishedOnlyForSameCategory() {
        int close = 0;
        int clear = 0;
        for (long seed = 0; seed < 400; seed++) {
            var table = new PokerTable();
            table.start(25, seed);
            table.act(PokerAction.CONTINUE);
            var view = table.view();
            var player = markedValue(view, "player");
            var house = markedValue(view, "house");
            boolean lostSameCategory = view.outcome() == RoundOutcome.LOST && player.category() == house.category();
            var published = item(view, "showdown.close");
            if (lostSameCategory && player.tieBreakers().getFirst().equals(house.tieBreakers().getFirst())) {
                assertEquals(new ViewItem("showdown.close", "Casi", "¡Casi!", ViewKind.TEXT), published.orElseThrow());
                close++;
            } else {
                assertTrue(published.isEmpty(), "seed " + seed);
                if (lostSameCategory) clear++;
            }
        }
        assertTrue(close > 0 && clear > 0);
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({
            "5,CONTINUE,WON,50",    // Pareja de cuatros contra carta alta K/9/7.
            "13,CONTINUE,WON,75",   // Trío de doses: victoria más Bono Trío.
            "33,CONTINUE,DRAW,25",  // K/6/6 empata con K/6/6.
            "0,CONTINUE,LOST,0",    // K/Q/7 pierde contra pareja de damas.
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
            var expectedPlayer = switch ((int) seed) {
                case 5 -> Set.of("4D", "AC", "4C");
                case 13 -> Set.of("2D", "2H", "2C");
                case 33 -> Set.of("KS", "6H", "6C");
                default -> Set.of("7S", "KD", "QC");
            };
            var expectedHouse = switch ((int) seed) {
                case 5 -> Set.of("9S", "7C", "KS");
                case 13 -> Set.of("5C", "5H", "KC");
                case 33 -> Set.of("KC", "6H", "6C");
                default -> Set.of("AH", "QD", "QC");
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
        return item(view, id).orElseThrow().value();
    }

    private static java.util.Optional<ViewItem> item(RoundView view, String id) {
        return view.items().stream().filter(item -> item.id().equals(id)).findFirst();
    }

    // Reevalúa las tres cartas marcadas sin depender de lo que la mesa dice de ellas.
    private static PokerHandValue markedValue(RoundView view, String owner) {
        return PokerHandEvaluator.evaluateThree(markedFaces(view, owner).stream().map(face -> {
            String rank = face.substring(0, face.length() - 1);
            int number = switch (rank) {
                case "J" -> 11;
                case "Q" -> 12;
                case "K" -> 13;
                case "A" -> 14;
                default -> Integer.parseInt(rank);
            };
            var suit = Suit.values()[java.util.Arrays.stream(Suit.values()).map(s -> s.name().charAt(0)).toList()
                    .indexOf(face.charAt(face.length() - 1))];
            return new PokerCard(Rank.values()[number - 2], suit);
        }).toList());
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
