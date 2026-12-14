package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;

import java.util.Locale;

/** Resuelve ilustraciones por los objetos mencionados en el expediente. */
final class OracleArtwork {
    record Illustration(String title, Drawable drawable) {}

    private final Skin skin;

    OracleArtwork(Skin skin) {
        this.skin = skin;
    }

    Illustration evidence(String text) {
        String reference = text.toLowerCase(Locale.ROOT);
        if (reference.contains("cámara") || reference.contains("vigilancia")) return illustration("Registro", "foto-vigilancia");
        if (reference.contains("llave") || reference.contains("cerrojo")) return illustration("Llave", "foto-llave");
        if (reference.contains("contó") || reference.contains("recuento")) return illustration("Recuento", "foto-recuento");
        if (reference.contains("ficha") || reference.contains("bolsa")) return illustration("Fichas", "foto-fichas");
        if (reference.contains("caja") || reference.contains("cajón")) return illustration("Caja", "foto-caja");
        if (reference.contains("carta") || reference.contains("baraja") || reference.contains("mazo")) {
            return illustration("Baraja", "foto-baraja");
        }
        if (reference.contains("guardia") || reference.contains("crupier") || reference.contains("gerente")
                || reference.contains("cajera")) return illustration("Testimonio", "foto-recuento");
        return illustration("Expediente", "foto-recuento");
    }

    private Illustration illustration(String title, String name) {
        return new Illustration(title, image(name));
    }

    Drawable image(String name) {
        String path = "casino/oracle/" + name + ".png";
        if (!skin.has(path, Drawable.class)) {
            var texture = new Texture(Gdx.files.internal(path));
            texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            // Skin posee la textura y la comparte entre visitas al Oráculo.
            skin.add(path, texture, Texture.class);
            skin.add(path, new TextureRegionDrawable(new TextureRegion(texture)), Drawable.class);
        }
        return skin.getDrawable(path);
    }
}
