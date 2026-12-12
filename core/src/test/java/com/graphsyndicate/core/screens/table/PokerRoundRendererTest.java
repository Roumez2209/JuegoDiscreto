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
