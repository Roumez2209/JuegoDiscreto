package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Container;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.core.ui.theme.Styles;
import com.graphsyndicate.core.ui.theme.Theme;

import java.util.List;

/** Shows a snapshot that changes at the visual reveal, rather than reading storage every frame. */
final class RouletteHistoryWidget extends Table {
    private static final float SIZE = 32;
    private static final float GAP = 4;
    private static final Texture.TextureFilter FILTER = Texture.TextureFilter.Linear;
    private static final Color RED = Color.valueOf("872d39");
    private static final Color BLACK = Color.valueOf("262831");
    private static final Color ZERO = Color.valueOf("1f634b");

    private final Skin skin;
    private final TextureRegion disk;
    private final Rectangle[] digitInk;
    private final Table row = new Table();
    private final Label empty;
    private List<Integer> numbers;
    private int shown = -1;
    private boolean animateNext;

    RouletteHistoryWidget(Skin skin, List<Integer> initial) {
        this.skin = skin;
        numbers = List.copyOf(initial);
        disk = disk(skin);
        digitInk = digitInk(skin);
        setName("Historial de ruleta");
        setTouchable(Touchable.disabled);
        left();
        Label heading = UiText.accent("HISTORIAL DE RULETA", skin);
        add(heading).left().padBottom(7).row();
        empty = UiText.muted("Todavía no hay resultados.", skin);
        add(new Stack(row, empty)).growX().height(SIZE).left();
        row.left();
        empty.setAlignment(Align.left);
        empty.setVisible(numbers.isEmpty());
    }

    void reveal(List<Integer> latest, boolean motion) {
        numbers = List.copyOf(latest);
        shown = -1;
        animateNext = motion;
    }

    @Override public void act(float delta) {
        super.act(delta);
        int count = Math.min(numbers.size(), MathUtils.clamp((int) ((getWidth() + GAP) / (SIZE + GAP)), 0, 12));
        if (count == shown) return;
        shown = count;
        row.clearChildren();
        empty.setVisible(numbers.isEmpty());
        for (int i = 0; i < count; i++) {
            int number = numbers.get(i);
            Image border = new Image(disk);
            border.setColor(i == 0 ? Theme.GOLD : Theme.PANEL_BORDER);
            Image fill = new Image(disk);
            fill.setColor(switch (RouletteWheelGeometry.color(number)) {
                case RED -> RED;
                case BLACK -> BLACK;
                case ZERO -> ZERO;
            });
            Label value = new ChipNumber(Integer.toString(number), skin, digitInk);
            Stack chip = new Stack(border, new Container<>(fill).pad(i == 0 ? 3 : 2).fill(), value);
            chip.setName("Resultado " + number);
            row.add(chip).size(SIZE).padRight(i == count - 1 ? 0 : GAP);
            if (i == 0 && animateNext) {
                chip.getColor().a = .18f;
                chip.addAction(Actions.fadeIn(.33f));
            }
        }
        if (count > 0) animateNext = false;
    }

    private static Rectangle[] digitInk(Skin skin) {
        String key = "roulette-history-digit-ink";
        if (skin.has(key, Rectangle[].class)) return skin.get(key, Rectangle[].class);

        BitmapFont.BitmapFontData font = skin.get(Styles.LABEL_SMALL, Label.LabelStyle.class).font.getData();
        Pixmap atlas = new Pixmap(Gdx.files.internal(font.getImagePath(0)));
        Rectangle[] bounds = new Rectangle[10];
        try {
            for (char digit = '0'; digit <= '9'; digit++) {
                BitmapFont.Glyph glyph = font.getGlyph(digit);
                int left = glyph.width;
                int top = glyph.height;
                int right = 0;
                int bottom = 0;
                for (int y = 0; y < glyph.height; y++) {
                    for (int x = 0; x < glyph.width; x++) {
                        if ((atlas.getPixel(glyph.srcX + x, glyph.srcY + y) & 0xff) == 0) continue;
                        left = Math.min(left, x);
                        right = Math.max(right, x + 1);
                        top = Math.min(top, y);
                        bottom = Math.max(bottom, y + 1);
                    }
                }
                bounds[digit - '0'] = new Rectangle(left, glyph.height - bottom, right - left, bottom - top);
            }
        } finally {
            atlas.dispose();
        }
        skin.add(key, bounds, Rectangle[].class);
        return bounds;
    }

    private static final class ChipNumber extends Label {
        private final Rectangle[] digitInk;

        ChipNumber(String text, Skin skin, Rectangle[] digitInk) {
            super(text, skin, Styles.LABEL_SMALL);
            this.digitInk = digitInk;
        }

        @Override public void layout() {
            var cache = getBitmapFontCache();
            cache.setUseIntegerPositions(false);
            // The cache applies the font's baseline and glyph offsets. Its quads also include transparent atlas padding.
            cache.setText(getText(), 0, 0);
            float[] vertices = cache.getVertices();
            float left = Float.POSITIVE_INFINITY;
            float right = Float.NEGATIVE_INFINITY;
            float bottom = Float.POSITIVE_INFINITY;
            float top = Float.NEGATIVE_INFINITY;
            float scaleX = cache.getFont().getScaleX();
            float scaleY = cache.getFont().getScaleY();
            for (int i = 0; i < getText().length(); i++) {
                Rectangle ink = digitInk[getText().charAt(i) - '0'];
                // Each cached glyph has four vertices of five floats, starting at the lower left.
                float x = vertices[i * 20] + ink.x * scaleX;
                float y = vertices[i * 20 + 1] + ink.y * scaleY;
                left = Math.min(left, x);
                right = Math.max(right, x + ink.width * scaleX);
                bottom = Math.min(bottom, y);
                top = Math.max(top, y + ink.height * scaleY);
            }
            cache.setText(getText(), (getWidth() - left - right) / 2, (getHeight() - bottom - top) / 2);
        }
    }

    private static TextureRegion disk(Skin skin) {
        String key = "roulette-history-disk";
        if (!skin.has(key, TextureRegion.class)) {
            Pixmap pixels = new Pixmap(64, 64, Pixmap.Format.RGBA8888);
            pixels.setColor(Color.WHITE);
            pixels.fillCircle(32, 32, 31);
            Texture texture = new Texture(pixels);
            pixels.dispose();
            texture.setFilter(FILTER, FILTER);
            skin.add(key, texture, Texture.class);
            skin.add(key, new TextureRegion(texture), TextureRegion.class);
        }
        return skin.getRegion(key);
    }
}
