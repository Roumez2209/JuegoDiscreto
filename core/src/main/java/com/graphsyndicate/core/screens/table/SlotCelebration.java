package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.graphsyndicate.domain.games.slot.SlotRules;
import com.graphsyndicate.domain.table.RoundOutcome;

import java.util.List;

final class SlotCelebration {
    private static final Color GLINT = Color.valueOf("ffe5a0");
    private static final Color[] FESTIVAL = {
            Color.valueOf("ffe48a"), Color.valueOf("ff6d93"), Color.valueOf("62e4da"),
            Color.valueOf("b999ff")
    };
    private final Color marquee = new Color();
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
        return won && (!motion || !jackpot || Math.floorMod((int) (seconds * 28) - index, 52) < 38);
    }

    Color lampColor(int index, Color gold) {
        return motion ? FESTIVAL[Math.floorMod(index / 4 + (int) (seconds * 4), FESTIVAL.length)] : gold;
    }

    float titleScale() {
        if (!jackpot || !motion) return 1f;
        return 1f + .18f * Math.max(0f, 1f - seconds / .6f)
                + .04f * MathUtils.sin(seconds * 7f);
    }

    Color marqueeColor(Color gold) {
        if (!jackpot || !motion) return gold;
        return marquee.set(gold).lerp(Color.WHITE, .30f + .26f * MathUtils.sin(seconds * 7));
    }

    void draw(Batch batch, SlotArtwork art, float intensity) {
        if (!motion || !won || seconds > (jackpot ? 6.6f : 2.1f)) return;
        if (jackpot) drawFestival(batch, art, intensity);
        int chips = Math.round((jackpot ? 35 : 8) * intensity);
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
    private void drawFestival(Batch batch, SlotArtwork art, float intensity) {
        // Cada ola nace en el gabinete y se disipa sin cubrir los controles.
        int count = Math.round(68 * intensity);
        for (int i = 0; i < count; i++) {
            float age = seconds - (i % 4) * 1.08f - (i / 4) * .021f;
            if (age < 0f || age > 2.1f) continue;
            int side = i % 2 == 0 ? -1 : 1;
            float x = 475 + side * (35 + (i * 23 % 155) + age * (72 + i % 31));
            float y = 410 + age * (132 + i % 54) - 132 * age * age;
            if (y < 125 || y > 625) continue;
            var color = FESTIVAL[i % FESTIVAL.length];
            batch.setColor(color.r, color.g, color.b, Math.min(1f, (2.1f - age) * 1.8f));
            float width = 6f + (i % 4) * 2f;
            batch.draw(art.white, x, y, width / 2f, 7f, width, 14f, 1f, 1f, i * 43f + age * 188f,
                    0, 0, 1, 1, false, false);
        }
        for (int burst = 0; burst < 3; burst++) {
            float age = seconds - burst * 1.28f;
            if (age < 0 || age > .88f) continue;
            float spread = 28f + age * 145f;
            for (int point = 0; point < Math.round(13 * intensity); point++) {
                float angle = point * MathUtils.PI2 / 13 + burst;
                float x = 475 + MathUtils.cos(angle) * spread * 2.2f;
                float y = 489 + MathUtils.sin(angle) * spread * .65f;
                var color = FESTIVAL[(point + burst) % FESTIVAL.length];
                batch.setColor(color.r, color.g, color.b, (.88f - age) * .82f);
                batch.draw(art.spark, x, y, 13f + 12f * age, 13f + 12f * age);
            }
        }
    }

}
