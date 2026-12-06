package com.graphsyndicate.core.ui.theme;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;

/**
 * Central font configuration. Every font of the UI is created here, so replacing the provisional
 * font only requires changing {@link #load(Role)}.
 *
 * <p>Provisional choice: the default {@link BitmapFont} bundled with libGDX (LSans 15 px), scaled per
 * role. It covers Spanish accents but lacks symbols such as ¬ ∧ ∨ ≡; missing glyphs are drawn as
 * "?" so the gap is visible instead of silently dropping characters.</p>
 */
public final class FontConfig {

    /** Typographic roles used by the skin. */
    public enum Role {
        SMALL("font-small", 1.15f),
        BODY("font-body", 1.45f),
        HEADING("font-heading", 2.0f),
        TITLE("font-title", 3.6f);

        private final String skinName;
        private final float scale;

        Role(String skinName, float scale) {
            this.skinName = skinName;
            this.scale = scale;
        }

        public String skinName() {
            return skinName;
        }

        public float scale() {
            return scale;
        }
    }

    private FontConfig() {
    }

    /** Creates a new font for the role. The caller (the skin) owns and disposes it. */
    public static BitmapFont load(Role role) {
        BitmapFont font = new BitmapFont();
        font.getData().setScale(role.scale());
        font.setUseIntegerPositions(false);
        font.getRegion().getTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        BitmapFont.Glyph question = font.getData().getGlyph('?');
        if (question != null) {
            font.getData().missingGlyph = question;
        }
        return font;
    }
}
