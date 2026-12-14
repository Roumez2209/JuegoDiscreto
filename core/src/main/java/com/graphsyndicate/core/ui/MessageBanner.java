package com.graphsyndicate.core.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Container;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.utils.Align;
import com.graphsyndicate.core.ui.theme.Styles;
import com.graphsyndicate.core.ui.theme.Theme;

/** One-line message area for session messages (rejections, errors, confirmations). */
public class MessageBanner extends Container<Label> {

    public enum Tone {
        INFO(Theme.CREAM),
        SUCCESS(Theme.SUCCESS),
        WARNING(Theme.WARNING),
        ERROR(Theme.RED_HOVER);

        private final Color color;

        Tone(Color color) {
            this.color = color;
        }
    }

    private static final float VISIBLE_SECONDS = 5f;

    public MessageBanner(Skin skin) {
        super(new Label("", skin, Styles.LABEL_SMALL));
        getActor().setAlignment(Align.center);
        getActor().setWrap(true);
        setBackground(skin.getDrawable(Styles.PANEL_DARK));
        pad(4, 12, 4, 12);
        fillX();
        getColor().a = 0f;
        setVisible(false);
        invalidateHierarchy();
    }

    /** Shows the message; null or blank messages are ignored. */
    public void show(String message, Tone tone) {
        if (message == null || message.isBlank()) {
            return;
        }
        getActor().setText(message);
        getActor().setColor(tone.color);
        clearActions();
        getColor().a = 1f;
        setVisible(true);
        invalidateHierarchy();
        addAction(Actions.sequence(Actions.delay(VISIBLE_SECONDS), Actions.fadeOut(0.6f), Actions.run(this::clearMessage)));
    }

    public void clearMessage() {
        clearActions();
        getColor().a = 0f;
        setVisible(false);
        invalidateHierarchy();
    }
}
