package com.graphsyndicate.core.ui.theme;

import com.badlogic.gdx.graphics.Color;

/**
 * Single source of truth for the retro casino look: palette, spacing and virtual resolution.
 * Screens and components read these values instead of declaring their own colors or sizes.
 */
public final class Theme {

    /** Virtual resolution. ExtendViewport keeps this area visible and extends it on other aspect ratios. */
    public static final float VIRTUAL_WIDTH = 1280f;
    public static final float VIRTUAL_HEIGHT = 720f;

    // Background and felt.
    public static final Color BACKGROUND = hex("101923");
    public static final Color FELT = hex("10291f");
    public static final Color FELT_PATTERN = hex("143426");

    // Panels.
    public static final Color PANEL = hex("132a23");
    public static final Color PANEL_BORDER = hex("776240");
    public static final Color PANEL_DARK = hex("101d1d");

    // Accents.
    public static final Color GOLD = hex("e9bd70");
    public static final Color GOLD_HOVER = hex("ffd877");
    public static final Color GOLD_DARK = hex("b8862b");
    public static final Color GOLD_BORDER = hex("5e4310");
    public static final Color RED = hex("d63c4b");
    public static final Color RED_HOVER = hex("ff8c91");
    public static final Color RED_DARK = hex("9e2633");
    public static final Color RED_BORDER = hex("4d1219");
    public static final Color BLUE = hex("3c5aa6");
    public static final Color BLUE_HOVER = hex("5374c9");
    public static final Color BLUE_DARK = hex("2a3f78");
    public static final Color BLUE_BORDER = hex("141f3d");
    public static final Color BLUE_LIGHT = hex("7fa6ff");

    public static final Color BUTTON_MUTED = hex("a39983");
    public static final Color BUTTON_RED = hex("e59a98");
    public static final Color EMBER = hex("e4a958");

    // Text.
    public static final Color CREAM = hex("f2dfab");
    public static final Color INK = hex("1b1a20");
    public static final Color MUTED = hex("bab59b");

    // States.
    public static final Color SUCCESS = hex("4cc38a");
    public static final Color WARNING = hex("f2a14e");
    public static final Color DISABLED = hex("33374a");
    public static final Color DISABLED_BORDER = hex("1c1f2b");
    public static final Color DISABLED_TEXT = hex("6d7287");
    public static final Color SHADOW = new Color(0f, 0f, 0f, 0.45f);
    public static final Color DIM = new Color(0f, 0f, 0f, 0.65f);

    // Spacing and sizes.
    public static final float PAD_XS = 4f;
    public static final float PAD_S = 8f;
    public static final float PAD_M = 16f;
    public static final float PAD_L = 28f;
    public static final float BUTTON_HEIGHT = 56f;
    public static final float BUTTON_MIN_WIDTH = 200f;

    private Theme() {
    }

    private static Color hex(String rgb) {
        return Color.valueOf(rgb);
    }
}
