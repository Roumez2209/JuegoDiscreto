package com.graphsyndicate.core.ui;

import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton.TextButtonStyle;
import com.badlogic.gdx.utils.Align;
import com.graphsyndicate.core.ui.theme.Styles;
import com.graphsyndicate.core.ui.theme.Theme;
import com.graphsyndicate.domain.MoveOption;
import com.graphsyndicate.domain.MoveStatus;

/** Reusable presentation for the repeat move published by the current session. */
public final class ReplayControl extends Table {
    private final CasinoButton button;
    private final Label reason;

    public ReplayControl(Skin skin, Runnable onReplay) {
        button = new CasinoButton("Volver a jugar", CasinoButton.Variant.PRIMARY, skin, onReplay);
        TextButtonStyle emphasis = new TextButtonStyle(button.getStyle());
        emphasis.up = skin.getDrawable(Styles.PANEL_HIGHLIGHT);
        emphasis.fontColor = Theme.GOLD;
        button.setStyle(emphasis);
        reason = UiText.wrap(UiText.small("", skin));
        reason.setAlignment(Align.center);
        add(button).growX().height(40).row();
        add(reason).growX().height(22);
        update(null, null, false);
    }

    public void update(MoveOption option, MoveStatus failure, boolean locked) {
        if (!locked || option != null) {
            button.setText(option == null ? "Volver a jugar" : "Volver a jugar · " + option.cost() + " fichas");
        }
        button.enabled(!locked && option != null && option.enabled());
        String detail;
        if (locked) detail = "Entrada confirmada";
        else if (failure != null) detail = DisplayText.moveReason(failure);
        else if (option == null) detail = "Repetición no disponible";
        else detail = option.enabled() ? "" : DisplayText.moveReason(option.reason());
        reason.setText(detail);
    }
}
