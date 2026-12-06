package com.graphsyndicate.core.ui;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.graphsyndicate.core.ui.theme.Theme;

/** Short input-transparent cover or reveal drawn above the screen. */
public final class ScreenTransition extends Widget {

    public static final float COVER_SECONDS = 0.12f;

    private final TextureRegion pixel;

    public ScreenTransition(TextureRegion pixel, boolean cover) {
        this.pixel = pixel;
        setTouchable(Touchable.disabled);
        setFillParent(true);
        if (cover) {
            getColor().a = 0f;
            addAction(Actions.fadeIn(COVER_SECONDS));
        } else {
            addAction(Actions.sequence(Actions.fadeOut(0.25f), Actions.removeActor()));
        }
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        validate();
        float previous = batch.getPackedColor();
        batch.setColor(Theme.BACKGROUND.r, Theme.BACKGROUND.g, Theme.BACKGROUND.b, getColor().a * parentAlpha);
        batch.draw(pixel, getX(), getY(), getWidth(), getHeight());
        batch.setPackedColor(previous);
    }
}
