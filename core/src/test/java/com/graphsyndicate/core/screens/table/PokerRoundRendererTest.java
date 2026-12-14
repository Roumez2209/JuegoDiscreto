package com.graphsyndicate.core.screens.table;

import com.graphsyndicate.domain.table.RoundOutcome;
import com.graphsyndicate.domain.table.RoundView;
import com.graphsyndicate.domain.table.TableType;
import com.graphsyndicate.domain.table.ViewItem;
import com.graphsyndicate.domain.table.ViewKind;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PokerRoundRendererTest {
    @Test void showsThePublishedDescriptionAndReason() {
        var view = new RoundView(TableType.POKER, "", "", true, RoundOutcome.WON, List.of(
                new ViewItem("player.best.description", "", "Pareja de nueves · desempate: A", ViewKind.TEXT),
                new ViewItem("showdown.reason", "", "Desempate: A supera a 7.", ViewKind.TEXT)), List.of());
        assertEquals("Pareja de nueves · desempate: A", PokerHandCaption.describe(view, true));
        assertEquals("Desempate: A supera a 7.", PokerHandCaption.reason(view));
    }

    @Test void reservesFourPrivateAndThreeCommunityPositions() {
        assertEquals(4, PokerRoundRenderer.slotsFor("house"));
        assertEquals(4, PokerRoundRenderer.slotsFor("player"));
        assertEquals(3, PokerRoundRenderer.slotsFor("community"));
    }

    @Test void flipsTheDecisiveHouseCardsLast() {
        var view = new RoundView(TableType.POKER, "", "", true, RoundOutcome.LOST, List.of(
                new ViewItem("house.best.0", "", "house.card.1", ViewKind.TEXT),
                new ViewItem("house.best.1", "", "community.card.0", ViewKind.TEXT),
                new ViewItem("house.best.2", "", "house.card.3", ViewKind.TEXT)), List.of());
        assertEquals(List.of(0, 2, 1, 3), PokerHandCaption.houseFlipOrder(view));
    }

    @Test void onlyRepeatsTheBonusAndCloseCallThatTheTablePublishes() {
        var reason = new ViewItem("showdown.reason", "", "Desempate: A supera a 9.", ViewKind.TEXT);
        var plain = new RoundView(TableType.POKER, "", "", true, RoundOutcome.LOST, List.of(reason), List.of());
        assertEquals(0, PokerHandCaption.tripsBonus(plain));
        assertNull(PokerHandCaption.closeCall(plain));
        assertEquals("Desempate: A supera a 9.", PokerHandCaption.reason(plain));
        var both = new RoundView(TableType.POKER, "", "", true, RoundOutcome.LOST, List.of(reason,
                new ViewItem("bonus.trips", "Bono Trío", "25", ViewKind.NUMBER),
                new ViewItem("showdown.close", "Casi", "¡Casi!", ViewKind.TEXT)), List.of());
        assertEquals(25, PokerHandCaption.tripsBonus(both));
        assertEquals("¡Casi!", PokerHandCaption.closeCall(both));
        assertEquals("¡Casi! Desempate: A supera a 9. Bono Trío: +25.", PokerHandCaption.reason(both));
    }

    @Test void recognizesEveryFaceAndKeepsUnknownValuesCovered() {
        for (String rank : List.of("2","3","4","5","6","7","8","9","10","J","Q","K","A")) {
            for (char suit : "SHDC".toCharArray()) assertTrue(PokerCardActor.hasFace(rank + suit));
        }
        assertFalse(PokerCardActor.hasFace("HIDDEN"));
        assertFalse(PokerCardActor.hasFace("secret"));
        assertFalse(PokerCardActor.hasFace(null));
    }

    @Test void foldOnlyPublishesTheCardsInTheFinalSnapshot() {
        RoundView fold = new RoundView(TableType.POKER, "Póker", "", true, RoundOutcome.FOLD,
                List.of(new ViewItem("player.card.0", "", "AS", ViewKind.CARD),
                        new ViewItem("house.card.0", "", "HIDDEN", ViewKind.CARD)), List.of());
        assertEquals("AS", PokerRoundRenderer.card(fold, "player", 0));
        assertFalse(PokerCardActor.hasFace(PokerRoundRenderer.card(fold, "house", 0)));
        assertNull(PokerRoundRenderer.card(fold, "community", 2));
    }

    @Test void oneDecisionPerDealOrExplicitRejection() {
        var gate = new PokerRoundRenderer.Gate();
        assertFalse(gate.claim());
        gate.open();
        assertTrue(gate.claim());
        assertFalse(gate.claim());
        gate.open();
        assertTrue(gate.claim());
        assertFalse(gate.claim());
    }
}
