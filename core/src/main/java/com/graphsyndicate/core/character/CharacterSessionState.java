package com.graphsyndicate.core.character;

import com.graphsyndicate.domain.table.RoundOutcome;
import com.graphsyndicate.domain.table.TableType;

/** Cosmetic state only. Owns inactivity and the sequence of results reported by GameApi. */
public final class CharacterSessionState {
    private final CharacterDefinition character;
    private int consecutiveLosses;
    private int wins;
    private float inactive;
    private boolean sleeping;
    private boolean interrupted;
    private boolean soughtAttention;
    private boolean approached;

    public CharacterSessionState(CharacterDefinition character) {
        this.character = character;
    }

    public CharacterDefinition character() { return character; }
    public float inactive() { return inactive; }
    public boolean sleeping() { return sleeping; }

    public void activity() {
        inactive = 0f;
        interrupted = false;
        soughtAttention = false;
        approached = false;
    }

    public CatReaction advance(float delta) {
        inactive += delta;
        if (!character.hasCat() || sleeping) {
            return null;
        }
        if (inactive >= 30f) {
            sleeping = true;
            return CatReaction.SLEEP;
        }
        if (inactive >= 21f && !soughtAttention) {
            soughtAttention = true;
            return CatReaction.ATTENTION;
        }
        if (inactive >= 14f && !interrupted) {
            approached = true;
            interrupted = true;
            return CatReaction.LAPTOP;
        }
        if (inactive >= 8f && !approached) {
            approached = true;
            return CatReaction.PERCH;
        }
        return null;
    }

    public void wake() {
        sleeping = false;
        activity();
    }

    public CatReaction acceptOutcome(RoundOutcome outcome, TableType table) {
        if (!character.hasCat()) {
            return null;
        }
        if (outcome == RoundOutcome.LOST) {
            return ++consecutiveLosses == 3 ? CatReaction.COMFORT : CatReaction.WATCH;
        }
        if (outcome != RoundOutcome.PENDING) {
            consecutiveLosses = 0;
        }
        if (outcome == RoundOutcome.WON) {
            if (++wins % 3 == 0) {
                return CatReaction.DUMBBELL;
            }
            return switch (table) {
                case ROULETTE -> CatReaction.LIFT;
                case POKER, ORACLE -> CatReaction.PET;
                case BLACKJACK -> CatReaction.JUMP;
                case SLOT -> CatReaction.CHASE;
            };
        }
        return null;
    }
}
