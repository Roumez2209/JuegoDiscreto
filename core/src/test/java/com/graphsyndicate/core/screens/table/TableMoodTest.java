package com.graphsyndicate.core.screens.table;

import com.graphsyndicate.core.character.TableMood;
import com.graphsyndicate.core.ui.TableDialogue;
import com.graphsyndicate.domain.table.RoundOutcome;
import com.graphsyndicate.domain.table.RoundView;
import com.graphsyndicate.domain.table.TableType;
import com.graphsyndicate.domain.table.ViewItem;
import com.graphsyndicate.domain.table.ViewKind;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TableMoodTest {
    @Test
    void reactsToPlayerScoreWithoutUsingTheDealerHoleCard() {
        var first = decision(18, "HIDDEN", RoundOutcome.PENDING);
        var differentDealer = decision(18, "7C", RoundOutcome.PENDING);
        assertEquals(TableMood.EXPECTATION, TableMood.atTable(first, 10, 20, 0));
        assertEquals(TableMood.atTable(first, 10, 20, 0), TableMood.atTable(differentDealer, 10, 20, 0));
        assertEquals(TableMood.TWENTY_ONE, TableMood.atTable(decision(21, "HIDDEN", RoundOutcome.PENDING), 0, 20, 0));
        assertEquals(TableMood.BUST, TableMood.atTable(decision(22, "HIDDEN", RoundOutcome.LOST), 0, 20, 0));
    }

    @Test
    void profilesAndVariantsSpeakDifferentlyInTheSameContext() {
        assertNotEquals(TableDialogue.reply(TableMood.WIN, true, false),
                TableDialogue.reply(TableMood.WIN, false, false));
        assertNotEquals(TableDialogue.reply(TableMood.WIN, false, true),
                TableDialogue.reply(TableMood.WIN, false, false));
        var active = decision(15, "HIDDEN", RoundOutcome.PENDING);
        assertEquals(TableMood.PRESSURE, TableMood.atTable(active, 0, 20, 3));
        assertEquals(TableMood.CONFIDENCE, TableMood.atTable(active, 40, 20, 3));
    }

    private RoundView decision(int score, String dealer, RoundOutcome outcome) {
        return new RoundView(TableType.BLACKJACK, "Blackjack", "", outcome != RoundOutcome.PENDING,
                outcome, List.of(new ViewItem("player.score", "Puntos", Integer.toString(score), ViewKind.NUMBER),
                new ViewItem("dealer.card.1", "Carta", dealer, ViewKind.CARD)), List.of());
    }
}
