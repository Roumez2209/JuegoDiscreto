package com.graphsyndicate.core.ui;

import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.graphsyndicate.core.ui.theme.Styles;
import com.graphsyndicate.core.ui.theme.Theme;

/** Displays the win streak reported by the session. */
public class StreakIndicator extends Table {

    private final Image icon;
    private final Label value;

    public StreakIndicator(Skin skin) {
        super(skin);
        icon = new Image(skin.getDrawable(Styles.STREAK));
        value = new Label("0", skin, Styles.LABEL_TINTABLE);
        add(icon).size(30).padRight(Theme.PAD_S);
        add(value).padRight(Theme.PAD_XS);
        add(UiText.muted("racha", skin)).bottom().padBottom(4);
        setStreak(0);
    }

    public void setStreak(int streak) {
        value.setText(Integer.toString(streak));
        boolean active = streak > 0;
        value.setColor(active ? Theme.RED_HOVER : Theme.MUTED);
        icon.getColor().a = active ? 1f : 0.35f;
    }
}
