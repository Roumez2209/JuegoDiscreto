package com.graphsyndicate.core.ui.theme;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextTooltip;
import com.badlogic.gdx.scenes.scene2d.ui.Window;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.NinePatchDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.TiledDrawable;

/**
 * Builds the shared Scene2D skin and owns its atlas, fonts and auxiliary textures.
 */
public final class SkinFactory {

    private static final int RADIUS = 10;
    private static final int BORDER = 3;
    private static final int SHADOW = 5;

    private SkinFactory() {
    }

    public static Skin create() {
        Skin skin = new Skin(new TextureAtlas(Gdx.files.internal("casino/casino.atlas")));
        TextureAtlas ticket = new TextureAtlas(Gdx.files.internal("casino/taquilla.atlas"));
        skin.addRegions(ticket);
        skin.add("ticket-atlas", ticket, TextureAtlas.class);
        Texture salon = new Texture(Gdx.files.internal("casino/salon.png"));
        salon.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        skin.add("salon-texture", salon, Texture.class);
        skin.add("salon", new TextureRegion(salon));
        addPixel(skin);
        addFonts(skin);
        addLabelStyles(skin);
        addDrawables(skin);
        addButtonStyles(skin);
        addWindowStyle(skin);
        TextTooltip.TextTooltipStyle tooltip = new TextTooltip.TextTooltipStyle(
                skin.get(Styles.LABEL_SMALL, Label.LabelStyle.class), skin.getDrawable(Styles.PANEL_DARK));
        tooltip.wrapWidth = 300f;
        skin.add("default", tooltip);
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
        drawable(skin, Styles.REEL, rounded(skin, Styles.REEL, Theme.PANEL_DARK, Theme.GOLD, 8, BORDER, 4, false, 8, 8));
        drawable(skin, Styles.FELT, new TiledDrawable(skin.getRegion(Styles.FELT)));
    }

    private static void addButtonStyles(Skin skin) {
        button(skin, Styles.BUTTON_PRIMARY, Color.WHITE);
        button(skin, Styles.BUTTON_SECONDARY, Theme.BUTTON_MUTED);
        button(skin, Styles.BUTTON_DANGER, Theme.BUTTON_RED);
    }

    private static void button(Skin skin, String name, Color tint) {
        Drawable up = buttonPatch(skin, tint);
        Drawable over = buttonPatch(skin, new Color(tint).lerp(Color.WHITE, 0.55f));
        Drawable down = buttonPatch(skin, new Color(tint).mul(0.77f, 0.78f, 0.78f, 1f));
        Drawable disabled = buttonPatch(skin, Theme.DISABLED_TEXT);
        TextButton.TextButtonStyle style = new TextButton.TextButtonStyle(up, down, null, font(skin, FontConfig.Role.BODY));
        style.over = over;
        style.pressedOffsetY = -3f;
        style.unpressedOffsetY = 1f;
        style.disabled = disabled;
        style.fontColor = new Color(Theme.CREAM);
        style.overFontColor = new Color(Theme.GOLD_HOVER);
        style.downFontColor = new Color(Theme.CREAM);
        style.disabledFontColor = new Color(Theme.DISABLED_TEXT);
        skin.add(name, style);
    }

    private static Drawable buttonPatch(Skin skin, Color tint) {
        NinePatch patch = new NinePatch(skin.getRegion("button"), 19, 19, 6, 8);
        patch.setColor(tint);
        patch.setPadding(20, 20, 8, 10);
        return new NinePatchDrawable(patch);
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
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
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
        int step = Math.max(1, radius / 3);
        for (int offset = step; offset < radius; offset += step) {
            int inset = Math.max(step, radius - offset);
            pixmap.fillRectangle(x + inset, y + offset, width - 2 * inset, height - 2 * offset);
        }
    }
}
