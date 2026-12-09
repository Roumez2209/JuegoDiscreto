package com.graphsyndicate.core.ui;

import com.badlogic.gdx.scenes.scene2d.Action;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;

/** Centers modals in their parent's design units after packing and after viewport changes. */
abstract class ViewportDialog extends Dialog {
    private float lastWidth;
    private float lastHeight;

    ViewportDialog(String title, Skin skin) {
        super(title, skin);
        setMovable(false);
        setResizable(false);
        setKeepWithinStage(false);
        setModal(true);
    }

    @Override
    public Dialog show(Stage stage, Action action) {
        Dialog dialog = super.show(stage, action);
        fit(stage);
        return dialog;
    }

    @Override
    public void act(float delta) {
        Stage stage = getStage();
        if (stage != null && (lastWidth != stage.getWidth() || lastHeight != stage.getHeight())) fit(stage);
        super.act(delta);
    }

    private void fit(Stage stage) {
        lastWidth = stage.getWidth();
        lastHeight = stage.getHeight();
        float availableWidth = Math.max(1, lastWidth - 36);
        float availableHeight = Math.max(1, lastHeight - 36);
        sizeContent(availableHeight);
        pack();
        setSize(Math.min(getWidth(), availableWidth), Math.min(getHeight(), availableHeight));
        validate();
        setPosition((lastWidth - getWidth()) / 2, (lastHeight - getHeight()) / 2);
    }

    protected void sizeContent(float availableHeight) {}
}
