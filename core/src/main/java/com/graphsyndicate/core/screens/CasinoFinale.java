package com.graphsyndicate.core.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.audio.AudioManager.Cue;
import com.graphsyndicate.core.audio.AudioManager.MusicMix;
import com.graphsyndicate.core.audio.AvSettings.Level;
import com.graphsyndicate.core.session.SessionController;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.Panel;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.core.ui.theme.Styles;

/** Celebra la victoria ya confirmada por el dominio antes de abrir el resumen. */
final class CasinoFinale extends Panel {
    private static final float[] BEATS = {1.05f, 2.8f, 4.15f, 7.25f};
    private final GraphSyndicateGame game;
    private final Runnable done;
    private final Label speech;
    private final boolean analyst;
    private float elapsed;
    private int beat = -1;
    private boolean completed;

    CasinoFinale(GraphSyndicateGame game, SessionController session, Runnable done) {
        super(game.skin(), Look.DARK);
        this.game = game;
        this.done = done;
        analyst = session.character() != null && session.character().hasCat();
        pad(14);
        add(new VictoryScene(new CinematicArt(game.skin()))).size(1310, 590).row();
        speech = UiText.accent("El Oráculo reconoce tu victoria.", game.skin());
        add(speech).height(36).row();
        add(new CasinoButton("Omitir escena", CasinoButton.Variant.SECONDARY, game.skin(), this::finish))
                .height(42).minWidth(195);
        game.audio().setMusicMix(MusicMix.CHIPS);
    }

    @Override public void act(float delta) {
        super.act(delta);
        if (completed) return;
        elapsed += Math.max(0f, delta);
        int next = 0;
        while (next < BEATS.length && elapsed >= BEATS[next]) next++;
        if (next >= BEATS.length) {
            finish();
            return;
        }
        if (next == beat) return;
        beat = next;
        switch (beat) {
            case 0 -> game.audio().play(Cue.DIALOGUE);
            case 1 -> {
                game.audio().play(Cue.CASINO_TRIUMPH, 1f, 0f);
                speech.setText(analyst ? "Dr. Humo · «No fue suerte, Luke»" : "Sexpeda · «¡Lo logramos, Tato!»");
            }
            case 2 -> {
                game.audio().play(Cue.STACK, 1.15f, 0f);
                speech.setText("El casino se rinde ante tu lógica.");
            }
            default -> speech.setText("Conquistaste el Oráculo.");
        }
    }

    private void finish() {
        if (completed) return;
        completed = true;
        game.audio().stop(Cue.CASINO_TRIUMPH);
        game.audio().setMusicMix(MusicMix.NORMAL);
        done.run();
    }

    private final class VictoryScene extends Widget {
        private static final Color GOLD = Color.valueOf("FFE098");
        private static final Color[] COLORS = {GOLD, Color.valueOf("E885B5"),
                Color.valueOf("70E2C8"), Color.valueOf("AC8BE8")};
        private final TextureRegion salon;
        private final TextureRegion medal;
        private final TextureRegion[] poses;
        private final TextureRegion pixel = game.skin().getRegion(Styles.WHITE);
        private final TextureRegion light;
        private final Label title = UiText.title("VICTORIA", game.skin());
        private final Label shadow = UiText.title("VICTORIA", game.skin());

        VictoryScene(CinematicArt art) {
            salon = art.image("salon-victoria");
            medal = art.image("medalla-victoria");
            light = art.image("niebla");
            var actors = art.image("festejo");
            poses = actors.split(actors.getRegionWidth() / 3, actors.getRegionHeight() / 2)[analyst ? 1 : 0];
            title.setColor(GOLD);
            shadow.setColor(.13f, .025f, .14f, 1f);
            setTouchable(Touchable.disabled);
            setName("Cinemática de victoria");
        }

        @Override public void draw(Batch batch, float parentAlpha) {
            float x = getX(), y = getY(), w = getWidth(), h = getHeight();
            float cx = x + w * .5f;
            float packed = batch.getPackedColor();
            batch.setColor(1, 1, 1, parentAlpha);
            CinematicArt.cover(batch, salon, x, y, w, h);
            float since = Math.max(0, elapsed - BEATS[0]);
            float appear = Interpolation.pow3Out.apply(MathUtils.clamp(since / .46f, 0, 1));
            if (appear > 0) {
                batch.setColor(1f, .72f, .52f, .25f * appear);
                batch.draw(light, x + w * .20f, y + h * .27f, w * .60f, h * .48f);
                batch.setColor(1, 1, 1, appear);
                float trophy = h * (.27f + .024f * MathUtils.sin(since * 3f));
                CinematicArt.fit(batch, medal, cx, y + h * .50f, trophy, trophy);
            }
            float jump = MathUtils.clamp((since - .10f) / .83f, 0, 1);
            int pose = since < .12f ? 0 : jump < .97f ? 1 : 2;
            float lift = pose == 1 ? h * .13f * MathUtils.sin(jump * MathUtils.PI) : 0f;
            batch.setColor(1, 1, 1, 1);
            CinematicArt.fit(batch, poses[pose], cx, y + h * .03f + lift, w * .46f, h * .50f);
            if (appear > 0) {
                confetti(batch, x, y, w, h, since);
                float scale = h / 72f * (.89f + .11f * appear + .035f * MathUtils.sin(since * 7f));
                title.setFontScale(scale);
                shadow.setFontScale(scale);
                title.pack();
                shadow.pack();
                float baseline = y + h * (.78f + .09f * (1 - appear));
                shadow.setPosition(cx - shadow.getWidth() / 2f + 4f, baseline - 4f);
                title.setPosition(cx - title.getWidth() / 2f, baseline);
                shadow.draw(batch, appear);
                title.draw(batch, appear);
            }
            batch.setPackedColor(packed);
        }

        private void confetti(Batch batch, float x, float y, float w, float h, float since) {
            int count = Math.round(105 * game.settings().get(Level.PARTICLES));
            for (int i = 0; i < count; i++) {
                float age = since - i % 4 * 1.08f - i / 4 * .025f;
                if (age < 0 || age > 2.1f) continue;
                float side = i % 2 == 0 ? -1f : 1f;
                float px = x + w * (.50f + side * (.045f + i % 16 * .023f) * age);
                float py = y + h * (.22f + age * (.75f + i % 13 * .006f) - .38f * age * age);
                Color color = COLORS[i % COLORS.length];
                batch.setColor(color.r, color.g, color.b, Math.min(.95f, (2.1f - age) * 2f));
                batch.draw(pixel, px, py, 4f, 7f, 8f, 15f, 1f, 1f,
                        i * 23f + age * 205f);
            }
        }
    }
}
