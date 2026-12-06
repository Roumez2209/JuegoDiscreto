package com.graphsyndicate.core.ui;

import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.graphsyndicate.core.ui.theme.Styles;

/** Factory for titles and text labels, so screens share the same typographic roles. */
public final class UiText {

    private UiText() {
    }

    public static Label title(String text, Skin skin) {
        return new Label(text, skin, Styles.LABEL_TITLE);
    }

    public static Label heading(String text, Skin skin) {
        return new Label(text, skin, Styles.LABEL_HEADING);
    }

    public static Label body(String text, Skin skin) {
        return new Label(text, skin, Styles.LABEL_BODY);
    }

    public static Label accent(String text, Skin skin) {
        return new Label(text, skin, Styles.LABEL_ACCENT);
    }

    public static Label muted(String text, Skin skin) {
        return new Label(text, skin, Styles.LABEL_MUTED);
    }

    public static Label small(String text, Skin skin) {
        return new Label(text, skin, Styles.LABEL_SMALL);
    }

    /** Enables word wrapping; give the cell a width. */
    public static Label wrap(Label label) {
        label.setWrap(true);
        return label;
    }
}
