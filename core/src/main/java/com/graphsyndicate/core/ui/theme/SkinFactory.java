package com.graphsyndicate.core.ui.theme;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.Window;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.NinePatchDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.TiledDrawable;

/**
 * Builds the shared Scene2D {@link Skin} from code. Every texture is generated with {@link Pixmap}
 * (no third-party art) and registered in the skin, so {@link Skin#dispose()} releases all of them,
 * together with the fonts. The game owns the returned skin; screens must never dispose it.
 */
public final class SkinFactory {

    private static final int RADIUS = 10;
    private static final int BORDER = 3;
    private static final int SHADOW = 5;

    private SkinFactory() {
    }

    public static Skin create() {
        Skin skin = new Skin();
        addPixel(skin);
        addFonts(skin);
        addLabelStyles(skin);
        addDrawables(skin);
        addButtonStyles(skin);
        addWindowStyle(skin);
        return skin;
    }

    private static void addPixel(Skin skin) {
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE);
        pixmap.fill();
        Texture texture = register(skin, "white", pixmap);
        skin.add(Styles.WHITE, new TextureRegion(texture));
    }

    private static void addFonts(Skin skin) {
        for (FontConfig.Role role : FontConfig.Role.values()) {
            skin.add(role.skinName(), FontConfig.load(role), BitmapFont.class);
        }
    }

    private static BitmapFont font(Skin skin, FontConfig.Role role) {
        return skin.getFont(role.skinName());
    }

    private static void addLabelStyles(Skin skin) {
        label(skin, Styles.LABEL_TITLE, FontConfig.Role.TITLE, Theme.GOLD);
        label(skin, Styles.LABEL_HEADING, FontConfig.Role.HEADING, Theme.CREAM);
        label(skin, Styles.LABEL_BODY, FontConfig.Role.BODY, Theme.CREAM);
        label(skin, Styles.LABEL_ACCENT, FontConfig.Role.BODY, Theme.GOLD);
        label(skin, Styles.LABEL_MUTED, FontConfig.Role.SMALL, Theme.MUTED);
        label(skin, Styles.LABEL_SMALL, FontConfig.Role.SMALL, Theme.CREAM);
        label(skin, Styles.LABEL_INK, FontConfig.Role.HEADING, Theme.INK);
        label(skin, Styles.LABEL_VALUE, FontConfig.Role.HEADING, Theme.GOLD);
        label(skin, Styles.LABEL_TINTABLE, FontConfig.Role.HEADING, Color.WHITE);
    }

    private static void label(Skin skin, String name, FontConfig.Role role, Color color) {
        skin.add(name, new Label.LabelStyle(font(skin, role), new Color(color)));
    }

    private static void addDrawables(Skin skin) {
        drawable(skin, Styles.PANEL, rounded(skin, Styles.PANEL, Theme.PANEL, Theme.PANEL_BORDER, RADIUS, BORDER, SHADOW, false, 16, 14));
        drawable(skin, Styles.PANEL_DARK, rounded(skin, Styles.PANEL_DARK, Theme.PANEL_DARK, Theme.PANEL_BORDER, RADIUS, BORDER, 0, false, 12, 10));
        drawable(skin, Styles.PANEL_HIGHLIGHT, rounded(skin, Styles.PANEL_HIGHLIGHT, Theme.PANEL, Theme.GOLD, RADIUS, BORDER, SHADOW, false, 16, 14));
        drawable(skin, Styles.BADGE, rounded(skin, Styles.BADGE, Theme.PANEL_DARK, Theme.GOLD_DARK, 6, 2, 0, false, 8, 3));
        drawable(skin, Styles.CARD_FACE, rounded(skin, Styles.CARD_FACE, Theme.CREAM, Theme.GOLD_DARK, 8, BORDER, 4, false, 8, 8));
        drawable(skin, Styles.CARD_BACK, rounded(skin, Styles.CARD_BACK, Theme.RED_DARK, Theme.CREAM, 8, BORDER, 4, false, 8, 8));
        drawable(skin, Styles.REEL, rounded(skin, Styles.REEL, Theme.PANEL_DARK, Theme.GOLD, 8, BORDER, 4, false, 8, 8));
        drawable(skin, Styles.FELT, felt(skin));
        drawable(skin, Styles.CHIP, new TextureRegionDrawable(rings(skin, Styles.CHIP, 36,
                Theme.GOLD_BORDER, Theme.GOLD, Theme.RED, Theme.CREAM)));
        drawable(skin, Styles.NODE, new TextureRegionDrawable(rings(skin, Styles.NODE, 96,
                new Color(0.55f, 0.55f, 0.6f, 1f), Color.WHITE, new Color(0.88f, 0.88f, 0.9f, 1f))));
        drawable(skin, Styles.STREAK, new TextureRegionDrawable(diamond(skin, Styles.STREAK, 30)));
    }

    private static void addButtonStyles(Skin skin) {
        button(skin, Styles.BUTTON_PRIMARY, Theme.GOLD, Theme.GOLD_HOVER, Theme.GOLD_DARK, Theme.GOLD_BORDER, Theme.INK);
        button(skin, Styles.BUTTON_SECONDARY, Theme.BLUE, Theme.BLUE_HOVER, Theme.BLUE_DARK, Theme.BLUE_BORDER, Theme.CREAM);
        button(skin, Styles.BUTTON_DANGER, Theme.RED, Theme.RED_HOVER, Theme.RED_DARK, Theme.RED_BORDER, Theme.CREAM);
    }

    private static void button(Skin skin, String name, Color face, Color hover, Color pressed, Color border, Color text) {
        Drawable up = rounded(skin, name + "-up", face, border, RADIUS, BORDER, SHADOW, false, 22, 10);
        Drawable over = rounded(skin, name + "-over", hover, border, RADIUS, BORDER, SHADOW, false, 22, 10);
        Drawable down = rounded(skin, name + "-down", pressed, border, RADIUS, BORDER, SHADOW, true, 22, 10);
        Drawable disabled = rounded(skin, name + "-disabled", Theme.DISABLED, Theme.DISABLED_BORDER, RADIUS, BORDER, SHADOW,
                false, 22, 10);
        TextButton.TextButtonStyle style = new TextButton.TextButtonStyle(up, down, null, font(skin, FontConfig.Role.BODY));
        style.over = over;
        style.disabled = disabled;
        style.fontColor = new Color(text);
        style.overFontColor = new Color(text);
        style.downFontColor = new Color(text);
        style.disabledFontColor = new Color(Theme.DISABLED_TEXT);
        skin.add(name, style);
    }

    private static void addWindowStyle(Skin skin) {
        Drawable background = rounded(skin, "window", Theme.PANEL, Theme.GOLD, RADIUS, BORDER, SHADOW, false, 24, 20);
        Window.WindowStyle style = new Window.WindowStyle(font(skin, FontConfig.Role.HEADING), new Color(Theme.GOLD), background);
        style.stageBackground = new TextureRegionDrawable(skin.getRegion(Styles.WHITE)).tint(Theme.DIM);
        skin.add("default", style);
    }

    private static void drawable(Skin skin, String name, Drawable drawable) {
        skin.add(name, drawable, Drawable.class);
    }

    /** Creates a texture, registers it in the skin (which then owns it) and disposes the pixmap. */
    private static Texture register(Skin skin, String name, Pixmap pixmap) {
        Texture texture = new Texture(pixmap);
        pixmap.dispose();
        skin.add(name + "-texture", texture, Texture.class);
        return texture;
    }

    /**
     * Rounded rectangle nine-patch with an optional drop shadow. The pressed variant draws the face
     * where the shadow was and moves the content down, which gives buttons a physical press effect.
     */
    private static Drawable rounded(Skin skin, String name, Color fill, Color border, int radius, int borderWidth,
                                    int shadow, boolean pressed, int padX, int padY) {
        int face = radius * 2 + 4;
        Pixmap pixmap = new Pixmap(face, face + shadow, Pixmap.Format.RGBA8888);
        pixmap.setBlending(Pixmap.Blending.None);
        int faceY = pressed ? shadow : 0;
        if (shadow > 0 && !pressed) {
            pixmap.setColor(Theme.SHADOW);
            fillRounded(pixmap, 0, shadow, face, face, radius);
        }
        pixmap.setColor(border);
        fillRounded(pixmap, 0, faceY, face, face, radius);
        pixmap.setColor(fill);
        fillRounded(pixmap, borderWidth, faceY + borderWidth, face - 2 * borderWidth, face - 2 * borderWidth,
                Math.max(0, radius - borderWidth));
        Texture texture = register(skin, name, pixmap);

        int split = radius + 1;
        int top = split + (pressed ? shadow : 0);
        int bottom = split + (pressed ? 0 : shadow);
        NinePatch patch = new NinePatch(texture, split, split, top, bottom);
        patch.setPadding(padX, padX, padY + (pressed ? shadow : 0), padY + (pressed ? 0 : shadow));
        return new NinePatchDrawable(patch);
    }

    private static void fillRounded(Pixmap pixmap, int x, int y, int width, int height, int radius) {
        if (radius <= 0) {
            pixmap.fillRectangle(x, y, width, height);
            return;
        }
        pixmap.fillRectangle(x + radius, y, width - 2 * radius, height);
        pixmap.fillRectangle(x, y + radius, width, height - 2 * radius);
        pixmap.fillCircle(x + radius, y + radius, radius);
        pixmap.fillCircle(x + width - radius - 1, y + radius, radius);
        pixmap.fillCircle(x + radius, y + height - radius - 1, radius);
        pixmap.fillCircle(x + width - radius - 1, y + height - radius - 1, radius);
    }

    /** Concentric circles, from the outer color to the inner one. */
    private static TextureRegion rings(Skin skin, String name, int size, Color... colors) {
        Pixmap pixmap = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        pixmap.setBlending(Pixmap.Blending.None);
        int center = size / 2;
        float step = (size / 2f) / (colors.length + 1);
        for (int i = 0; i < colors.length; i++) {
            pixmap.setColor(colors[i]);
            int radius = Math.round(size / 2f - 1 - (i == 0 ? 0 : step * (i + 0.5f)));
            pixmap.fillCircle(center, center, Math.max(1, radius));
        }
        Texture texture = register(skin, name, pixmap);
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        return new TextureRegion(texture);
    }

    private static TextureRegion diamond(Skin skin, String name, int size) {
        Pixmap pixmap = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        pixmap.setBlending(Pixmap.Blending.None);
        fillDiamond(pixmap, size, 0, Theme.RED_BORDER);
        fillDiamond(pixmap, size, 3, Theme.RED);
        fillDiamond(pixmap, size, 9, Theme.GOLD);
        Texture texture = register(skin, name, pixmap);
        return new TextureRegion(texture);
    }

    private static void fillDiamond(Pixmap pixmap, int size, int inset, Color color) {
        int c = size / 2;
        int max = size - 1 - inset;
        pixmap.setColor(color);
        pixmap.fillTriangle(c, inset, max, c, inset, c);
        pixmap.fillTriangle(c, max, max, c, inset, c);
    }

    /** Small repeating felt pattern for screen backgrounds. */
    private static Drawable felt(Skin skin) {
        int size = 28;
        Pixmap pixmap = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        pixmap.setColor(Theme.FELT);
        pixmap.fill();
        fillDiamond(pixmap, size, 9, Theme.FELT_PATTERN);
        Texture texture = register(skin, Styles.FELT, pixmap);
        return new TiledDrawable(new TextureRegion(texture));
    }
}
