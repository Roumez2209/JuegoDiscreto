package com.graphsyndicate.core.ui;

import com.badlogic.gdx.scenes.scene2d.actions.Actions;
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
    private int previous;

    public StreakIndicator(Skin skin) {
        super(skin);
        icon = new Image(skin.getDrawable(Styles.STREAK));
        value = new Label("0", skin, Styles.LABEL_TINTABLE);
        add(icon).size(30).center().padRight(Theme.PAD_S);
        add(value).center().padRight(Theme.PAD_XS);
        add(UiText.muted("racha", skin)).center();
        previous = -1;
        setStreak(0);
    }

    public void setStreak(int streak) {
        if (streak == previous) {
            return;
        }
        boolean increased = previous >= 0 && streak > previous;
        previous = streak;
        value.setText(Integer.toString(streak));
        boolean active = streak > 0;
        value.setColor(active ? Theme.RED_HOVER : Theme.MUTED);
        icon.clearActions();
        if (increased) {
            icon.getColor().a = 0.35f;
            icon.addAction(Actions.alpha(1f, 0.3f));
        } else {
            icon.getColor().a = active ? 1f : 0.35f;
        }
    }
}
