package com.graphsyndicate.core.character;

import com.graphsyndicate.domain.table.RoundOutcome;
import com.graphsyndicate.domain.table.TableType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TatoPresentationTest {
    @Test
    void resolvesAllSixSecretsOnceAfterThePause() {
        TatoReaction[] reactions = {TatoReaction.PAW, TatoReaction.TAIL, TatoReaction.ALERT,
                TatoReaction.SALUTE, TatoReaction.DANCE, TatoReaction.JACKPOT};
        int[] counts = {1, 3, 5, 10, 15, 20};

        for (int i = 0; i < counts.length; i++) {
            var controller = new TatoInteractionController();
            for (int click = 0; click < counts[i]; click++) {
                controller.click();
                assertNull(controller.advance(.1f));
            }
            assertEquals(reactions[i], controller.advance(.56f));
            assertNotNull(reactions[i].cue());
            assertNull(controller.advance(.7f));
        }
    }

    @Test
    void ignoresClicksDuringCooldownAndCancelsAnUnfinishedSequence() {
        var controller = new TatoInteractionController();
        for (int i = 0; i < 20; i++) {
            controller.click();
        }
        assertEquals(TatoReaction.JACKPOT, controller.advance(.7f));
        controller.click();
        assertNull(controller.advance(2.2f));
        controller.click();
        controller.clear();
        assertNull(controller.advance(.7f));
        controller.click();
        assertEquals(TatoReaction.PAW, controller.advance(.7f));
    }

    @Test
    void comfortsOnThirdDefeatAndRestartsTheStreakAfterAnotherResolvedOutcome() {
        var state = tato();
        assertEquals(TatoReaction.WATCH, state.acceptOutcome(RoundOutcome.LOST, TableType.POKER));
        assertEquals(TatoReaction.WATCH, state.acceptOutcome(RoundOutcome.LOST, TableType.ORACLE));
        assertNull(state.acceptOutcome(RoundOutcome.PENDING, TableType.ORACLE));
        assertEquals(TatoReaction.COMFORT, state.acceptOutcome(RoundOutcome.LOST, TableType.BLACKJACK));
        assertEquals(TatoReaction.WATCH, state.acceptOutcome(RoundOutcome.LOST, TableType.SLOT));
        assertNull(state.acceptOutcome(RoundOutcome.DRAW, TableType.SLOT));
        assertEquals(TatoReaction.WATCH, state.acceptOutcome(RoundOutcome.LOST, TableType.ROULETTE));
        assertEquals(TatoReaction.WATCH, state.acceptOutcome(RoundOutcome.LOST, TableType.ROULETTE));
        assertEquals(TatoReaction.COMFORT, state.acceptOutcome(RoundOutcome.LOST, TableType.ROULETTE));
        assertEquals(TatoReaction.ROULETTE_WIN, state.acceptOutcome(RoundOutcome.WON, TableType.ROULETTE));
        assertEquals(TatoReaction.WATCH, state.acceptOutcome(RoundOutcome.LOST, TableType.ROULETTE));
    }

    @Test
    void onlyOfficialWinsTriggerDistinctTableCelebrations() {
        var state = tato();
        assertEquals(TatoReaction.ROULETTE_WIN, state.acceptOutcome(RoundOutcome.WON, TableType.ROULETTE));
        assertEquals(TatoReaction.POKER_WIN, state.acceptOutcome(RoundOutcome.WON, TableType.POKER));
        assertEquals(TatoReaction.BLACKJACK_WIN, state.acceptOutcome(RoundOutcome.WON, TableType.BLACKJACK));
        assertEquals(TatoReaction.ORACLE_WIN, state.acceptOutcome(RoundOutcome.WON, TableType.ORACLE));
        assertEquals(TatoReaction.SLOT_WIN, state.acceptOutcome(RoundOutcome.WON, TableType.SLOT));
        for (var outcome : new RoundOutcome[]{RoundOutcome.DEMO, RoundOutcome.DRAW, RoundOutcome.FOLD}) {
            assertNull(state.acceptOutcome(outcome, TableType.SLOT));
        }
    }

    @Test
    void sleepsAndWakesAlongsideTheSharedSessionState() {
        var state = tato();
        assertNull(state.advance(29f));
        assertEquals(TatoReaction.SLEEP, state.advance(1f));
        assertTrue(state.sleeping());
        assertNull(state.advance(1f));
        state.wake();
        assertFalse(state.sleeping());
        assertEquals(0f, state.inactive());
    }

    private CharacterSessionState tato() {
        return new CharacterSessionState(CharacterCatalog.ALL.stream()
                .filter(character -> !character.hasCat()).findFirst().orElseThrow());
    }
}
