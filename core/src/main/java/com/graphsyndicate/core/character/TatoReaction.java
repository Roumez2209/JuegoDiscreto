package com.graphsyndicate.core.character;

import com.graphsyndicate.core.audio.AudioManager.Cue;
import com.graphsyndicate.domain.table.TableType;

public enum TatoReaction implements CompanionReaction {
    PAW("pata", Cue.TATO_PAW, .9f),
    TAIL("sentado", Cue.TATO_TAIL, 1.2f),
    ALERT("sentado", Cue.TATO_ALERT, 1.2f),
    SALUTE("pata", Cue.TATO_SALUTE, 1.5f),
    DANCE("celebrar", Cue.TATO_DANCE, 1.8f),
    JACKPOT("celebrar", Cue.TATO_JACKPOT, 2.2f),
    COMFORT("pata", Cue.TATO_COMFORT, 1.7f),
    WATCH("sentado", null, 1.2f),
    SLEEP("dormir", null, 1.2f),
    WAKE("sentado", Cue.TATO_ALERT, 1.2f),
    CHIPS("pata", null, 1.1f),
    CARDS("sentado", null, 1.1f),
    BALL("sentado", null, 1.5f),
    ROULETTE_WIN("sentado", Cue.TATO_TAIL, 1.2f),
    POKER_WIN("pata", Cue.TATO_SALUTE, 1.2f),
    BLACKJACK_WIN("celebrar", Cue.TATO_PAW, 1.2f),
    ORACLE_WIN("sentado", Cue.TATO_ALERT, 1.2f),
    SLOT_WIN("celebrar", Cue.TATO_JACKPOT, 1.3f);

    private final String pose;
    private final Cue cue;
    private final float duration;

    TatoReaction(String pose, Cue cue, float duration) {
        this.pose = pose;
        this.cue = cue;
        this.duration = duration;
    }

    public String pose() { return pose; }
    public Cue cue() { return cue; }
    public float duration() { return duration; }

    public static TatoReaction victory(TableType table) {
        return switch (table) {
            case ROULETTE -> ROULETTE_WIN;
            case POKER -> POKER_WIN;
            case BLACKJACK -> BLACKJACK_WIN;
            case ORACLE -> ORACLE_WIN;
            case SLOT -> SLOT_WIN;
        };
    }
}
