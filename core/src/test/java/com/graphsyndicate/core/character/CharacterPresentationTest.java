package com.graphsyndicate.core.character;

import com.graphsyndicate.domain.table.RoundOutcome;
import com.graphsyndicate.domain.table.TableType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CharacterPresentationTest {

    @Test
    void consecutiveClicksOnlyPlayTheFinalSecretAndHonorCooldown() {
        var controller = new CatInteractionController();
        for (int i = 0; i < 15; i++) {
            controller.click();
            assertNull(controller.advance(.12f));
        }
        assertEquals(CatReaction.DANCE, controller.advance(.6f));
        controller.click();
        assertNull(controller.advance(1f));
        assertNull(controller.advance(1.3f));
        controller.click();
        assertEquals(CatReaction.MEOW, controller.advance(.7f));
        assertNull(controller.advance(.7f));
    }

    @Test
    void supportsEachCosmeticClickThreshold() {
        int[] counts = {3, 5, 10};
        CatReaction[] reactions = {CatReaction.HEARTS, CatReaction.ANGRY, CatReaction.MIAU};
        for (int index = 0; index < counts.length; index++) {
            var controller = new CatInteractionController();
            for (int click = 0; click < counts[index]; click++) {
                controller.click();
            }
            assertEquals(reactions[index], controller.advance(.7f));
        }
    }

    @Test
    void sleepsAfterInactivityAndOnlyWakesOnExplicitReaction() {
        var state = humo();
        assertNull(state.advance(7f));
        assertEquals(CatReaction.PERCH, state.advance(1f));
        assertEquals(CatReaction.LAPTOP, state.advance(6f));
        assertEquals(CatReaction.ATTENTION, state.advance(7f));
        assertEquals(CatReaction.SLEEP, state.advance(9f));
        state.activity();
        assertTrue(state.sleeping());
        assertNull(state.advance(60f));
        state.wake();
        assertFalse(state.sleeping());
        assertEquals(0f, state.inactive());
    }

    @Test
    void onlyRealOutcomesCountAndComfortOccursOnTheThirdConsecutiveLoss() {
        var state = humo();
        assertEquals(CatReaction.WATCH, state.acceptOutcome(RoundOutcome.LOST, TableType.POKER));
        assertEquals(CatReaction.WATCH, state.acceptOutcome(RoundOutcome.LOST, TableType.BLACKJACK));
        for (var nonWin : new RoundOutcome[] {RoundOutcome.DEMO, RoundOutcome.DRAW, RoundOutcome.FOLD}) {
            assertNull(state.acceptOutcome(nonWin, TableType.ROULETTE));
        }
        assertEquals(CatReaction.WATCH, state.acceptOutcome(RoundOutcome.LOST, TableType.POKER));
        assertEquals(CatReaction.WATCH, state.acceptOutcome(RoundOutcome.LOST, TableType.ORACLE));
        assertEquals(CatReaction.COMFORT, state.acceptOutcome(RoundOutcome.LOST, TableType.BLACKJACK));
        assertEquals(CatReaction.WATCH, state.acceptOutcome(RoundOutcome.LOST, TableType.SLOT));
        assertEquals(CatReaction.LIFT, state.acceptOutcome(RoundOutcome.WON, TableType.ROULETTE));
    }

    private CharacterSessionState humo() {
        var character = CharacterCatalog.ALL.stream().filter(CharacterDefinition::hasCat).findFirst().orElseThrow();
        return new CharacterSessionState(character);
    }
}
