package com.graphsyndicate.core.character;

/** Resolves a click run after a short pause, so intermediate thresholds never fire together. */
public final class CatInteractionController {
    private static final float CLICK_WINDOW = .65f;
    private static final float COOLDOWN = .48f;
    private int clicks;
    private float window;
    private float cooldown;

    public void click() {
        if (cooldown <= 0f) {
            clicks = Math.min(15, clicks + 1);
            window = CLICK_WINDOW;
        }
    }

    public void clear() {
        clicks = 0;
        window = 0f;
    }

    public CatReaction advance(float delta) {
        cooldown = Math.max(0f, cooldown - delta);
        if (clicks == 0 || (window -= delta) > 0f) {
            return null;
        }
        CatReaction reaction = switch (clicks) {
            case 3 -> CatReaction.HEARTS;
            case 5 -> CatReaction.ANGRY;
            case 10 -> CatReaction.MIAU;
            case 15 -> CatReaction.DANCE;
            default -> CatReaction.MEOW;
        };
        clear();
        cooldown = reaction == CatReaction.DANCE ? 2.2f : COOLDOWN;
        return reaction;
    }
}
