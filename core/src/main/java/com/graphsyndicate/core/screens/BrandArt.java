package com.graphsyndicate.core.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;

final class BrandArt {
    private BrandArt() {}

    static TextureRegion image(Skin skin, String name) {
        String path = "casino/brand/" + name + ".png";
        if (!skin.has(path, TextureRegion.class)) {
            var texture = new Texture(Gdx.files.internal(path));
            texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            // El Skin conserva una sola textura por variante y la libera al cerrar.
            skin.add(path, texture, Texture.class);
            skin.add(path, new TextureRegion(texture), TextureRegion.class);
        }
        return skin.get(path, TextureRegion.class);
    }
}
