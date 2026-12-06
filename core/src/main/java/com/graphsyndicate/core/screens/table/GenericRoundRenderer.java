package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.core.ui.ViewItemWidget;
import com.graphsyndicate.core.ui.theme.Theme;
import com.graphsyndicate.domain.table.ActionOption;
import com.graphsyndicate.domain.table.RoundView;
import com.graphsyndicate.domain.table.ViewItem;

import java.util.function.Consumer;

/**
 * Renders any {@link RoundView}: its items by {@code ViewKind} and one button per
 * {@link ActionOption}, in the order published by the table.
 */
public final class GenericRoundRenderer implements RoundRenderer {

    private static final int ITEMS_PER_ROW = 5;
    private static final int ACTIONS_PER_ROW = 4;

    @Override
    public Actor render(RoundView view, Skin skin, Consumer<ActionOption> onAction) {
        Table content = new Table();

        Table items = new Table();
        int column = 0;
        for (ViewItem item : view.items()) {
            items.add(ViewItemWidget.create(item, skin)).pad(Theme.PAD_S).top();
            if (++column % ITEMS_PER_ROW == 0) {
                items.row();
            }
        }
        if (view.items().isEmpty()) {
            items.add(UiText.muted("La mesa no publicó elementos visibles.", skin));
        }
        ScrollPane itemPane = new ScrollPane(items);
        itemPane.setFadeScrollBars(false);
        content.add(itemPane).grow().minHeight(150).row();

        Table actions = new Table();
        int actionColumn = 0;
        for (ActionOption option : view.actions()) {
            actions.add(new CasinoButton(option.label(), CasinoButton.Variant.PRIMARY, skin,
                    () -> onAction.accept(option))).minWidth(Theme.BUTTON_MIN_WIDTH).height(Theme.BUTTON_HEIGHT)
                    .pad(Theme.PAD_S);
            if (++actionColumn % ACTIONS_PER_ROW == 0) {
                actions.row();
            }
        }
        if (view.actions().isEmpty() && !view.finished()) {
            actions.add(UiText.muted("No hay acciones disponibles en este momento.", skin));
        }
        if (actions.hasChildren()) {
            ScrollPane actionPane = new ScrollPane(actions);
            actionPane.setFadeScrollBars(false);
            content.add(actionPane).growX().height(Math.min(actions.getPrefHeight(), 155)).padTop(Theme.PAD_S);
        }
        return content;
    }
}
