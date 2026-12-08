package com.graphsyndicate.core.character;

import com.graphsyndicate.core.audio.AudioManager.Cue;

public enum CatReaction implements CompanionReaction {
    MEOW("maullido", Cue.CAT_MEOW), HEARTS("secreto/corazones", Cue.CAT_PURR),
    ANGRY("secreto/enfado", Cue.CAT_ANGRY), MIAU("secreto/dr-miau", Cue.CAT_MIAU),
    DANCE("secreto/baile", Cue.CAT_DANCE), SLEEP("secreto/zzz", Cue.CAT_SLEEP),
    WAKE("secreto/despertar", Cue.CAT_WAKE), COMFORT("consolar", Cue.CAT_PURR),
    LAPTOP("secreto/portatil", Cue.CAT_LAPTOP), LIFT("levantar", Cue.CAT_PURR),
    DUMBBELL("secreto/mancuerna", Cue.CAT_DUMBBELL), TOUCH_CHIP("ficha", Cue.CAT_CHIP),
    JUMP("salto-nativo", Cue.CAT_JUMP), WATCH("mirar-izquierda", null),
    TRACK_BALL("mirar-izquierda", null), PET("ronroneo", Cue.CAT_PURR),
    TOUCH_CARD("pedir-atencion", Cue.CAT_TAP), CHASE("salto-nativo", Cue.CAT_JUMP), ATTENTION("pedir-atencion", Cue.CAT_TAP),
    PERCH("hombro", null), GLASSES("tocar-gafas", Cue.CAT_TAP);

    private final String region;
    private final Cue cue;

    CatReaction(String region, Cue cue) {
        this.region = region;
        this.cue = cue;
    }

    public String region() { return "gato/" + region; }
    public Cue cue() { return cue; }
}
