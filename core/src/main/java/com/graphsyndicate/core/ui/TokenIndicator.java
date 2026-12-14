package com.graphsyndicate.core.ui;

import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector2;
import java.util.function.Consumer;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import com.graphsyndicate.core.audio.AudioManager.Cue;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.graphsyndicate.core.ui.theme.Styles;
import com.graphsyndicate.core.ui.theme.Theme;

/** Animates towards the exact balance supplied by the session. */
public class TokenIndicator extends Table {

    private static final float DURATION = 0.34f;

    private final DecimalFormat format = new DecimalFormat("#,##0",
            DecimalFormatSymbols.getInstance(Locale.forLanguageTag("es-CO")));
    private final Label value;
    private Color accent = Theme.GOLD;
    private final Image chip;
    private final CasinoButton.Feedback feedback;
    private int target;
    private int displayed;
    private int from;
    private float elapsed = DURATION;
    private boolean initialized;

    public TokenIndicator(Skin skin) {
        feedback = skin.has("button-audio", CasinoButton.Feedback.class)
                ? skin.get("button-audio", CasinoButton.Feedback.class) : cue -> {};
        value = new Label("", skin, Styles.LABEL_TINTABLE);
        value.setColor(Theme.GOLD);
        chip = new Image(skin.getDrawable(Styles.CHIP));
        add(chip).size(32).center().padRight(Theme.PAD_S);
        add(value).minWidth(34).center().padRight(Theme.PAD_XS);
        add(UiText.muted("fichas", skin)).center();
    }

    void accent(Color color) {
        accent = color;
        value.setColor(accent);
    }

    public Consumer<Vector2> chipAnchor() {
        return ChipFlight.anchor(chip, .5f, .5f);
    }

    public void setTokens(int tokens) {
        if (!initialized) {
            initialized = true;
            target = tokens;
            display(tokens);
        } else if (target != tokens) {
            from = displayed;
            target = tokens;
            elapsed = 0f;
            value.clearActions();
            value.setColor(tokens > displayed ? Theme.SUCCESS : Theme.RED_HOVER);
            value.addAction(Actions.color(accent, 0.7f));
        }
    }

    void showConfirmed(int tokens) {
        initialized = true;
        target = tokens;
        elapsed = DURATION;
        value.clearActions();
        value.setColor(accent);
        display(tokens);
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        if (elapsed < DURATION) {
            elapsed = Math.min(DURATION, elapsed + delta);
            double fraction = Interpolation.pow2Out.apply(elapsed / DURATION);
            int next = elapsed == DURATION ? target : (int) Math.round(from + ((double) target - from) * fraction);
            if (next != displayed) {
                display(next);
                feedback.play(Cue.BALANCE_TICK);
            }
        }
    }

    private void display(int tokens) {
        displayed = tokens;
        value.setText(format.format(tokens));
    }
}
