package com.graphsyndicate.core.ui;

import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.graphsyndicate.core.ui.theme.Theme;

/** Top bar: screen title on the left, navigation buttons on the right. */
public class NavigationBar extends Table {

    private final Skin skin;
    private final Label title;
    private final Table buttons = new Table();

    public NavigationBar(String title, Skin skin) {
        this.skin = skin;
        this.title = UiText.heading(title, skin);
        add(this.title).expandX().left();
        add(buttons).right();
    }

    public void setTitle(String text) {
        title.setText(text);
    }

    public CasinoButton addButton(String text, CasinoButton.Variant variant, Runnable onClick) {
        CasinoButton button = new CasinoButton(text, variant, skin, onClick);
        buttons.add(button).height(Theme.BUTTON_HEIGHT - 8).minWidth(140).padLeft(Theme.PAD_S);
        return button;
    }
}
