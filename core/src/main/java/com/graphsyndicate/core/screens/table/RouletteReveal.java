package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.graphsyndicate.core.audio.AudioManager;
import com.graphsyndicate.core.audio.AudioManager.Cue;
import com.graphsyndicate.core.ui.theme.Styles;

/** Presentation of an already settled roulette action. The trajectory never selects a result. */
final class RouletteReveal extends Actor {

    static final float SECONDS = 2.15f;
    static final float TURNS = 3.6f;
    static final int MARKERS_PER_TURN = 9;

    private final TextureRegion wheel;
    private final TextureRegion pixel;
    private final AudioManager audio;
    private final Runnable reveal;
    private float elapsed;
    private float turns;

    RouletteReveal(Skin skin, AudioManager audio, Runnable reveal) {
        this.wheel = skin.getRegion("roulette");
        this.pixel = skin.getRegion(Styles.WHITE);
        this.audio = audio;
        this.reveal = reveal;
        setTouchable(Touchable.disabled);
        audio.play(Cue.WHEEL_DRIVE);
    }

    static float position(float elapsed) {
        float remaining = 1f - MathUtils.clamp(elapsed / SECONDS, 0f, 1f);
        return TURNS * (1f - remaining * remaining);
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        int lastMarker = (int) (turns * MARKERS_PER_TURN);
        elapsed = Math.min(SECONDS, elapsed + delta);
        turns = position(elapsed);
        if ((int) (turns * MARKERS_PER_TURN) > lastMarker) {
            float speed = 2f * TURNS / SECONDS * (1f - elapsed / SECONDS);
            audio.play(Cue.BALL_TICK, .78f + .15f * speed, .28f * MathUtils.cos(turns * MathUtils.PI2));
        }
        if (elapsed >= SECONDS) {
            remove();
            audio.play(Cue.WHEEL_RESULT);
            reveal.run();
        }
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        float previous = batch.getPackedColor();
        float width = getWidth();
        float height = getHeight();
        float size = Math.min(width, height);
        float centerX = getX() + width / 2f;
        float centerY = getY() + height / 2f;
        batch.setColor(1, 1, 1, parentAlpha);
        batch.draw(wheel, centerX - size / 2f, centerY - size / 2f, size / 2f, size / 2f,
                size, size, 1, 1, -turns * 104f);
        float angle = turns * MathUtils.PI2;
        float radius = size * (.43f - .11f * (elapsed / SECONDS));
        float x = centerX + radius * MathUtils.cos(angle);
        float y = centerY + radius * MathUtils.sin(angle);
        batch.setColor(.19f, .10f, .14f, parentAlpha);
        batch.draw(pixel, x - 5, y - 8, 12, 12);
        batch.setColor(1f, .95f, .75f, parentAlpha);
        batch.draw(pixel, x - 5, y - 5, 10, 10);
        batch.setPackedColor(previous);
    }
}
