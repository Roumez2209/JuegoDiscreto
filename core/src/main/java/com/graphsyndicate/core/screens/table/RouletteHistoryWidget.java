package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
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
    private final Table row = new Table();
    private final Label empty;
    private List<Integer> numbers;
    private int shown = -1;
    private boolean animateNext;

    RouletteHistoryWidget(Skin skin, List<Integer> initial) {
        this.skin = skin;
        numbers = List.copyOf(initial);
        disk = disk(skin);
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
            Label value = UiText.small(Integer.toString(number), skin);
            value.setAlignment(Align.center);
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
