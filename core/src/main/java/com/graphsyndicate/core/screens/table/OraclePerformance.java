package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.audio.AvSettings.Level;
import com.graphsyndicate.core.ui.theme.Styles;

import java.util.EnumMap;

/** Secuencia de poses del Oráculo. Solo recibe señales de presentación. */
final class OraclePerformance extends Widget {
    static final float EVALUATION_SECONDS = .85f;
    private static final int COLUMNS = 5;
    private static final int TILE = 224;

    enum Beat {
        REST(.26f, true, 0, 0, 0, 0, 0, 0, 1, 0),
        OBSERVE(.28f, false, 0, 4, 0),
        THINK(.19f, false, 0, 1, 2, 2),
        SPEAK(.15f, false, 0, 3, 0, 3, 0),
        INTRIGUE(.23f, false, 0, 4, 4, 0),
        WARN(.20f, false, 2, 5, 5, 0),
        SURPRISE(.15f, false, 4, 6, 2, 2, 5),
        DISAPPOINT(.20f, false, 5, 7, 7, 0),
        WIN(.24f, false, 6, 3, 8, 8),
        LOSS(.24f, false, 5, 7, 9, 9);

        final float interval;
        final boolean loop;
        final int[] poses;

        Beat(float interval, boolean loop, int... poses) {
            this.interval = interval;
            this.loop = loop;
            this.poses = poses;
        }
    }

    private final GraphSyndicateGame game;
    private final TextureRegion pixel;
    private final TextureRegion sigil;
    private final EnumMap<Beat, Animation<TextureRegion>> clips = new EnumMap<>(Beat.class);
    private Beat beat = Beat.REST;
    private float elapsed;
    private float ambient;

    OraclePerformance(GraphSyndicateGame game, OracleArtwork artwork) {
        this.game = game;
        pixel = game.skin().getRegion(Styles.WHITE);
        sigil = new TextureRegion(artwork.texture("efecto-sigilo"));
        var poses = TextureRegion.split(artwork.texture("oraculo-poses"), TILE, TILE);
        for (Beat value : Beat.values()) {
            var frames = new TextureRegion[value.poses.length];
            for (int i = 0; i < frames.length; i++) {
                int pose = value.poses[i];
                frames[i] = poses[pose / COLUMNS][pose % COLUMNS];
            }
            clips.put(value, new Animation<>(value.interval, new com.badlogic.gdx.utils.Array<>(frames),
                    value.loop ? Animation.PlayMode.LOOP : Animation.PlayMode.NORMAL));
        }
        setTouchable(Touchable.disabled);
    }

    void enter(Beat next) {
        beat = next;
        elapsed = 0f;
    }

    Beat beat() {
        return beat;
    }

    @Override public void act(float delta) {
        super.act(delta);
        if (!game.ambientMotion()) return;
        ambient += delta;
        elapsed += delta;
        if (beat == Beat.REST) {
            elapsed %= clips.get(beat).getAnimationDuration();
            return;
        }
        if (beat != Beat.WIN && beat != Beat.LOSS && beat != Beat.SURPRISE
                && clips.get(beat).isAnimationFinished(elapsed)) enter(Beat.REST);
    }

    @Override public void draw(Batch batch, float parentAlpha) {
        float size = Math.min(getWidth(), getHeight());
        float x = getX() + (getWidth() - size) * .5f;
        float y = getY() + (getHeight() - size) * .5f;
        float original = batch.getPackedColor();
        float alpha = parentAlpha * getColor().a;
        boolean animated = game.ambientMotion();
        var clip = clips.get(beat);
        float sample = animated ? elapsed : switch (beat) {
            case REST, OBSERVE -> 0;
            default -> clip.getAnimationDuration() * .68f;
        };
        batch.setColor(1, 1, 1, alpha);
        batch.draw(clip.getKeyFrame(sample), x, y, size, size);
        if (animated) drawCrystal(batch, alpha, x + size * .5f, y + size * .275f, size);
        batch.setPackedColor(original);
    }

    private void drawCrystal(Batch batch, float alpha, float x, float y, float size) {
        // Las órbitas son decorativas. La evaluación no consulta el reloj ni las partículas.
        float intensity = switch (beat) {
            case SURPRISE -> .52f + .46f * Math.min(1f, elapsed / EVALUATION_SECONDS);
            case WIN -> 1f;
            case WARN, DISAPPOINT, INTRIGUE -> .67f;
            case LOSS -> .30f * Math.max(0, 1f - elapsed / 1.5f);
            default -> .38f;
        };
        float effects = game.settings().get(Level.PARTICLES);
        if (beat == Beat.SURPRISE || beat == Beat.WIN) {
            float glyph = size * (beat == Beat.WIN ? .52f : .36f);
            float half = glyph * .5f;
            batch.setColor(1, .86f, .75f, alpha * intensity * effects * .65f);
            batch.draw(sigil, x - half, y - half, half, half, glyph, glyph, 1f, 1f, ambient * 48f);
        }
        int count = Math.round(18 * effects * intensity);
        for (int i = 0; i < count; i++) {
            float angle = ambient * (beat == Beat.SURPRISE ? 4.5f : 1.7f) + i * 2.39996f;
            float distance = beat == Beat.WIN ? Math.min(.26f, .09f + elapsed * .13f) : .08f + i * .004f;
            float rise = beat == Beat.WIN ? Math.min(.32f, elapsed * .18f) : 0f;
            float sparkle = (1f + MathUtils.sin(ambient * 7f + i)) * .5f;
            float red = beat == Beat.WARN || beat == Beat.DISAPPOINT || beat == Beat.WIN ? 1f : .78f;
            float green = beat == Beat.WARN || beat == Beat.DISAPPOINT ? .27f : .74f;
            float blue = beat == Beat.WIN ? .36f : .94f;
            batch.setColor(red, green, blue, alpha * intensity * (.22f + .56f * sparkle));
            float radius = 1f + sparkle * 1.5f;
            float px = x + MathUtils.cos(angle) * size * distance;
            float py = y + (MathUtils.sin(angle) * distance + rise) * size;
            batch.draw(pixel, px, py, radius, radius);
        }
    }
}
