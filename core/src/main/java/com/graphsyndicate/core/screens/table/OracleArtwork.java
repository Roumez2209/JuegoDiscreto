package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;

import com.graphsyndicate.core.character.CharacterEmotion;

import java.util.Locale;
import java.util.function.Function;

/** Resuelve ilustraciones por los objetos mencionados en el expediente. */
final class OracleArtwork {
    record Illustration(String title, Drawable drawable) {}

    private final Skin skin;

    OracleArtwork(Skin skin) {
        this.skin = skin;
    }

    Illustration evidence(String text) {
        String reference = text.toLowerCase(Locale.ROOT);
        if (reference.contains("vigilancia")) return illustration("Fotografías", "foto-vigilancia-fisica");
        if (reference.contains("cámara")) return illustration("Registro", "foto-vigilancia");
        if (reference.contains("llave") || reference.contains("cerrojo")) return illustration("Llave", "foto-llave");
        if (reference.contains("recuento") || reference.contains("registradora")) return illustration("Recuento", "foto-registradora");
        if (reference.contains("cajera")) return illustration("Cajera", "foto-cajera");
        if (reference.contains("gerente") || reference.contains("gerenta")) return illustration("Gerencia", "foto-gerente");
        if (reference.contains("ficha") || reference.contains("bolsa")) return illustration("Fichas", "foto-fichas");
        if (reference.contains("caja") || reference.contains("cajón")) return illustration("Caja", "foto-caja");
        if (reference.contains("carta") || reference.contains("baraja") || reference.contains("mazo")) {
            return illustration("Baraja", "foto-baraja");
        }
        if (reference.contains("guardia")) return illustration("Guardia", "foto-guardia");
        if (reference.contains("crupier")) return illustration("Testimonio", "foto-recuento");
        return illustration("Expediente", "foto-carpeta");
    }

    Function<CharacterEmotion, TextureRegion> playerFaces(boolean analyst) {
        var faces = TextureRegion.split(texture("jugadores-oraculo"), 160, 160);
        int column = analyst ? 2 : 0;
        return emotion -> switch (emotion) {
            case FOCUSED, THOUGHTFUL -> faces[0][column];
            case NERVOUS, SURPRISED -> faces[0][column + 1];
            case HAPPY, CELEBRATING, VICTORIOUS -> faces[1][column];
            case DEFEATED, WORRIED, FRUSTRATED -> faces[1][column + 1];
            default -> null;
        };
    }

    private Illustration illustration(String title, String name) {
        return new Illustration(title, image(name));
    }

    Drawable image(String name) {
        String path = path(name);
        if (!skin.has(path, Drawable.class)) {
            skin.add(path, new TextureRegionDrawable(new TextureRegion(texture(name))), Drawable.class);
        }
        return skin.getDrawable(path);
    }

    Texture texture(String name) {
        String path = path(name);
        if (!skin.has(path, Texture.class)) {
            var texture = new Texture(Gdx.files.internal(path));
            texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            // Skin conserva una sola textura por recurso y la libera al cerrar el juego.
            skin.add(path, texture, Texture.class);
        }
        return skin.get(path, Texture.class);
    }

    private static String path(String name) {
        return "casino/oracle/" + name + ".png";
    }
}
