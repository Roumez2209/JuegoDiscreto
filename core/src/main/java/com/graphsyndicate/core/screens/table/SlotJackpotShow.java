package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.badlogic.gdx.utils.Align;
import com.graphsyndicate.core.ui.UiText;

/** Presentación sobre la mesa que solo se abre al confirmar el premio máximo. */
final class SlotJackpotShow extends Widget {
    private static final Color GOLD = Color.valueOf("FFE398");
    private static final Color ROSE = Color.valueOf("FD6EAA");
    private static final Color AQUA = Color.valueOf("6BFFE2");
    private static final Color VIOLET = Color.valueOf("AF79FF");
    private static final Color[] LIGHTS = {GOLD, ROSE, AQUA, VIOLET};

    private final SlotArtwork art;
    private final Label title;
    private final Label shadow;
    private final Label prize;
    private final boolean motion;
    private final float particles;
    private float elapsed;
    private float lastScale;

    SlotJackpotShow(Skin skin, SlotArtwork art, int payout, boolean motion, float particles) {
        this.art = art;
        this.motion = motion;
        this.particles = particles;
        title = UiText.title("JACKPOT", skin);
        title.setColor(GOLD);
        shadow = UiText.title("JACKPOT", skin);
        shadow.setColor(.17f, .038f, .16f, 1f);
        prize = UiText.heading("+" + payout + " FICHAS", skin);
        prize.setColor(Color.WHITE);
        prize.setAlignment(Align.center);
        setFillParent(true);
        setName("Celebración del jackpot");
        setTouchable(Touchable.disabled);
    }

    @Override public void act(float delta) {
        super.act(delta);
        elapsed += delta;
        if (elapsed >= (motion ? 5.15f : 2.45f)) remove();
    }

    @Override public void draw(Batch batch, float parentAlpha) {
        validate();
        float x = getX(), y = getY(), w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        float size = Math.min(w, h * 1.65f);
        float center = x + w * .5f;
        float lift = motion ? 1f - Interpolation.pow3Out.apply(MathUtils.clamp(elapsed / .35f, 0, 1)) : 0f;
        float height = size * .216f;
        float bottom = y + h * .62f + height * .33f * lift;
        float opacity = Math.min(1f, ((motion ? 5.15f : 2.45f) - elapsed) * 3.5f);
        float packed = batch.getPackedColor();

        batch.setColor(.09f, .008f, .105f, opacity * .27f);
        batch.draw(art.white, x, y, w, h);
        if (motion) drawBurst(batch, x, y, w, h, opacity);

        float width = size * .91f;
        float left = center - width * .5f;
        batch.setColor(.13f, .028f, .135f, opacity * .96f);
        batch.draw(art.white, left, bottom, width, height);
        for (int i = 0; i < 18; i++) {
            Color jewel = motion ? LIGHTS[(i + (int) (elapsed * 8f)) % LIGHTS.length] : GOLD;
            batch.setColor(jewel.r, jewel.g, jewel.b, opacity * .9f);
            float step = width / 18f;
            batch.draw(art.white, left + i * step, bottom, step - 2f, 4f);
            batch.draw(art.white, left + i * step, bottom + height - 4f, step - 2f, 4f);
        }

        float pulse = motion ? 1f + .17f * lift + .035f * MathUtils.sin(elapsed * 10f) : 1f;
        float scale = size / 156f * pulse;
        if (lastScale != scale) {
            lastScale = scale;
            title.setFontScale(scale);
            shadow.setFontScale(scale);
            title.pack();
            shadow.pack();
        }
        float line = bottom + height * .64f - title.getHeight() * .5f;
        shadow.setPosition(center - shadow.getWidth() * .5f + 4f, line - 5f);
        title.setPosition(center - title.getWidth() * .5f, line);
        shadow.draw(batch, opacity);
        title.draw(batch, opacity);
        prize.setBounds(left, bottom + height * .05f, width, height * .27f);
        prize.draw(batch, opacity);
        batch.setPackedColor(packed);
    }

    private void drawBurst(Batch batch, float x, float y, float w, float h, float alpha) {
        int count = Math.round(132 * particles);
        for (int i = 0; i < count; i++) {
            int wave = i % 5;
            float life = elapsed - wave * .77f - i / 5 * .012f;
            if (life < 0f || life > 1.85f) continue;
            float side = i % 2 == 0 ? -1f : 1f;
            float angle = (i * .618034f % 1f) * MathUtils.PI;
            float speed = .32f + i % 19 * .015f;
            float start = side < 0 ? .21f : .79f;
            float px = x + w * (start + side * MathUtils.cos(angle) * speed * life);
            float py = y + h * (.23f + MathUtils.sin(angle) * speed * life * 1.9f - .19f * life * life);
            if (px < x || px > x + w || py < y || py > y + h) continue;
            Color color = LIGHTS[i % LIGHTS.length];
            batch.setColor(color.r, color.g, color.b, alpha * Math.min(1f, (1.85f - life) * 1.8f));
            if (i % 6 == 0) {
                float size = 27f + i % 8;
                batch.draw(art.spark, px, py, size, size);
            } else {
                float width = 7f + i % 5 * 2f;
                batch.draw(art.white, px, py, width / 2f, 8f, width, 17f, 1f, 1f,
                        i * 31f + life * 235f, 0, 0, 1, 1, false, false);
            }
        }
    }
}
