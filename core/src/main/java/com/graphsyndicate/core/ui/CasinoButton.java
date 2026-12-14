package com.graphsyndicate.core.ui;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.graphsyndicate.core.audio.AudioManager.Cue;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.graphsyndicate.core.ui.theme.Styles;

/** Themed text button. Hover, pressed and disabled looks come from the skin; disabled buttons do not fire. */
public class CasinoButton extends TextButton {

    @FunctionalInterface
    public interface Feedback {
        void play(Cue cue);
    }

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
        if (skin.has("button-audio", Feedback.class)) {
            Feedback feedback = skin.get("button-audio", Feedback.class);
            addListener(new InputListener() {
                @Override
                public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                    if (pointer == -1 && !isDisabled()) {
                        feedback.play(Cue.HOVER);
                    }
                }
            });
            addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (!isDisabled()) {
                        feedback.play(Cue.PRESS);
                    }
                }
            });
        }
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

    public CasinoButton accent(Skin skin, Color tint) {
        var style = new TextButtonStyle(getStyle());
        style.up = skin.newDrawable(style.up, tint);
        style.down = skin.newDrawable(style.down, tint);
        style.over = skin.newDrawable(style.over, tint);
        setStyle(style);
        return this;
    }

    public CasinoButton enabled(boolean enabled) {
        setDisabled(!enabled);
        return this;
    }
}
