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
import com.graphsyndicate.domain.map.Vertex;

import java.util.ArrayList;
import java.util.List;

/** Presentación del emblema, separada de la introducción narrativa. */
public final class BrandSplashScreen extends BaseScreen {
    private static final float DURATION = 4.45f;
    private static final float REVEAL_TIME = 2.56f;
    private static final float[] X = {.50f, .50f, .285f, .715f, .50f, .50f};
    private static final float[] Y = {.745f, .59f, .465f, .465f, .25f, .425f};
    private final List<Edge> edges;
    private float time;
    private boolean sounded;

    public BrandSplashScreen(GraphSyndicateGame game) {
        super(game);
        edges = presentationEdges(game);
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
            if (!sounded && time >= (game.ambientMotion() ? REVEAL_TIME : .08f)) {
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

    private record Edge(int from, int to) {}

    // Se conserva la conectividad entre vértices distintos. Las direcciones y los lazos quedan en el mapa.
    private static List<Edge> presentationEdges(GraphSyndicateGame game) {
        var vertices = Vertex.values();
        var result = new ArrayList<Edge>();
        for (int from = 0; from < vertices.length; from++) {
            for (int to = from + 1; to < vertices.length; to++) {
                if (game.graph().existsEdge(vertices[from], vertices[to])
                        || game.graph().existsEdge(vertices[to], vertices[from])) {
                    result.add(new Edge(from, to));
                }
            }
        }
        return List.copyOf(result);
    }

    private final class Emblem extends Actor {
        private final TextureRegion face = BrandArt.image(skin, "ficha-base");
        private final TextureRegion mark = BrandArt.image(skin, "isotipo");
        private final TextureRegion name = BrandArt.image(skin, "nombre");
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
                float reveal = ease(t, 1.47f, .52f);
                float turn = 1f - ease(t, 2.12f, .44f) * .94f;
                if (reveal > 0f) {
                    batch.setColor(1f, 1f, 1f, reveal);
                    batch.draw(face, cx - size * turn / 2f, bottom, size * turn, size);
                }
                network(batch, cx, bottom, size, t, turn);
            } else {
                float turn = .06f + .94f * ease(t, REVEAL_TIME, .42f);
                batch.setColor(1, 1, 1, 1);
                batch.draw(mark, cx - size * turn / 2f, bottom, size * turn, size);
            }
            float lettering = ease(t, 2.74f, .47f);
            if (lettering > 0f) {
                float nameWidth = Math.min(w * .78f, size * 2.06f);
                float nameHeight = nameWidth * name.getRegionHeight() / name.getRegionWidth();
                float nameY = h * .205f - (1f - lettering) * 17f;
                batch.setColor(1, 1, 1, lettering);
                batch.draw(name, cx - nameWidth / 2, nameY, nameWidth, nameHeight);
                if (game.ambientMotion()) shine(batch, cx, bottom, size, t);
                float bylineHeight = authors.getPrefHeight();
                authors.setBounds(0, nameY - bylineHeight - 16f, w, bylineHeight);
                authors.draw(batch, ease(t, 2.94f, .35f) * parentAlpha);
            }
            batch.setPackedColor(packed);
        }

        private void network(Batch batch, float cx, float bottom, float size, float t, float turn) {
            for (int i = 0; i < edges.size(); i++) {
                Edge edge = edges.get(i);
                float completion = ease(t, 1.04f + i * .075f, .32f);
                if (completion <= 0f) continue;
                float x = cx + (X[edge.from] - .5f) * size * turn;
                float y = bottom + Y[edge.from] * size;
                float dx = (X[edge.to] - X[edge.from]) * size * turn * completion;
                float dy = (Y[edge.to] - Y[edge.from]) * size * completion;
                batch.setColor(.94f, .67f, .32f, .88f);
                batch.draw(pixel, x, y - 2.5f, 0, 2.5f, (float) Math.hypot(dx, dy), 5f,
                        1, 1, MathUtils.atan2(dy, dx) * MathUtils.radiansToDegrees);
            }
            for (int i = 0; i < X.length; i++) {
                float bloom = ease(t, .36f + i * .115f, .29f);
                if (bloom <= 0f) continue;
                float x = cx + (X[i] - .5f) * size * turn;
                float y = bottom + Y[i] * size;
                float r = size * .014f * bloom;
                batch.setColor(1f, .85f, .52f, .92f);
                batch.draw(pixel, x - r, y - r, r, r, r * 2f, r * 2f, 1, 1, 45f);
            }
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
