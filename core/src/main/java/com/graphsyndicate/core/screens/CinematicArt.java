package com.graphsyndicate.core.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;

/** Comparte las texturas de las cinemáticas durante toda la ejecución. */
final class CinematicArt {
    private final Skin skin;

    CinematicArt(Skin skin) {
        this.skin = skin;
    }

    TextureRegion image(String name) {
        String path = "casino/cinematic/" + name + ".png";
        if (!skin.has(path, TextureRegion.class)) {
            var texture = new Texture(Gdx.files.internal(path));
            texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            // Solo la textura se registra como recurso desechable del Skin.
            skin.add(path, texture, Texture.class);
            skin.add(path, new TextureRegion(texture), TextureRegion.class);
        }
        return skin.get(path, TextureRegion.class);
    }

    static void cover(Batch batch, TextureRegion image, float x, float y, float w, float h) {
        float ratio = (float) image.getRegionWidth() / image.getRegionHeight();
        float target = w / h;
        float insetX = Math.max(0f, (1f - target / ratio) / 2f);
        float insetY = Math.max(0f, (1f - ratio / target) / 2f);
        float du = image.getU2() - image.getU(), dv = image.getV2() - image.getV();
        batch.draw(image.getTexture(), x, y, w, h,
                image.getU() + du * insetX, image.getV2() - dv * insetY,
                image.getU2() - du * insetX, image.getV() + dv * insetY);
    }

    static void fit(Batch batch, TextureRegion image, float center, float y, float maxWidth, float maxHeight) {
        float scale = Math.min(maxWidth / image.getRegionWidth(), maxHeight / image.getRegionHeight());
        float width = image.getRegionWidth() * scale;
        batch.draw(image, center - width * .5f, y, width, image.getRegionHeight() * scale);
    }
}
