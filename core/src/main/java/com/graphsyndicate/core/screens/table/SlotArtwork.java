package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.graphsyndicate.domain.games.slot.SlotRules;

import java.util.Map;

final class SlotArtwork {
    private static final String ROOT = "casino/slot/";
    static final Map<String, String> SYMBOL_FILES = Map.of(
            "7", "seven", "BAR", "bar", "CHERRY", "cherry", "STAR", "star", "BELL", "bell");

    final Texture cabinet;
    final Texture ivory;
    final Texture lamp;
    final Texture lever;
    final Texture chip;
    final Texture spark;
    final Texture white;
    private final Texture[] symbols;

    SlotArtwork(Skin skin) {
        cabinet = texture(skin, "cabinet");
        ivory = texture(skin, "ivory");
        lamp = texture(skin, "lamp");
        lever = texture(skin, "lever");
        chip = texture(skin, "chip");
        spark = texture(skin, "spark");
        white = texture(skin, "white");
        symbols = SlotRules.SYMBOLS.stream().map(SYMBOL_FILES::get)
                .map(file -> texture(skin, "symbols/" + file)).toArray(Texture[]::new);
    }

    Texture symbol(int index) {
        return symbols[Math.floorMod(index, symbols.length)];
    }

    private static Texture texture(Skin skin, String name) {
        String path = ROOT + name + ".png";
        if (!skin.has(path, Texture.class)) {
            Texture texture = new Texture(Gdx.files.internal(path));
            texture.setFilter(TextureFilter.Nearest, TextureFilter.Nearest);
            skin.add(path, texture, Texture.class);
        }
        return skin.get(path, Texture.class);
    }
}
