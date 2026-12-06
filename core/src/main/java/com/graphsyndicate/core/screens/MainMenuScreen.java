package com.graphsyndicate.core.screens;

import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.navigation.ScreenId;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.ConfirmDialog;
import com.graphsyndicate.core.ui.AvDialog;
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
        addButton(menu, "Salir", CasinoButton.Variant.SECONDARY, game::exitWithMusicFade);
        root.add(menu);
    }

    private void addButton(Table menu, String label, CasinoButton.Variant variant, Runnable action) {
        menu.add(new CasinoButton(label, variant, skin, action))
                .width(320).height(Theme.BUTTON_HEIGHT).padTop(Theme.PAD_S).row();
    }

    private void showSettings() {
        game.audio().play(com.graphsyndicate.core.audio.AudioManager.Cue.WINDOW_OPEN);
        new AvDialog(game).show(stage);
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
