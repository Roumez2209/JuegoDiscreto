package com.graphsyndicate.core.screens.table;

import com.graphsyndicate.domain.games.slot.SlotRules;

/** A continuous strip coordinate. Full revolutions are visual and the target is supplied by the round. */
final class SlotMotion {
    static final int REELS = 3;
    private static final float FIRST_STOP = 1.8f;
    private static final float STOP_INTERVAL = .6f;
    private static final float START_DELAY = .18f;
    private static final float BOUNCE_TIME = .18f;

    private SlotMotion() {
    }

    static float stopTime(int reel) {
        return FIRST_STOP + reel * STOP_INTERVAL;
    }

    static float endTime() {
        return stopTime(REELS - 1) + BOUNCE_TIME;
    }

    /**
     * Selects the next forward strip coordinate congruent to the published symbol
     * after the decorative revolutions.
     *
     * @param start initial strip coordinate
     * @param published index of the symbol reported by the domain
     * @param reel zero-based reel index
     * @return final strip coordinate
     */
    static int stopAt(int start, int published, int reel) {
        int count = SlotRules.SYMBOLS.size();
        return start + count * (2 + reel) + Math.floorMod(published - start, count);
    }

    /**
     * Samples the strip position from elapsed time, including the settling bounce.
     *
     * @param start initial strip coordinate
     * @param target final strip coordinate
     * @param reel zero-based reel index
     * @param seconds elapsed seconds since the spin began
     * @return strip coordinate to draw for this frame
     */
    static float position(int start, int target, int reel, float seconds) {
        float startTime = START_DELAY + reel * .065f;
        float stopTime = stopTime(reel);
        if (seconds <= startTime) return start;
        if (seconds >= stopTime + BOUNCE_TIME) return target;
        if (seconds >= stopTime) {
            float t = (seconds - stopTime) / BOUNCE_TIME;
            return target + .095f * (float) Math.sin(Math.PI * t) * (1f - t);
        }
        float t = (seconds - startTime) / (stopTime - startTime);
        return start + (target - start) * t * t * (3f - 2f * t);
    }

    static float lever(float seconds) {
        if (seconds < .18f) return ease(seconds / .18f);
        if (seconds < .42f) return 1f;
        return seconds < .76f ? 1f - ease((seconds - .42f) / .34f) : 0f;
    }

    private static float ease(float t) {
        return t * t * (3f - 2f * t);
    }
}
