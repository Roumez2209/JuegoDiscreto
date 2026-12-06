package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.core.ui.ViewItemWidget;
import com.graphsyndicate.core.ui.theme.Theme;
import com.graphsyndicate.domain.ActionOption;
import com.graphsyndicate.domain.RoundView;
import com.graphsyndicate.domain.ViewItem;

import java.util.function.Consumer;

/**
 * Renders any {@link RoundView}: its items by {@code ViewKind} and one button per
 * {@link ActionOption}, in the order published by the table.
 */
public final class GenericRoundRenderer implements RoundRenderer {

    private static final int ITEMS_PER_ROW = 5;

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
        content.add(items).expand().center().row();

        Table actions = new Table();
        for (ActionOption option : view.actions()) {
            actions.add(new CasinoButton(option.label(), CasinoButton.Variant.PRIMARY, skin,
                    () -> onAction.accept(option))).minWidth(Theme.BUTTON_MIN_WIDTH).height(Theme.BUTTON_HEIGHT)
                    .pad(Theme.PAD_S);
        }
        if (view.actions().isEmpty() && !view.finished()) {
            actions.add(UiText.muted("No hay acciones disponibles en este momento.", skin));
        }
        content.add(actions).padTop(Theme.PAD_M);
        return content;
    }
}
