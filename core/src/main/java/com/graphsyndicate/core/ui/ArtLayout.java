package com.graphsyndicate.core.ui;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Scaling;

/** Uniform composition rules for atlas regions. Boxes are in the current batch coordinate space. */
public final class ArtLayout {
    private ArtLayout() {}

    public static Rectangle fit(TextureRegion art, float x, float y, float width, float height, Rectangle out) {
        var size = Scaling.fit.apply(art.getRegionWidth(), art.getRegionHeight(), width, height);
        float w = size.x;
        float h = size.y;
        return out.set(x + (width - w) * .5f, y + (height - h) * .5f, w, h);
    }

    public static void cover(Batch batch, TextureRegion art, float x, float y, float width, float height,
                             float focalX, float focalY) {
        float scale = Math.max(width / art.getRegionWidth(), height / art.getRegionHeight());
        float w = scale * art.getRegionWidth();
        float h = scale * art.getRegionHeight();
        batch.draw(art, x - (w - width) * focalX, y - (h - height) * focalY, w, h);
    }
}
