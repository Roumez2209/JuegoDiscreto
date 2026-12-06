package com.graphsyndicate.core.ui;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.audio.AvSettings;
import com.graphsyndicate.core.audio.AudioManager.Cue;
import com.graphsyndicate.core.ui.theme.Styles;
import com.graphsyndicate.core.ui.theme.Theme;

public final class AvDialog extends Dialog {

    private final GraphSyndicateGame game;

    public AvDialog(GraphSyndicateGame game) {
        super("Configuración audiovisual", game.skin());
        this.game = game;
        Table rows = getContentTable();
        rows.defaults().pad(5, 18, 5, 18).left();
        Drawable track = game.skin().getDrawable(Styles.BADGE);
        Drawable knob = game.skin().getDrawable(Styles.CHIP);
        Slider.SliderStyle style = new Slider.SliderStyle(track, knob);
        for (AvSettings.Level level : AvSettings.Level.values()) {
            Slider slider = new Slider(0, 1, .05f, false, style);
            slider.setName(level.name());
            slider.setValue(game.settings().get(level));
            Label value = UiText.accent(percent(slider.getValue()), game.skin());
            slider.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    game.settings().set(level, slider.getValue());
                    value.setText(percent(slider.getValue()));
                    game.applyAudioLevels();
                    if (level == AvSettings.Level.EFFECTS) {
                        game.audio().play(Cue.SELECT);
                    }
                }
            });
            rows.add(UiText.body(level.title(), game.skin()));
            rows.add(slider).size(196, 34);
            rows.add(value).width(55).row();
        }
        for (AvSettings.Option option : AvSettings.Option.values()) {
            rows.add(UiText.body(option.title(), game.skin()));
            CasinoButton toggle = new CasinoButton(state(option), CasinoButton.Variant.SECONDARY, game.skin(), null);
            toggle.setName(option.name());
            toggle.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    game.settings().set(option, !game.settings().get(option));
                    toggle.setText(state(option));
                    if (option == AvSettings.Option.MUTE_MUSIC || option == AvSettings.Option.MUTE_EFFECTS) {
                        game.applyAudioLevels();
                    }
                }
            });
            rows.add(toggle).size(196, 42).colspan(2).row();
        }
        getButtonTable().pad(Theme.PAD_S);
        button(new CasinoButton("Cerrar", CasinoButton.Variant.PRIMARY, game.skin(), null));
        key(com.badlogic.gdx.Input.Keys.ESCAPE, false);
    }

    @Override
    protected void result(Object object) {
        game.settings().save();
        game.audio().play(Cue.WINDOW_CLOSE);
    }

    private String state(AvSettings.Option option) {
        return game.settings().get(option) ? "Sí" : "No";
    }

    private static String percent(float value) {
        return Math.round(value * 100) + " %";
    }
}
