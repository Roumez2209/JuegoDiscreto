package com.graphsyndicate.core.ui;

import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.graphsyndicate.core.ui.theme.Styles;
import com.graphsyndicate.core.ui.theme.Theme;

/** Displays the balance reported by the session; flashes green or red when it changes. */
public class TokenIndicator extends Table {

    private final Label value;
    private Integer shown;

    public TokenIndicator(Skin skin) {
        super(skin);
        value = new Label("-", skin, Styles.LABEL_TINTABLE);
        value.setColor(Theme.GOLD);
        add(new Image(skin.getDrawable(Styles.CHIP))).size(36).padRight(Theme.PAD_S);
        add(value).padRight(Theme.PAD_XS);
        add(UiText.muted("fichas", skin)).bottom().padBottom(4);
    }

    public void setTokens(int tokens) {
        if (shown != null && shown != tokens) {
            value.clearActions();
            value.setColor(tokens > shown ? Theme.SUCCESS : Theme.RED_HOVER);
            value.addAction(Actions.color(Theme.GOLD, 0.9f));
        }
        shown = tokens;
        value.setText(Integer.toString(tokens));
    }
}
