package com.graphsyndicate.core.ui;

import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.graphsyndicate.core.ui.theme.Styles;

/** Table with a themed background. Padding comes from the drawable. */
public class Panel extends Table {

    public enum Look {
        DEFAULT(Styles.PANEL),
        DARK(Styles.PANEL_DARK),
        HIGHLIGHT(Styles.PANEL_HIGHLIGHT);

        private final String drawable;

        Look(String drawable) {
            this.drawable = drawable;
        }
    }

    public Panel(Skin skin) {
        this(skin, Look.DEFAULT);
    }

    public Panel(Skin skin, Look look) {
        super(skin);
        setBackground(skin.getDrawable(look.drawable));
    }
}
