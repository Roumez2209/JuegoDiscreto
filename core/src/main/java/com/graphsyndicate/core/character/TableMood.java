package com.graphsyndicate.core.character;

import com.graphsyndicate.domain.table.RoundOutcome;
import com.graphsyndicate.domain.table.RoundView;
import com.graphsyndicate.domain.table.TableType;

/** Presentation decisions based on the visible snapshot after any reveal. */
public enum TableMood {
    CONFIDENCE, FOCUS, PRESSURE, EXPECTATION, TWENTY_ONE, BUST, BONUS, WIN, DRAW, LOSS, RETREAT, ALL_IN;

    public static TableMood atTable(RoundView visible, int balance, int entry, int streak) {
        RoundOutcome result = visible.outcome();
        if (visible.table() == TableType.BLACKJACK) {
            int score = visible.items().stream().filter(item -> item.id().equals("player.score"))
                    .mapToInt(item -> Integer.parseInt(item.value())).findFirst().orElse(0);
            if (score > 21) return BUST;
            if (!visible.finished() && score == 21) return TWENTY_ONE;
            if (!visible.finished() && score >= 17) return EXPECTATION;
        }
        if (result == RoundOutcome.WON) return WIN;
        if (result == RoundOutcome.DRAW) return DRAW;
        if (result == RoundOutcome.FOLD) return RETREAT;
        if (result == RoundOutcome.LOST) return LOSS;
        if (visible.items().stream().anyMatch(item -> item.id().equals("holdem.event")
                && item.value().equals("ALL_IN"))) return ALL_IN;
        if (visible.table() == TableType.SLOT) return BONUS;
        if (balance < entry) return PRESSURE;
        if (streak >= 2) return CONFIDENCE;
        return FOCUS;
    }

    public CharacterEmotion emotion(boolean analytical) {
        return switch (this) {
            case CONFIDENCE -> analytical ? CharacterEmotion.THOUGHTFUL : CharacterEmotion.CONFIDENT;
            case FOCUS -> analytical ? CharacterEmotion.THOUGHTFUL : CharacterEmotion.FOCUSED;
            case PRESSURE -> analytical ? CharacterEmotion.NERVOUS : CharacterEmotion.WORRIED;
            case EXPECTATION, ALL_IN -> CharacterEmotion.NERVOUS;
            case TWENTY_ONE, DRAW -> analytical ? CharacterEmotion.HAPPY : CharacterEmotion.VERY_HAPPY;
            case BUST, BONUS -> CharacterEmotion.SURPRISED;
            case WIN -> analytical ? CharacterEmotion.VICTORIOUS : CharacterEmotion.CELEBRATING;
            case LOSS, RETREAT -> analytical ? CharacterEmotion.SAD : CharacterEmotion.FRUSTRATED;
        };
    }
}
