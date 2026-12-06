package com.graphsyndicate.core.ui;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.graphsyndicate.core.ui.theme.Styles;

/** Themed text button. Hover, pressed and disabled looks come from the skin; disabled buttons do not fire. */
public class CasinoButton extends TextButton {

    public enum Variant {
        PRIMARY(Styles.BUTTON_PRIMARY),
        SECONDARY(Styles.BUTTON_SECONDARY),
        DANGER(Styles.BUTTON_DANGER);

        private final String styleName;

        Variant(String styleName) {
            this.styleName = styleName;
        }
    }

    /** @param onClick action to run on click; may be null when a parent (such as a dialog) handles it */
    public CasinoButton(String text, Variant variant, Skin skin, Runnable onClick) {
        super(text, skin, variant.styleName);
        if (onClick != null) {
            addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (!isDisabled()) {
                        onClick.run();
                    }
                }
            });
        }
    }

    public CasinoButton enabled(boolean enabled) {
        setDisabled(!enabled);
        return this;
    }
}
