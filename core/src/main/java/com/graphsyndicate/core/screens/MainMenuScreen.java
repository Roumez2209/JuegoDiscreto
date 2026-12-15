package com.graphsyndicate.core.screens;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Scaling;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.navigation.ScreenId;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.ConfirmDialog;
import com.graphsyndicate.core.ui.AvDialog;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.core.ui.theme.Theme;

/** Entry point for a new game, a session still held in memory, or settings. */
public final class MainMenuScreen extends BaseScreen {

    public MainMenuScreen(GraphSyndicateGame game) {
        super(game, true);
        background.frontPalette("a72561", "19cbbc");
        root.center().left().padLeft(54);

        Table menu = new Table();
        Image logo = new Image(BrandArt.image(skin, "principal")) {
            private float time;

            @Override
            public void act(float delta) {
                super.act(delta);
                if (game.ambientMotion()) {
                    time += delta;
                    setOrigin(getWidth() / 2, getHeight() / 2);
                    setScale(1f + .018f * MathUtils.sin(time * 1.8f));
                    setRotation(1.25f * MathUtils.sin(time));
                } else {
                    setScale(1f);
                    setRotation(0f);
                }
            }
        };
        logo.setScaling(Scaling.fit);
        menu.add(logo).size(480, 286).padBottom(Theme.PAD_S).row();
        addButton(menu, "Nueva partida", CasinoButton.Variant.PRIMARY, this::onNewGame);
        if (game.hasSession()) {
            addButton(menu, "Continuar", CasinoButton.Variant.SECONDARY, () -> goTo(ScreenId.MAP));
        }
        addButton(menu, "Configuración", CasinoButton.Variant.SECONDARY, this::showSettings);
        addButton(menu, "Ver historia", CasinoButton.Variant.SECONDARY, () -> goTo(ScreenId.INTRO));
        addButton(menu, "Créditos", CasinoButton.Variant.SECONDARY, this::showCredits);
        addButton(menu, "Salir", CasinoButton.Variant.SECONDARY, game::exitWithMusicFade);
        root.add(menu);
    }

    @Override
    protected void layout(boolean tall) {
        root.padLeft(tall ? Theme.PAD_L : 54);
        if (tall) {
            root.center();
        } else {
            root.center().left();
        }
    }

    private void addButton(Table menu, String label, CasinoButton.Variant variant, Runnable action) {
        menu.add(new CasinoButton(label, variant, skin, action))
                .width(320).height(Theme.BUTTON_HEIGHT).padTop(Theme.PAD_S).row();
    }

    private void showCredits() {
        var credits = new Dialog("Créditos", skin);
        var signature = new Image(BrandArt.image(skin, "horizontal"));
        signature.setScaling(Scaling.fit);
        credits.getContentTable().add(signature).size(480, 140).pad(12).row();
        credits.getContentTable().add(UiText.body(
                "Juan Esteban Infante Quintero · Ricardo Esteban Cepeda Gómez", skin)).pad(14).row();
        credits.getContentTable().add(UiText.small(
                "Matemáticas Discretas I · Universidad Nacional de Colombia", skin)).padBottom(15);
        credits.button(new CasinoButton("Cerrar", CasinoButton.Variant.PRIMARY, skin, null), true);
        credits.key(Input.Keys.ESCAPE, true);
        credits.show(stage, null);
    }

    private void showSettings() {
        game.audio().play(com.graphsyndicate.core.audio.AudioManager.Cue.WINDOW_OPEN);
        new AvDialog(game).show(stage);
    }

    private void onNewGame() {
        if (!game.hasSession()) {
            goTo(ScreenId.CHARACTER_SELECTION);
            return;
        }
        new ConfirmDialog("Nueva partida", "Ya hay una partida en curso. ¿Quieres reemplazarla?",
                "Empezar de nuevo", "Cancelar", skin, () -> goTo(ScreenId.CHARACTER_SELECTION)).show(stage);
    }
}
