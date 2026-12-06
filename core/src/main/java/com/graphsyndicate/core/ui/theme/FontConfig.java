package com.graphsyndicate.core.ui.theme;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;

public final class FontConfig {

    /** Typographic roles used by the skin. */
    public enum Role {
        SMALL("font-small", 1f),
        BODY("font-body", 1f),
        HEADING("font-heading", 2f),
        TITLE("font-title", 3f);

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
        String file = switch (role) {
            case SMALL, BODY -> "casino/pixel.fnt";
            case HEADING, TITLE -> "casino/pixel-bold.fnt";
        };
        BitmapFont font = new BitmapFont(Gdx.files.internal(file));
        font.getData().setScale(role.scale());
        font.setUseIntegerPositions(true);
        font.getRegion().getTexture().setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        BitmapFont.Glyph question = font.getData().getGlyph('?');
        if (question != null) {
            font.getData().missingGlyph = question;
        }
        return font;
    }
}
