package com.graphsyndicate.core.screens;

import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.audio.AvSettings.Option;
import com.graphsyndicate.core.navigation.ScreenId;
import com.graphsyndicate.core.session.SessionController;
import com.graphsyndicate.core.character.CharacterEmotion;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.CharacterEmotionWidget;
import com.graphsyndicate.core.ui.ResultBanner;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.core.ui.theme.Theme;
import com.graphsyndicate.domain.GameState;
import com.graphsyndicate.domain.GameStatus;

/** Presents the terminal session and its one-time finale. */
public final class ResultScreen extends BaseScreen {

    public ResultScreen(GraphSyndicateGame game) {
        super(game);
        root.center();
        SessionController session = game.session();
        if (session == null) {
            root.add(UiText.body("No hay una partida activa.", skin)).row();
            root.add(new CasinoButton("Menú principal", CasinoButton.Variant.PRIMARY, skin,
                    () -> goTo(ScreenId.MAIN_MENU))).width(320).height(Theme.BUTTON_HEIGHT).padTop(Theme.PAD_L);
            return;
        }

        GameStatus status = session.gameStatus();
        GameState state = session.state();
        ResultBanner panel = new ResultBanner(status, skin);
        if (game.ambientMotion()) {
            panel.reveal();
        }
        var signature = new com.badlogic.gdx.scenes.scene2d.ui.Image(BrandArt.image(skin, "horizontal"));
        signature.setScaling(com.badlogic.gdx.utils.Scaling.fit);
        panel.add(signature).size(310, 75).padBottom(8).row();
        panel.add(UiText.accent(status == GameStatus.WON ? "Desafío del Oráculo superado"
                : status == GameStatus.LOST ? "Se agotaron las rutas disponibles" : "Partida en curso", skin)).row();
        panel.add(UiText.body("Saldo final: " + state.tokens() + " fichas", skin)).padTop(Theme.PAD_M).row();
        panel.add(UiText.body("Mesas completadas: " + state.playedTables().size(), skin)).row();
        panel.add(UiText.body("Racha final: " + state.winStreak(), skin)).padBottom(Theme.PAD_M).row();
        if (session.presentation() != null) {
            trackCharacterActivity(session.presentation());
            var medallion = new CharacterEmotionWidget(game, session.presentation(), CharacterEmotionWidget.Mount.SUMMARY);
            medallion.rest(switch (status) {
                case WON -> CharacterEmotion.VICTORIOUS;
                case LOST -> CharacterEmotion.DEFEATED;
                case IN_PROGRESS -> CharacterEmotion.NEUTRAL;
            });
            panel.add(medallion).size(Theme.MEDALLION_WIDTH, Theme.MEDALLION_HEIGHT).padBottom(Theme.PAD_M).row();
        }
        panel.add(new CasinoButton("Nueva partida", CasinoButton.Variant.PRIMARY, skin,
                () -> goTo(ScreenId.CHARACTER_SELECTION))).width(320).height(Theme.BUTTON_HEIGHT).padBottom(5).row();
        panel.add(new CasinoButton("Menú principal", CasinoButton.Variant.PRIMARY, skin, game::abandonSession))
                .width(320).height(Theme.BUTTON_HEIGHT);
        boolean first = session.consumeFinale();
        if (first && game.ambientMotion() && !game.settings().get(Option.SKIP)) {
            Runnable showSummary = () -> {
                root.clearChildren();
                root.add(panel);
            };
            root.add(status == GameStatus.LOST
                    ? new CasinoEjection(game, session.character() != null && session.character().hasCat(), showSummary)
                    : new CasinoFinale(game, session, showSummary));
        } else {
            root.add(panel);
        }
    }
}
