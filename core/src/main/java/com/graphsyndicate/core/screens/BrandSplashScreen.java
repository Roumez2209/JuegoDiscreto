package com.graphsyndicate.core.screens;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.audio.AudioManager.Cue;
import com.graphsyndicate.core.audio.AvSettings.Level;
import com.graphsyndicate.core.navigation.ScreenId;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.theme.Styles;
/** Presentación del emblema, separada de la introducción narrativa. */
public final class BrandSplashScreen extends BaseScreen {
    private static final float DURATION = 4.45f;
    private static final float REVEAL_TIME = 2.56f;
    private static final float LANDING = .9f;
    private float time;
    private boolean sounded;

    public BrandSplashScreen(GraphSyndicateGame game) {
        super(game);
        var scene = new Emblem();
        stage.addActor(scene);
        scene.setZIndex(1);
        root.bottom().right().pad(28);
        root.add(new CasinoButton("Omitir", CasinoButton.Variant.SECONDARY, skin, this::finish)).size(130, 42);
        stage.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { finish(); }
        });
        stage.addListener(new InputListener() {
            @Override public boolean keyDown(InputEvent event, int keycode) {
                if (keycode == Input.Keys.ESCAPE || keycode == Input.Keys.ENTER || keycode == Input.Keys.SPACE) {
                    finish();
                    return true;
                }
                return false;
            }
        });
    }

    @Override public void render(float delta) {
        if (!game.navigator().hasPending()) {
            time += Math.max(0, delta);
            if (!sounded && time >= (game.ambientMotion() ? LANDING : .08f)) {
                sounded = true;
                game.audio().play(Cue.BRAND_REVEAL, 1f, 0f);
            }
            if (time >= (game.ambientMotion() ? DURATION : 1.35f)) finish();
        }
        super.render(delta);
    }

    @Override public void hide() {
        game.audio().stop(Cue.BRAND_REVEAL);
        super.hide();
    }

    private void finish() {
        if (!game.navigator().hasPending()) goTo(ScreenId.INTRO);
    }

    private final class Emblem extends Actor {
        private final TextureRegion face = BrandArt.image(skin, "icon-512");
        private final TextureRegion mark = BrandArt.image(skin, "emblema");
        private final TextureRegion pixel = skin.getRegion(Styles.WHITE);
        private final Label authors = new Label("by Roumez and Kamikazee", skin, Styles.LABEL_HEADING);

        Emblem() {
            setTouchable(Touchable.disabled);
            authors.setAlignment(Align.center);
        }

        @Override public void draw(Batch batch, float parentAlpha) {
            float w = stage.getWidth(), h = stage.getHeight();
            float t = game.ambientMotion() ? time : 3.5f;
            float size = Math.min(w * .64f, h * .53f);
            float cx = w * .5f;
            float bottom = h * .365f;
            float packed = batch.getPackedColor();
            batch.setColor(.025f, .040f, .040f, 1f);
            batch.draw(pixel, 0, 0, w, h);
            if (game.ambientMotion()) dust(batch, w, h, t);
            if (t < REVEAL_TIME) {
                float fall = Math.min(1f, t / LANDING);
                float bounce = MathUtils.clamp((t - LANDING) / .36f, 0f, 1f);
                // La caída acelera hasta el centro. El rebote termina en esa misma posición.
                float y = MathUtils.lerp(h, (h - size) / 2f, fall * fall);
                y += h * .065f * 4f * bounce * (1f - bounce);
                float turn = 1f - ease(t, REVEAL_TIME - .44f, .44f) * .94f;
                batch.setColor(1, 1, 1, 1);
                batch.draw(face, cx - size * turn / 2f, y, size * turn, size);
            } else {
                float reveal = ease(t, REVEAL_TIME, .42f);
                float aspect = (float) mark.getRegionWidth() / mark.getRegionHeight();
                float logoHeight = Math.min(h * .66f, w * .84f / aspect);
                float logoWidth = logoHeight * aspect * (.06f + .94f * reveal);
                float logoY = h * .205f;
                batch.setColor(1, 1, 1, 1);
                batch.draw(mark, cx - logoWidth / 2f, logoY, logoWidth, logoHeight);
                if (game.ambientMotion()) shine(batch, cx, bottom, size, t);
                float bylineHeight = authors.getPrefHeight();
                authors.setBounds(0, logoY - bylineHeight - 16f, w, bylineHeight);
                authors.draw(batch, ease(t, 2.94f, .35f) * parentAlpha);
            }
            batch.setPackedColor(packed);
        }

        private void dust(Batch batch, float w, float h, float t) {
            int count = Math.round(65 * game.settings().get(Level.PARTICLES));
            for (int i = 0; i < count; i++) {
                float pulse = Math.max(0f, MathUtils.sin(t * 2f + i * 1.71f)) * Math.min(1f, t * 2f);
                float x = ((i * 331f + t * (13f + i % 9)) % w);
                float y = ((i * 113f + t * (12f + i % 7)) % h);
                batch.setColor(.97f, .66f, .28f, pulse * .65f);
                batch.draw(pixel, x, y, 2f + i % 3, 2f + i % 3);
            }
        }

        private void shine(Batch batch, float cx, float bottom, float size, float t) {
            float p = (t - 3.18f) / .64f;
            if (p <= 0 || p >= 1) return;
            float x = cx + (p - .50f) * size * .75f;
            float y = bottom + size * (.65f + .16f * p);
            float glare = MathUtils.sin(p * MathUtils.PI);
            batch.setColor(1f, .89f, .54f, glare * .90f);
            batch.draw(pixel, x - 28f * glare, y - 2f, 56f * glare, 4f);
            batch.draw(pixel, x - 2f, y - 14f * glare, 4f, 28f * glare);
        }
    }

    private static float ease(float time, float start, float duration) {
        return Interpolation.pow2Out.apply(MathUtils.clamp((time - start) / duration, 0, 1));
    }
}
