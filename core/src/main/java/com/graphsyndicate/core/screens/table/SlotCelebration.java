package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.graphsyndicate.domain.games.slot.SlotRules;
import com.graphsyndicate.domain.table.RoundOutcome;

import java.util.List;

final class SlotCelebration {
    private static final Color GLINT = Color.valueOf("ffe5a0");
    final int payout;
    final boolean won;
    final boolean jackpot;
    private final List<String> symbols;
    private final boolean motion;
    private float seconds;

    SlotCelebration(RoundOutcome outcome, List<String> symbols, int payout, boolean motion) {
        this.symbols = symbols;
        this.payout = payout;
        this.motion = motion;
        won = outcome == RoundOutcome.WON && payout > 0;
        jackpot = won && payout == SlotRules.JACKPOT_PAYOUT;
    }

    void advance(float delta) {
        if (motion) seconds += delta;
    }

    int counter() {
        if (!motion) return payout;
        float remaining = 1 - Math.min(1, seconds / (jackpot ? 1.7f : .95f));
        return Math.round(payout * (1 - remaining * remaining));
    }

    boolean winningReel(int reel) {
        if (!won) return false;
        String value = symbols.get(reel);
        for (int other = 0; other < symbols.size(); other++) {
            if (other != reel && value.equals(symbols.get(other))) return true;
        }
        return false;
    }

    boolean lamp(int index) {
        return won && (!motion || !jackpot || Math.floorMod((int) (seconds * 35) - index, 52) < 29);
    }

    Color marqueeColor(Color gold) {
        if (!jackpot || !motion) return gold;
        return new Color(gold).lerp(Color.WHITE, .24f + .24f * MathUtils.sin(seconds * 8));
    }

    void draw(Batch batch, SlotArtwork art) {
        if (!motion || !won || seconds > (jackpot ? 4.6f : 2.1f)) return;
        int chips = jackpot ? 35 : 8;
        for (int i = 0; i < chips; i++) {
            float life = seconds - i * (jackpot ? .069f : .072f);
            if (life < 0 || life > 1.5f) continue;
            float x = jackpot ? 155 + (i * 151 % 640) : 382 + (i * 43 % 175);
            x += MathUtils.sin(life * 4 + i) * 24;
            float y = jackpot ? 530 - life * life * 268 : 95 + life * (235 - life * 275);
            if (y < 56) continue;
            float width = 8 + 15 * Math.abs(MathUtils.cos(life * 9 + i));
            batch.setColor(1, 1, 1, Math.min(1, (1.5f - life) * 6));
            batch.draw(art.chip, x, y, width, 22 + i % 4 * 2);
        }
        for (int reel = 0; reel < 3; reel++) {
            if (!winningReel(reel)) continue;
            for (int i = 0; i < (jackpot ? 7 : 4); i++) {
                float t = (seconds * (1.1f + i % 3 * .2f) + i * .23f) % 1;
                float pulse = MathUtils.sin(t * MathUtils.PI);
                float x = 188 + reel * 228 + (i * 43 % 117);
                float y = 208 + (i * 77 % 116) + 20 * t;
                batch.setColor(GLINT.r, GLINT.g, GLINT.b, pulse);
                batch.draw(art.spark, x, y, 12 + 20 * pulse, 12 + 20 * pulse);
            }
        }
    }
}
