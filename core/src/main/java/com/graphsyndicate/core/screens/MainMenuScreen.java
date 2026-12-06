package com.graphsyndicate.core.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.navigation.ScreenId;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.ConfirmDialog;
import com.graphsyndicate.core.ui.Panel;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.core.ui.theme.Theme;

/** Main menu: new game, continue the current one, or quit. */
public final class MainMenuScreen extends BaseScreen {

    private final CasinoButton continueButton;

    public MainMenuScreen(GraphSyndicateGame game) {
        super(game);
        root.center();

        Panel marquee = new Panel(skin, Panel.Look.HIGHLIGHT);
        marquee.add(UiText.title("GRAPH SYNDICATE", skin)).padLeft(Theme.PAD_L).padRight(Theme.PAD_L).row();
        marquee.add(UiText.accent("Un casino donde las matemáticas discretas mandan", skin)).padBottom(Theme.PAD_S);

        Table buttons = new Table();
        buttons.defaults().width(340).height(Theme.BUTTON_HEIGHT + 4).padTop(Theme.PAD_M);
        buttons.add(new CasinoButton("Nueva partida", CasinoButton.Variant.PRIMARY, skin, this::onNewGame)).row();
        continueButton = new CasinoButton("Continuar partida", CasinoButton.Variant.SECONDARY, skin,
                () -> goTo(ScreenId.MAP));
        buttons.add(continueButton).row();
        buttons.add(new CasinoButton("Salir", CasinoButton.Variant.DANGER, skin, () -> Gdx.app.exit())).row();

        root.add(marquee).row();
        root.add(buttons).padTop(Theme.PAD_L).row();
        root.add(UiText.muted("Mesas de demostración (S1-06) · Matemáticas Discretas I · UNAL 2026-II", skin))
                .padTop(Theme.PAD_L * 2);
    }

    @Override
    protected void onShow() {
        continueButton.enabled(game.hasSession());
    }

    private void onNewGame() {
        if (!game.hasSession()) {
            game.startNewGame();
            return;
        }
        new ConfirmDialog("Nueva partida",
                "Ya hay una partida en curso. Si empiezas otra, la actual se descartará.",
                "Empezar de nuevo", "Cancelar", skin, game::startNewGame).show(stage);
    }
}
