package com.graphsyndicate.core.character;

/** Resolves one gesture per click sequence after a brief pause. */
public final class TatoInteractionController {
    private static final float CLICK_WINDOW = .65f;
    private int clicks;
    private float window;
    private float cooldown;

    public void click() {
        if (cooldown <= 0f) {
            clicks = Math.min(20, clicks + 1);
            window = CLICK_WINDOW;
        }
    }

    public void clear() {
        clicks = 0;
        window = 0f;
    }

    public TatoReaction advance(float delta) {
        cooldown = Math.max(0f, cooldown - delta);
        if (clicks == 0 || (window -= delta) > 0f) {
            return null;
        }
        TatoReaction reaction = switch (clicks) {
            case 3 -> TatoReaction.TAIL;
            case 5 -> TatoReaction.ALERT;
            case 10 -> TatoReaction.SALUTE;
            case 15 -> TatoReaction.DANCE;
            case 20 -> TatoReaction.JACKPOT;
            default -> TatoReaction.PAW;
        };
        clear();
        cooldown = reaction.duration();
        return reaction;
    }
}
