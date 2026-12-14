package com.graphsyndicate.core.screens;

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
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.Panel;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.core.ui.theme.Styles;

/** Presenta la expulsión una vez que la sesión ya se cerró. */
final class CasinoEjection extends Panel {
    private static final float[] MARKS = {1.2f, 2.65f, 3.65f, 4.32f, 4.86f, 6.9f};
    private static final String[] LINES = {
            "Encargado · «Se acabaron las apuestas»",
            "«La salida queda por aquí»",
            "Las puertas se abren.",
            "",
            "«Bueno… al menos la salida era gratis»",
            "El casino cierra la puerta."
    };

    private final GraphSyndicateGame game;
    private final Runnable done;
    private final Label caption;
    private float time;
    private int phase = -1;
    private boolean completed;

    CasinoEjection(GraphSyndicateGame game, boolean analyst, Runnable done) {
        super(game.skin(), Look.DARK);
        this.game = game;
        this.done = done;
        pad(14);
        add(UiText.heading("FUERA DEL CASINO", game.skin())).padBottom(8).row();
        add(new Shot(new CinematicArt(game.skin()), analyst)).size(1310, 590).row();
        caption = UiText.body(LINES[0], game.skin());
        add(caption).height(38).row();
        add(new CasinoButton("Omitir escena", CasinoButton.Variant.SECONDARY, game.skin(), this::finish))
                .minWidth(195).height(42);
        game.audio().setMusicMix(MusicMix.CHIPS);
    }

    @Override public void act(float delta) {
        super.act(delta);
        if (completed) return;
        time += Math.max(0, delta);
        int next = 0;
        while (next < MARKS.length && time >= MARKS[next]) next++;
        if (next >= MARKS.length) {
            finish();
            return;
        }
        if (phase == next) return;
        phase = next;
        caption.setText(LINES[phase]);
        switch (phase) {
            case 0 -> game.audio().play(Cue.LOSS);
            case 1 -> game.audio().play(Cue.DIALOGUE);
            case 2, 5 -> game.audio().play(Cue.DOOR);
            case 3 -> game.audio().play(Cue.CARD_SLIDE);
            case 4 -> game.audio().play(Cue.COLLISION);
            default -> { }
        }
    }

    private void finish() {
        if (completed) return;
        completed = true;
        game.audio().setMusicMix(MusicMix.NORMAL);
        done.run();
    }

    private static float easing(float time, float start, float span) {
        return Interpolation.smoother.apply(MathUtils.clamp((time - start) / span, 0, 1));
    }

    private final class Shot extends Widget {
        private final TextureRegion salon;
        private final TextureRegion street;
        private final TextureRegion leftDoor;
        private final TextureRegion rightDoor;
        private final TextureRegion[] escort;
        private final TextureRegion[] landing;
        private final TextureRegion pixel = game.skin().getRegion(Styles.WHITE);

        Shot(CinematicArt art, boolean analyst) {
            salon = art.image("salon");
            street = art.image("salida");
            var doors = art.image("puertas");
            int half = doors.getRegionWidth() / 2;
            leftDoor = new TextureRegion(doors, 0, 0, half, doors.getRegionHeight());
            rightDoor = new TextureRegion(doors, half, 0, half, doors.getRegionHeight());
            escort = tiles(art.image("escolta"), 4)[analyst ? 1 : 0];
            landing = tiles(art.image("aterrizaje"), 3)[analyst ? 1 : 0];
            setTouchable(Touchable.disabled);
        }

        private TextureRegion[][] tiles(TextureRegion sheet, int columns) {
            int size = sheet.getRegionWidth() / columns;
            return sheet.split(size, sheet.getRegionHeight() / 2);
        }

        @Override public void draw(Batch batch, float parentAlpha) {
            float x = getX(), y = getY(), w = getWidth(), h = getHeight();
            float packed = batch.getPackedColor();
            boolean inside = time < MARKS[1];
            batch.setColor(1, 1, 1, parentAlpha);
            CinematicArt.cover(batch, inside ? salon : street, x, y, w, h);
            if (inside) {
                float carry = easing(time, .85f, 1.7f);
                float lift = easing(time, .8f, .40f);
                CinematicArt.fit(batch, escort[time < .93f ? 0 : 1], x + w * (.42f - carry * .27f),
                        y + h * (.07f + lift * .025f) + MathUtils.sin(time * 18) * carry * 3,
                        w * .46f, h * .82f);
            } else {
                float open = easing(time, MARKS[1], .8f) * (1 - easing(time, 5.34f, 1.16f));
                float doorway = x + w * .224f;
                float panelWidth = w * .070f;
                float doorHeight = h * .62f;
                float leafWidth = panelWidth * (1f - open * .93f);
                float edgeOffset = panelWidth * .11f * open;
                batch.draw(leftDoor, doorway - panelWidth - edgeOffset, y + h * .315f, leafWidth, doorHeight);
                batch.draw(rightDoor, doorway + panelWidth - leafWidth + edgeOffset, y + h * .315f, leafWidth, doorHeight);
                drawDeparture(batch, x, y, w, h, open);
            }
            batch.setPackedColor(packed);
        }

        private void drawDeparture(Batch batch, float x, float y, float w, float h, float open) {
            if (time < MARKS[3]) {
                if (time < MARKS[2] && open < .52f) return;
                float approach = easing(time, MARKS[1] + .3f, .58f);
                int frame = time < MARKS[2] ? 1 : 2;
                batch.setColor(1, 1, 1, 1);
                CinematicArt.fit(batch, escort[frame], x + w * (.21f + .19f * approach), y + h * .09f,
                        w * .41f, h * .76f);
                if (time >= MARKS[2]) {
                    float p = MathUtils.clamp((time - MARKS[2]) / (MARKS[3] - MARKS[2]), 0, 1);
                    var thrown = escort[3];
                    float size = h * .45f;
                    float left = x + w * (.37f + .38f * p) - size / 2;
                    float bottom = y + h * (.07f + .23f * (1f - p) + .32f * MathUtils.sin(p * MathUtils.PI));
                    batch.draw(thrown, left, bottom, size / 2, size / 2, size, size, 1, 1, -24 + p * 54);
                }
            } else {
                float skid = easing(time, MARKS[3], .36f);
                int frame = time < MARKS[3] + .19f ? 0 : time < 5.65f ? 1 : 2;
                CinematicArt.fit(batch, landing[frame], x + w * (.75f + .075f * skid), y + h * .07f,
                        w * .27f, h * .43f);
                float dust = Math.max(0, 1 - (time - MARKS[3]) / .55f);
                int count = Math.round(12 * game.settings().get(Level.PARTICLES));
                for (int i = 0; i < count && dust > 0; i++) {
                    float angle = i * 2.39996f;
                    batch.setColor(.87f, .71f, .65f, dust * .70f);
                    batch.draw(pixel, x + w * .76f + MathUtils.cos(angle) * 92 * (1 - dust),
                            y + h * .09f + Math.abs(MathUtils.sin(angle)) * 42 * (1 - dust), 3, 3);
                }
            }
        }
    }
}
