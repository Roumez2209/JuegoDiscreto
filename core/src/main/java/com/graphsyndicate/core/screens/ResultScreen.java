package com.graphsyndicate.core.screens;

import com.graphsyndicate.core.GraphSyndicateGame;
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

/**
 * End-of-game screen, opened by the map when {@code getGameStatus()} is no longer IN_PROGRESS.
 * In S1-06 the session always reports IN_PROGRESS, so this screen is ready for the future end rules
 * but is not reachable during a normal game yet.
 */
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
        panel.add(new CasinoButton("Menú principal", CasinoButton.Variant.PRIMARY, skin, game::abandonSession))
                .width(320).height(Theme.BUTTON_HEIGHT);
        root.add(panel);
    }
}
