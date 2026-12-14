package com.graphsyndicate.core.character;

import com.badlogic.gdx.graphics.Color;
import com.graphsyndicate.core.ui.theme.Theme;

/** Session accents derived from the same identity shown by character selection. */
public record CharacterTheme(String ambient, String primary, String trim) {
    public static CharacterTheme of(CharacterDefinition character) {
        if (character == null) return new CharacterTheme("153e33", "ae7843", "ffcf68");
        return new CharacterTheme(character.hasCat() ? "172943" : "153e33", character.primary(), character.trim());
    }

    public Color route() { return new Color(Theme.GOLD).lerp(Color.valueOf(trim), .68f); }
    public Color panel() { return new Color(Color.WHITE).lerp(Color.valueOf(primary), .20f); }
    public Color button() { return new Color(Color.WHITE).lerp(Color.valueOf(primary), .25f); }
}
