package com.graphsyndicate.core.ui;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.scenes.scene2d.Action;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.audio.AvSettings.Level;
import com.graphsyndicate.core.audio.AvSettings.Option;
import com.graphsyndicate.core.audio.AudioManager.Cue;
import com.graphsyndicate.core.ui.theme.Styles;
import com.graphsyndicate.core.ui.theme.Theme;

public final class AvDialog extends ViewportDialog {

    private final GraphSyndicateGame game;
    private final Table rows = new Table();
    private final ScrollPane scroll;
    private final Cell<ScrollPane> scrollCell;

    public AvDialog(GraphSyndicateGame game) {
        super("Configuración audiovisual", game.skin());
        this.game = game;
        setName("Configuración audiovisual");
        pad(Theme.PAD_M);
        padTop(58);
        getTitleLabel().setAlignment(Align.center);

        rows.defaults().pad(4, 9, 4, 9).left();
        section("Audio");
        slider(Level.MASTER);
        slider(Level.MUSIC);
        slider(Level.EFFECTS);
        toggle(Option.MUTE_MUSIC);
        toggle(Option.MUTE_EFFECTS);
        section("Gráficos y accesibilidad");
        slider(Level.PARTICLES);
        toggle(Option.SHAKE);
        toggle(Option.CRT);
        toggle(Option.REDUCED);
        toggle(Option.SKIP);

        scroll = new ScrollPane(rows, new ScrollPane.ScrollPaneStyle(null, null, null,
                game.skin().getDrawable(Styles.PANEL_DARK), game.skin().getDrawable(Styles.BADGE)));
        scroll.setName("Opciones audiovisuales");
        scroll.setScrollingDisabled(true, false);
        scroll.setFadeScrollBars(false);
        scroll.setOverscroll(false, false);
        scrollCell = getContentTable().add(scroll).width(640);
        getButtonTable().pad(9, 0, 1, 0);
        getButtonTable().defaults().width(198).height(46);
        button(new CasinoButton("Cerrar", CasinoButton.Variant.PRIMARY, game.skin(), null));
        key(Input.Keys.ESCAPE, false);
    }

    private void section(String title) {
        Label name = UiText.accent(title, game.skin());
        rows.add(name).colspan(3).growX().padTop(11).padBottom(6).row();
    }

    private void slider(Level level) {
        var skin = game.skin();
        Slider slider = new Slider(0, 1, .05f, false, new Slider.SliderStyle(
                skin.getDrawable(Styles.BADGE), skin.getDrawable(Styles.CHIP)));
        slider.setName(level.name());
        slider.setValue(game.settings().get(level));
        Label value = UiText.accent(percent(slider.getValue()), skin);
        value.setAlignment(Align.right);
        slider.addListener(new ChangeListener() {
            @Override public void changed(ChangeEvent event, Actor actor) {
                game.settings().set(level, slider.getValue());
                value.setText(percent(slider.getValue()));
                game.applyAudioLevels();
                if (level == Level.EFFECTS) game.audio().play(Cue.SELECT);
            }
        });
        rows.add(UiText.body(level.title(), skin)).expandX().left();
        rows.add(slider).size(194, 32);
        rows.add(value).width(60).right().row();
    }

    private void toggle(Option option) {
        rows.add(UiText.body(option.title(), game.skin())).expandX().left();
        CasinoButton toggle = new CasinoButton(state(option), CasinoButton.Variant.SECONDARY, game.skin(), null);
        toggle.setName(option.name());
        toggle.addListener(new ChangeListener() {
            @Override public void changed(ChangeEvent event, Actor actor) {
                game.settings().set(option, !game.settings().get(option));
                toggle.setText(state(option));
                if (option == Option.MUTE_MUSIC || option == Option.MUTE_EFFECTS) game.applyAudioLevels();
            }
        });
        rows.add(toggle).width(194).height(36);
        rows.add().width(60).row();
    }

    @Override
    protected void sizeContent(float availableHeight) {
        float chrome = getPadTop() + getPadBottom() + getButtonTable().getPrefHeight();
        scrollCell.height(Math.max(1, Math.min(rows.getPrefHeight(), availableHeight - chrome)));
        invalidateHierarchy();
    }

    @Override
    public Dialog show(Stage stage, Action action) {
        Dialog dialog = super.show(stage, action);
        stage.setScrollFocus(scroll);
        return dialog;
    }

    @Override
    protected void result(Object object) {
        game.settings().save();
        game.audio().play(Cue.WINDOW_CLOSE);
    }

    private String state(Option option) {
        return game.settings().get(option) ? "Sí" : "No";
    }

    private static String percent(float value) {
        return Math.round(value * 100) + " %";
    }
}
