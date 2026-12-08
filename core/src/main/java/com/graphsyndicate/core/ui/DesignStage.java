package com.graphsyndicate.core.ui;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.graphsyndicate.core.ui.theme.Theme;

/** Full HD world with one uniform transform for the existing Scene2D layout units. */
public final class DesignStage extends Stage {
    private static final float UNITS_TO_WORLD = 1.5f;
    private final Group layout = new Group();

    public DesignStage(Batch batch) {
        super(new ExtendViewport(Theme.REFERENCE_WIDTH, Theme.REFERENCE_HEIGHT, 2160f, 1500f), batch);
        layout.setScale(UNITS_TO_WORLD);
        super.addActor(layout);
    }

    @Override
    public void addActor(Actor actor) {
        layout.addActor(actor);
    }

    @Override
    public float getWidth() {
        return getViewport().getWorldWidth() / UNITS_TO_WORLD;
    }

    @Override
    public float getHeight() {
        return getViewport().getWorldHeight() / UNITS_TO_WORLD;
    }

    public void resize(int width, int height) {
        if (width > 0 && height > 0) {
            getViewport().update(width, height, true);
            layout.setSize(getWidth(), getHeight());
        }
    }
}
