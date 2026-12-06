package com.graphsyndicate.core.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.graphsyndicate.core.ui.theme.Styles;
import com.graphsyndicate.core.ui.theme.Theme;
import com.graphsyndicate.domain.GameStatus;
import com.graphsyndicate.domain.table.RoundOutcome;

/** Shows declared round and game outcomes with distinct text and color. */
public final class ResultBanner extends Panel {

    public ResultBanner(RoundOutcome outcome, Skin skin) {
        this(DisplayText.outcome(outcome), switch (outcome) {
            case WON -> Theme.SUCCESS;
            case LOST -> Theme.RED_HOVER;
            case DRAW -> Theme.CREAM;
            case FOLD -> Theme.WARNING;
            case DEMO -> Theme.GOLD;
            case PENDING -> Theme.MUTED;
        }, skin);
    }

    public ResultBanner(GameStatus status, Skin skin) {
        this(DisplayText.gameStatus(status), switch (status) {
            case WON -> Theme.SUCCESS;
            case LOST -> Theme.RED_HOVER;
            case IN_PROGRESS -> Theme.MUTED;
        }, skin);
    }

    private ResultBanner(String text, Color color, Skin skin) {
        super(skin, Look.HIGHLIGHT);
        Label heading = new Label(text, skin, Styles.LABEL_TINTABLE);
        heading.setColor(color);
        add(heading).padBottom(Theme.PAD_S).row();
    }

    public void reveal() {
        getColor().a = 0.35f;
        addAction(Actions.fadeIn(0.22f));
    }
}
