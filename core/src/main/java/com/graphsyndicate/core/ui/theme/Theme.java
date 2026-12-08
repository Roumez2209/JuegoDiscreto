package com.graphsyndicate.core.ui.theme;

import com.badlogic.gdx.graphics.Color;

/**
 * Single source of truth for the retro casino look: palette, spacing and virtual resolution.
 * Screens and components read these values instead of declaring their own colors or sizes.
 */
public final class Theme {

    /** Reference world shared by every scene. */
    public static final int REFERENCE_WIDTH = 1920;
    public static final int REFERENCE_HEIGHT = 1080;
    public static final float MEDALLION_WIDTH = 266f;
    public static final float MEDALLION_HEIGHT = 164f;
    public static final float MEDALLION_TALL_HEIGHT = 181f;

    // Background and felt.
    public static final Color BACKGROUND = hex("101923");
    public static final Color FELT = hex("10291f");
    public static final Color FELT_PATTERN = hex("143426");

    // Panels.
    public static final Color PANEL = hex("113b35");
    public static final Color PANEL_BORDER = hex("a47a49");
    public static final Color PANEL_DARK = hex("101d1d");

    // Accents.
    public static final Color GOLD = hex("ffcf68");
    public static final Color GOLD_HOVER = hex("ffd877");
    public static final Color GOLD_DARK = hex("b8862b");
    public static final Color GOLD_BORDER = hex("5e4310");
    public static final Color RED = hex("d63c4b");
    public static final Color RED_HOVER = hex("ff627d");
    public static final Color RED_DARK = hex("9e2633");
    public static final Color RED_BORDER = hex("4d1219");
    public static final Color BLUE = hex("3c5aa6");
    public static final Color BLUE_HOVER = hex("5374c9");
    public static final Color BLUE_DARK = hex("2a3f78");
    public static final Color BLUE_BORDER = hex("141f3d");
    public static final Color BLUE_LIGHT = hex("6bb7ff");

    public static final Color BUTTON_MUTED = hex("beadb0");
    public static final Color BUTTON_RED = hex("ffb1bc");
    public static final Color EMBER = hex("ff9f3d");

    // Text.
    public static final Color CREAM = hex("f2dfab");
    public static final Color INK = hex("1b1a20");
    public static final Color MUTED = hex("bab59b");

    // States.
    public static final Color SUCCESS = hex("47f4a6");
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
