package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.graphsyndicate.core.audio.AudioManager;
import com.graphsyndicate.core.audio.AudioManager.Cue;
import com.graphsyndicate.core.ui.theme.FontConfig;
import com.graphsyndicate.core.ui.theme.Styles;
import com.graphsyndicate.core.ui.theme.Theme;

/** Persistent wheel and one-shot presentation of a number already confirmed by RouletteTable. */
final class RouletteReveal extends Actor {
    static final float SECONDS = 5.35f;
    private final Texture rim;
    private final TextureRegion rotor;
    private final TextureRegion pixel;
    private final BitmapFont font;
    private final String[] text = new String[RouletteWheelGeometry.CLOCKWISE.size()];
    private final GlyphLayout[] numbers = new GlyphLayout[RouletteWheelGeometry.CLOCKWISE.size()];
    private final AudioManager audio;
    private final Color originalFont = new Color();
    private Runnable onLanded;
    private int result = -1;
    private float duration;
    private float elapsed;
    private int lastTick = Integer.MIN_VALUE;

    RouletteReveal(Skin skin, AudioManager audio) {
        rim = RouletteWheelArt.texture(skin, false);
        rotor = new TextureRegion(RouletteWheelArt.texture(skin, true));
        pixel = skin.getRegion(Styles.WHITE);
        String wheelFont = "roulette-pocket-numbers";
        if (!skin.has(wheelFont, BitmapFont.class)) {
            BitmapFont compact = FontConfig.load(FontConfig.Role.SMALL);
            compact.getData().setScale(.84f);
            skin.add(wheelFont, compact, BitmapFont.class);
        }
        font = skin.getFont(wheelFont);
        this.audio = audio;
        for (int number : RouletteWheelGeometry.CLOCKWISE) {
            text[number] = Integer.toString(number);
            numbers[number] = new GlyphLayout(font, text[number]);
        }
        setName("Rueda europea");
        setTouchable(Touchable.disabled);
    }

    void spin(int number, float seconds, Runnable landed) {
        result = number;
        elapsed = 0;
        duration = Math.max(0, seconds);
        lastTick = Integer.MIN_VALUE;
        onLanded = landed;
        if (duration == 0) {
            // Keep the confirmation locked through the click burst in reduced motion.
            addAction(Actions.delay(.28f, Actions.run(this::land)));
        } else {
            audio.play(Cue.WHEEL_DRIVE);
        }
    }

    void settle(int number) {
        result = number;
        elapsed = duration;
        onLanded = null;
    }

    private void land() {
        Runnable landed = onLanded;
        onLanded = null;
        audio.play(Cue.WHEEL_RESULT);
        landed.run();
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        if (onLanded == null || duration == 0) return;
        elapsed = Math.min(duration, elapsed + delta);
        float fraction = elapsed / duration;
        float relative = RouletteWheelGeometry.ballAngle(result, fraction)
                - RouletteWheelGeometry.rotorAngle(result, fraction);
        int tick = (int) (relative / (RouletteWheelGeometry.SECTOR * 2));
        if (tick != lastTick && fraction > .06f && fraction < .94f) {
            audio.play(Cue.BALL_TICK, .8f + .24f * (1 - fraction), .22f * MathUtils.cosDeg(relative));
        }
        lastTick = tick;
        if (elapsed >= duration) land();
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        float previous = batch.getPackedColor();
        float size = Math.min(getWidth(), getHeight());
        float radius = size / 2;
        float x = getX() + getWidth() / 2;
        float y = getY() + getHeight() / 2;
        boolean settled = result >= 0 && onLanded == null;
        float fraction = settled ? 1 : duration > 0 ? elapsed / duration : 0;
        float angle = result < 0 ? 0 : RouletteWheelGeometry.rotorAngle(result, fraction);
        batch.setColor(1, 1, 1, parentAlpha);
        batch.draw(rim, x - radius, y - radius, size, size);
        batch.draw(rotor, x - radius, y - radius, radius, radius, size, size, 1, 1, angle);
        if (settled) {
            float pocket = RouletteWheelGeometry.center(result, angle);
            batch.setColor(1f, .79f, .35f, .85f * parentAlpha);
            float mark = radius * .74f;
            batch.draw(pixel, x + MathUtils.cosDeg(pocket) * mark - 9.5f,
                    y + MathUtils.sinDeg(pocket) * mark - 9, 19, 18);
        }
        originalFont.set(font.getColor());
        for (int number : RouletteWheelGeometry.CLOCKWISE) {
            float heading = RouletteWheelGeometry.center(number, angle);
            GlyphLayout glyph = numbers[number];
            font.setColor(settled && number == result ? Theme.INK : Theme.CREAM);
            font.draw(batch, text[number], x + MathUtils.cosDeg(heading) * radius * .747f - glyph.width / 2,
                    y + MathUtils.sinDeg(heading) * radius * .747f + glyph.height / 2);
        }
        font.setColor(originalFont);
        if (result >= 0 && (settled || duration > 0)) {
            float heading = RouletteWheelGeometry.ballAngle(result, fraction);
            float track = radius * RouletteWheelGeometry.ballRadius(fraction);
            drawBall(batch, x + MathUtils.cosDeg(heading) * track, y + MathUtils.sinDeg(heading) * track, parentAlpha);
        }
        batch.setPackedColor(previous);
    }

    private void drawBall(Batch batch, float x, float y, float alpha) {
        batch.setColor(.14f, .076f, .075f, alpha * .8f);
        batch.draw(pixel, x - 6, y - 7, 13, 11);
        batch.setColor(.62f, .53f, .39f, alpha);
        batch.draw(pixel, x - 6, y - 3, 12, 7);
        batch.draw(pixel, x - 4, y - 5, 8, 11);
        batch.setColor(1, .94f, .76f, alpha);
        batch.draw(pixel, x - 4, y - 2, 8, 6);
        batch.setColor(1, 1, .94f, alpha);
        batch.draw(pixel, x - 3, y + 2, 4, 2);
    }
}
