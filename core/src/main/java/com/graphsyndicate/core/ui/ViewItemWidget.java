package com.graphsyndicate.core.ui;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import com.graphsyndicate.core.ui.theme.Styles;
import com.graphsyndicate.core.ui.theme.Theme;
import com.graphsyndicate.domain.ViewItem;

/** Draws one {@link ViewItem} according to its {@code kind()}, with its label as caption. */
public final class ViewItemWidget {

    /** Card value that the contract defines for a face-down card. */
    public static final String HIDDEN_CARD = "HIDDEN";

    private ViewItemWidget() {
    }

    public static Actor create(ViewItem item, Skin skin) {
        Table column = new Table();
        switch (item.kind()) {
            case CARD -> column.add(card(item, skin)).size(112, 158);
            case SYMBOL -> column.add(box(item.value(), Styles.REEL, Styles.LABEL_VALUE, skin)).size(124, 124);
            case NUMBER -> column.add(box(item.value(), Styles.PANEL_HIGHLIGHT, Styles.LABEL_VALUE, skin)).minSize(150, 110);
            case LOGIC -> column.add(wrapped(item.value(), Styles.PANEL, Styles.LABEL_HEADING, skin)).width(620);
            case TEXT -> column.add(wrapped(item.value(), Styles.PANEL_DARK, Styles.LABEL_BODY, skin)).width(380);
        }
        column.row();
        column.add(UiText.muted(item.label(), skin)).padTop(Theme.PAD_S);
        return column;
    }

    private static Actor card(ViewItem item, Skin skin) {
        boolean hidden = HIDDEN_CARD.equals(item.value());
        Table card = new Table();
        card.setBackground(skin.getDrawable(hidden ? Styles.CARD_BACK : Styles.CARD_FACE));
        card.add(new Label(hidden ? "?" : item.value(), skin, hidden ? Styles.LABEL_VALUE : Styles.LABEL_INK));
        return card;
    }

    private static Actor box(String value, String background, String labelStyle, Skin skin) {
        Table box = new Table();
        box.setBackground(skin.getDrawable(background));
        box.add(new Label(value, skin, labelStyle));
        return box;
    }

    private static Actor wrapped(String value, String background, String labelStyle, Skin skin) {
        Table box = new Table();
        box.setBackground(skin.getDrawable(background));
        Label label = new Label(value, skin, labelStyle);
        label.setWrap(true);
        label.setAlignment(Align.center);
        box.add(label).growX().pad(Theme.PAD_S);
        return box;
    }
}
