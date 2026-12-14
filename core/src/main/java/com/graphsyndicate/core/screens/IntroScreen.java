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
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.audio.AudioManager;
import com.graphsyndicate.core.audio.AvSettings.Level;
import com.graphsyndicate.core.navigation.ScreenId;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.core.ui.theme.Styles;

public final class IntroScreen extends BaseScreen {
    private static final float[] ENDS = {3.25f, 6.35f, 11.6f};
    private static final String[] CAPTIONS = {
            "Una invitación. Cincuenta fichas.",
            "Tres mesas abren el camino al Oráculo.",
            "La suerte abre la puerta. La lógica te deja salir."
    };
    private final Label caption;
    private float time;
    private int scene;
    private int soundedScene = -1;

    public IntroScreen(GraphSyndicateGame game) {
        super(game);
        var picture = new Picture(new CinematicArt(skin));
        stage.addActor(picture);
        picture.setZIndex(1);
        root.bottom().pad(28, 36, 24, 36);
        caption = UiText.wrap(UiText.body(CAPTIONS[0], skin));
        root.add(caption).growX().padRight(18);
        root.add(new CasinoButton("Omitir", CasinoButton.Variant.SECONDARY, skin, this::finish)).size(130, 42);
        stage.addListener(new InputListener() {
            @Override public boolean keyDown(InputEvent event, int keycode) {
                if (keycode == Input.Keys.ESCAPE || keycode == Input.Keys.ENTER || keycode == Input.Keys.SPACE) {
                    finish();
                    return true;
                }
                if (keycode == Input.Keys.RIGHT && !game.navigator().hasPending()) {
                    time = ENDS[scene];
                    return true;
                }
                return false;
            }
        });
    }

    @Override public void hide() {
        game.audio().stop(AudioManager.Cue.INTRO_RAIN);
        super.hide();
    }

    private void finish() {
        if (!game.navigator().hasPending()) goTo(ScreenId.MAIN_MENU);
    }

    public AudioManager.Theme musicTheme() {
        return scene == 0 ? AudioManager.Theme.SHOP : AudioManager.Theme.MAIN;
    }

    @Override public void render(float delta) {
        if (!game.navigator().hasPending()) time += Math.max(0f, delta);
        while (scene < ENDS.length - 1 && time >= ENDS[scene]) scene++;
        if (time >= ENDS[ENDS.length - 1]) finish();
        if (scene != soundedScene) {
            soundedScene = scene;
            caption.setText(CAPTIONS[scene]);
            if (scene == 0) game.audio().play(AudioManager.Cue.INTRO_RAIN);
            else {
                game.audio().stop(AudioManager.Cue.INTRO_RAIN);
                game.audio().play(scene == 1 ? AudioManager.Cue.DOOR : AudioManager.Cue.CARD_FLIP);
            }
        }
        super.render(delta);
    }

    private final class Picture extends Actor {
        private final TextureRegion[] locations;
        private final TextureRegion cardBack;
        private final TextureRegion cardFace;
        private final TextureRegion chip;
        private final TextureRegion curtain;
        private final TextureRegion smoke;
        private final TextureRegion plaque;
        private final TextureRegion pixel = skin.getRegion(Styles.WHITE);
        private final Label title = UiText.title("GRAPH SYNDICATE", skin);

        Picture(CinematicArt art) {
            locations = new TextureRegion[]{art.image("fachada"), art.image("salon"), art.image("tapete")};
            cardBack = art.image("dorso");
            cardFace = art.image("naipe");
            chip = art.image("ficha");
            curtain = art.image("cortina");
            smoke = art.image("niebla");
            plaque = art.image("placa");
            title.setFontScale(1.36f);
            title.setColor(com.graphsyndicate.core.ui.theme.Theme.GOLD);
            title.pack();
            setTouchable(Touchable.disabled);
        }

        @Override public void draw(Batch batch, float parentAlpha) {
            float w = stage.getWidth(), h = stage.getHeight();
            float local = time - (scene == 0 ? 0 : ENDS[scene - 1]);
            float t = game.ambientMotion() ? local : (scene == 2 ? 2.7f : 2.4f);
            float original = batch.getPackedColor();
            batch.setColor(1, 1, 1, 1);
            CinematicArt.cover(batch, locations[scene], 0, 0, w, h);
            switch (scene) {
                case 0 -> rain(batch, w, h, t);
                case 1 -> openCurtains(batch, w, h, t);
                default -> revealTitle(batch, w, h, t);
            }
            float mask = game.ambientMotion()
                    ? .68f * (1f - MathUtils.clamp(Math.min(local, ENDS[scene] - time) / .28f, 0, 1))
                    : 0f;
            batch.setColor(.04f, .028f, .075f, mask);
            batch.draw(pixel, 0, 0, w, h);
            batch.setColor(.03f, .02f, .06f, .92f);
            batch.draw(pixel, 0, 0, w, 94);
            batch.setPackedColor(original);
        }

        private void rain(Batch batch, float w, float h, float t) {
            float particles = game.settings().get(Level.PARTICLES);
            if (game.ambientMotion()) {
                int drops = Math.round(90 * particles);
                batch.setColor(.60f, .76f, .88f, .33f);
                for (int i = 0; i < drops; i++) {
                    float x = (i * 173f + w * 2 - t * 96) % w;
                    float y = (i * 211f + h * 4 - t * 460) % h;
                    batch.draw(pixel, x, y, 1.4f, 13 + i % 12);
                }
            }
            batch.setColor(.92f, .62f, .78f, .26f * particles);
            batch.draw(smoke, w * .03f + t * 38f, h * .12f, w * .49f, h * .29f);
        }

        private void openCurtains(Batch batch, float w, float h, float t) {
            float opening = Interpolation.pow3Out.apply(MathUtils.clamp(t / 1.7f, 0, 1));
            batch.setColor(1, .89f, .91f, 1);
            float width = w * .28f;
            float offset = opening * w * .20f;
            batch.draw(curtain, -offset, 0, width, h);
            batch.draw(curtain, w + offset, 0, -width, h);
            float glow = (1f - opening) * .28f;
            batch.setColor(1, .68f, .32f, glow);
            batch.draw(smoke, w * .20f, h * .40f, w * .60f, h * .43f);
        }

        private void revealTitle(Batch batch, float w, float h, float t) {
            float opening = Interpolation.pow3Out.apply(MathUtils.clamp((t - .65f) / 1.15f, 0, 1));
            batch.setColor(1, .86f, .67f, .30f * opening * game.settings().get(Level.PARTICLES));
            batch.draw(smoke, w * .11f + 25 * t, h * .25f, w * .72f, h * .45f);
            if (opening > 0) {
                batch.setColor(1, 1, 1, opening);
                CinematicArt.fit(batch, plaque, w * .5f, h * .34f, w * .69f, h * .37f);
                title.setPosition((w - title.getWidth()) / 2f, h * .49f);
                title.draw(batch, opening);
            }
            for (int i = 0; i < 4; i++) {
                float p = MathUtils.clamp((t - i * .11f) / (1.55f + i * .12f), 0, 1);
                float x = w * (.50f + (i - 1.5f) * (.11f + .14f * p));
                float y = h * (.20f + .34f * MathUtils.sin(p * MathUtils.PI) + i * .025f);
                float turn = MathUtils.cos(p * MathUtils.PI2 + i);
                float sw = h * .12f * Math.max(.12f, Math.abs(turn));
                batch.setColor(1, 1, 1, 1);
                batch.draw(turn < 0 ? cardBack : cardFace, x - sw / 2, y, sw / 2, h * .08f,
                        sw, h * .16f, 1, 1, (i - 1.5f) * 17 + p * 160);
            }
            for (int i = 0; i < 5; i++) {
                float p = MathUtils.clamp((t - .15f - i * .12f) / .9f, 0, 1);
                float size = h * .05f;
                float y = h * (.17f + MathUtils.sin(p * MathUtils.PI) * .22f);
                float x = w * (.22f + i * .14f);
                batch.draw(chip, x, y, size / 2, size / 2, size, size,
                        1, .55f + .45f * Math.abs(MathUtils.cos(p * MathUtils.PI2)), p * 265);
            }
        }
    }
}
