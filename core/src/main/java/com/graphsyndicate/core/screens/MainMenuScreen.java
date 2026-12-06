package com.graphsyndicate.core.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.navigation.ScreenId;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.ConfirmDialog;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.core.ui.theme.Theme;

/** Entry point for a new game, a session still held in memory, or settings. */
public final class MainMenuScreen extends BaseScreen {

    public MainMenuScreen(GraphSyndicateGame game) {
        super(game, true);
        root.center().left().padLeft(54);

        Table menu = new Table();
        menu.add(new Image(skin.getDrawable("logo"))).size(510, 283).padBottom(Theme.PAD_S).row();
        addButton(menu, "Nueva partida", CasinoButton.Variant.PRIMARY, this::onNewGame);
        if (game.hasSession()) {
            addButton(menu, "Continuar", CasinoButton.Variant.SECONDARY, () -> goTo(ScreenId.MAP));
        }
        addButton(menu, "Configuración", CasinoButton.Variant.SECONDARY, this::showSettings);
        addButton(menu, "Salir", CasinoButton.Variant.SECONDARY, () -> Gdx.app.exit());
        root.add(menu);
    }

    private void addButton(Table menu, String label, CasinoButton.Variant variant, Runnable action) {
        menu.add(new CasinoButton(label, variant, skin, action))
                .width(320).height(Theme.BUTTON_HEIGHT).padTop(Theme.PAD_S).row();
    }

    private void showSettings() {
        Dialog dialog = new Dialog("Configuración", skin);
        dialog.getContentTable().pad(Theme.PAD_M);
        dialog.getContentTable().add(UiText.body("Animaciones ambientales y transiciones", skin)).padBottom(12).row();
        CasinoButton motion = new CasinoButton(motionLabel(), CasinoButton.Variant.SECONDARY, skin, null);
        motion.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                game.setAmbientMotion(!game.ambientMotion());
                motion.setText(motionLabel());
            }
        });
        dialog.getContentTable().add(motion).size(230, 48);
        dialog.button(new CasinoButton("Cerrar", CasinoButton.Variant.PRIMARY, skin, null));
        dialog.show(stage);
    }

    private String motionLabel() {
        return game.ambientMotion() ? "Activadas" : "Desactivadas";
    }

    private void onNewGame() {
        if (!game.hasSession()) {
            game.startNewGame();
            return;
        }
        new ConfirmDialog("Nueva partida", "Ya hay una partida en curso. ¿Quieres reemplazarla?",
                "Empezar de nuevo", "Cancelar", skin, game::startNewGame).show(stage);
    }
}
