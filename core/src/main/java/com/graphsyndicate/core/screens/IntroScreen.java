package com.graphsyndicate.core.screens;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.audio.AudioManager;
import com.graphsyndicate.core.navigation.ScreenId;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.core.ui.theme.Styles;

public final class IntroScreen extends BaseScreen {
    private static final float[] ENDS = {5, 11, 17, 23, 30, 35};
    private final Label caption;
    private float time;
    private int scene;
    private int dialogue = -1;
    private int soundedScene = -1;

    public IntroScreen(GraphSyndicateGame game) {
        super(game, true);
        var picture = new Picture();
        stage.addActor(picture);
        picture.setZIndex(1);
        root.bottom().padBottom(24);
        caption = UiText.body("", skin);
        root.add(caption).expandX().padRight(15);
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
        return switch (scene) {
            case 0, 1 -> AudioManager.Theme.SHOP;
            case 2, 3 -> AudioManager.Theme.ARCANA;
            case 4 -> AudioManager.Theme.BOSS;
            default -> AudioManager.Theme.MAIN;
        };
    }

    @Override public void render(float delta) {
        if (!game.navigator().hasPending()) time += Math.max(0f, delta);
        while (scene < ENDS.length - 1 && time >= ENDS[scene]) scene++;
        if (time >= ENDS[ENDS.length - 1]) finish();
        float local = time - (scene == 0 ? 0 : ENDS[scene - 1]);
        if (scene != soundedScene) {
            soundedScene = scene;
            switch (scene) {
                case 0 -> game.audio().play(AudioManager.Cue.INTRO_RAIN, 1f, 0f);
                case 1 -> {
                    game.audio().stop(AudioManager.Cue.INTRO_RAIN);
                    game.audio().play(AudioManager.Cue.CARD_SLIDE);
                }
                case 2, 4 -> game.audio().play(AudioManager.Cue.DOOR);
                case 3 -> game.audio().play(AudioManager.Cue.STACK);
                case 5 -> game.audio().play(AudioManager.Cue.TRANSITION);
                default -> { }
            }
        }
        int line = local < 3 ? 0 : 1;
        if (scene * 2 + line != dialogue) {
            dialogue = scene * 2 + line;
            caption.setText(switch (scene) {
                case 0 -> "Todo comenzó una noche cualquiera.";
                case 1 -> line == 0 ? "GRAPH SYNDICATE · Una invitación. Cincuenta fichas. Una oportunidad."
                        : "Dr. Humo · Sexpeda, ¿quién sabía que pasaríamos por aquí?";
                case 2 -> "Ninguno de los dos conocía aquel lugar.";
                case 3 -> line == 0 ? "Empiezan con cincuenta fichas."
                        : "Jueguen en las tres mesas y podrán desafiar al Oráculo.";
                case 4 -> line == 0 ? "La suerte les permitió entrar..." : "Solo la lógica les permitirá salir.";
                default -> "";
            });
        }
        super.render(delta);
    }

    private final class Picture extends Actor {
        private final TextureRegion pixel = skin.getRegion(Styles.WHITE);
        private final Label sign = UiText.heading("GRAPH SYNDICATE", skin);
        private final Label invitation = UiText.small("Una invitación. Cincuenta fichas.\nUna oportunidad.", skin);
        private final Label tables = UiText.accent("RULETA     ·     PÓKER     ·     BLACKJACK", skin);

        Picture() {
            setTouchable(Touchable.disabled);
            invitation.setAlignment(com.badlogic.gdx.utils.Align.center);
        }

        @Override public void draw(Batch batch, float parentAlpha) {
            float w = stage.getWidth(), h = stage.getHeight();
            float t = time - (scene == 0 ? 0 : ENDS[scene - 1]);
            float center = w / 2;
            float floor = h * .27f;
            float packed = batch.getPackedColor();
            if (scene < 3) {
                box(batch, "101527", 0, 0, w, h);
                for (int layer = 0; layer < 2; layer++) {
                    for (int i = -1; i < 18; i++) {
                        float x = i * w / 15f - (t * (layer + 1) * 8) % (w / 15);
                        float height = h * (.23f + ((i + 21) * 17 % 13) * .018f);
                        float base = floor + (1 - layer) * 55;
                        box(batch, layer == 0 ? "22243d" : "32223d", x, base, w / 16, height);
                        for (int j = 0; j < 7; j++) {
                            if ((j + i + (int) (t * 2)) % 5 != 0)
                                box(batch, i % 2 == 0 ? "b1527e" : "417a97", x + 12, base + 20 + j * 16, 13, 5);
                        }
                    }
                }
                box(batch, "211d31", 0, 0, w, floor);
                for (int i = 0; i < 85; i++) {
                    float x = (i * 127f + 23) % w;
                    float y = (i * 61f + h * 4 - time * 195 % h) % h;
                    box(batch, y < floor ? "4a3552" : "7491ab", x, y, y < floor ? 16 : 2, y < floor ? 2 : 12);
                }
            }
            if (scene == 2 || scene == 4) {
                float gap = 190 * MathUtils.clamp(scene == 2 ? (t - 2) / 3 : 1 - t / 3, 0, 1);
                box(batch, "694c42", center - 220, floor, 440, h * .54f);
                box(batch, "241727", center - 204, floor + 8, 408, h * .49f);
                if (scene == 2) {
                    batch.setColor(Color.WHITE);
                    batch.draw(skin.getRegion("salon"), center - 204, floor + 8, 408, h * .49f);
                }
                box(batch, "ab7840", center - 204, floor + 8, 200 - gap, h * .49f);
                box(batch, "ab7840", center + 4 + gap, floor + 8, 200 - gap, h * .49f);
                if (scene == 2 && (t > 1.7 || (int) (t * 12) % 3 == 0))
                    drawSign(batch, center, floor + h * .49f);
            }
            if (scene < 5) {
                float walk = scene == 0 ? (t - 2.5f) * 76 : scene == 2 ? (t - 3) * 32 : 0;
                float x = center + walk - (scene >= 3 ? w * .29f : 105);
                float bob = scene == 0 || scene == 2 ? Math.abs(MathUtils.sin(t * 11)) * 7 : MathUtils.sin(t * 2) * 2;
                sprite(batch, game.characterArt().region("sexpeda/cuerpo"), x, floor - 16 + bob, 225);
                sprite(batch, game.characterArt().region("humo/cuerpo"), x + 152, floor - 16 - bob, 225);
                sprite(batch, game.characterArt().frame("gato/caminar", t, .16f, true), x + 188, floor - 27, 50);
                sprite(batch, game.characterArt().region("tato/sentado"), x - 55, floor - 30 + bob, 66);
            }
            if (scene == 1) {
                float width = 185 + 335 * MathUtils.clamp((t - .5f) / 3, 0, 1);
                float y = h * .64f + MathUtils.sin(t * 3) * 11;
                box(batch, "bb894f", center - width / 2, y, width, 114);
                box(batch, "171323", center - width / 2 + 4, y + 4, width - 8, 106);
                drawSign(batch, center, y + 60);
                if (width > invitation.getPrefWidth() + 30) drawLabel(batch, invitation, center, y + 15);
            }
            if (scene == 3) {
                sprite(batch, game.characterArt().region("taquilla/owner-deal"), center + 115, floor + 55, 305);
                box(batch, "81523c", center - 30, floor + 35, w * .46f, 69);
                box(batch, "c89659", center - 30, floor + 96, w * .46f, 8);
                for (int i = 0; i < 12; i++) {
                    float fall = Math.max(0, t - .6f - i * .11f);
                    sprite(batch, skin.getRegion(Styles.CHIP), center + 72 + 20 * i,
                            floor + 105 + Math.max(0, 135 - fall * fall * 590), 24);
                }
                drawLabel(batch, tables, center + 180, floor + 56);
            }
            if (scene == 4) {
                box(batch, "25122c", center + 14, floor + 14, w * .42f, h * .55f);
                for (int i = 0; i < 17; i++)
                    box(batch, "401c48", center + 20 + i * w / 43, floor + 14, 7, h * .55f);
                sprite(batch, skin.getRegion("dealer-oracle"), center + w * .18f, floor + 21, h * .57f);
                float pulse = 14 + t * 4 + MathUtils.sin(t * 5) * 4;
                box(batch, "aa6ee2", center + w * .18f - pulse / 2, floor + 43, pulse, pulse);
            }
            if (scene == 5) {
                sprite(batch, skin.getRegion("logo"), center, h * .24f, h * .58f);
                for (int i = 0; i < 48; i++) {
                    float x = (i * 173) % w;
                    float y = (i * 41 + t * (13 + i % 5)) % h;
                    box(batch, i % 3 == 0 ? "ffe19a" : "a5774e", x, y, 2 + i % 4, 2 + i % 4);
                }
                for (int i = 0; i < 5; i++) {
                    sprite(batch, skin.getRegion(i % 2 == 0 ? Styles.CHIP : Styles.CARD_BACK),
                            w * (.17f + .16f * i), floor + 20 + MathUtils.sin(t * 2 + i) * 22, 42);
                }
            }
            float fade = 1 - MathUtils.clamp(Math.min(t, ENDS[scene] - time) / .38f, 0, 1);
            batch.setColor(0, 0, 0, fade);
            batch.draw(pixel, 0, 0, w, h);
            batch.setColor(0.04f, .04f, .09f, .88f);
            batch.draw(pixel, 0, 0, w, 82);
            batch.setPackedColor(packed);
        }

        private void drawSign(Batch batch, float center, float y) {
            drawLabel(batch, sign, center, y);
        }

        private void drawLabel(Batch batch, Label label, float center, float y) {
            label.pack();
            label.setPosition(center - label.getWidth() / 2, y);
            batch.setColor(Color.WHITE);
            label.draw(batch, 1);
        }

        private void sprite(Batch batch, TextureRegion region, float center, float y, float height) {
            if (region == null) return;
            float width = height * region.getRegionWidth() / region.getRegionHeight();
            batch.setColor(Color.WHITE);
            batch.draw(region, center - width / 2, y, width, height);
        }

        private void box(Batch batch, String color, float x, float y, float width, float height) {
            batch.setColor(Color.valueOf(color));
            batch.draw(pixel, x, y, width, height);
        }
    }
}
