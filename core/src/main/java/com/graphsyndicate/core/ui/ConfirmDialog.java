package com.graphsyndicate.core.ui;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.graphsyndicate.core.ui.theme.Theme;

/** Modal confirmation. Runs {@code onConfirm} only if the player accepts (button or Enter). */
public class ConfirmDialog extends Dialog {

    private final Runnable onConfirm;

    public ConfirmDialog(String title, String message, String confirmText, String cancelText, Skin skin,
                         Runnable onConfirm) {
        super(title, skin);
        this.onConfirm = onConfirm;
        setModal(true);
        setMovable(false);
        setResizable(false);
        pad(Theme.PAD_L);
        padTop(72);
        getTitleTable().padLeft(Theme.PAD_S);

        Label text = UiText.wrap(UiText.body(message, skin));
        getContentTable().add(text).width(560).pad(Theme.PAD_M);

        getButtonTable().defaults().minWidth(Theme.BUTTON_MIN_WIDTH).height(Theme.BUTTON_HEIGHT).pad(Theme.PAD_S);
        button(new CasinoButton(cancelText, CasinoButton.Variant.SECONDARY, skin, null), Boolean.FALSE);
        button(new CasinoButton(confirmText, CasinoButton.Variant.DANGER, skin, null), Boolean.TRUE);
        key(Input.Keys.ESCAPE, Boolean.FALSE);
        key(Input.Keys.ENTER, Boolean.TRUE);
    }

    @Override
    protected void result(Object object) {
        if (Boolean.TRUE.equals(object) && onConfirm != null) {
            onConfirm.run();
        }
    }
}
