package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.core.ui.theme.Styles;
import com.graphsyndicate.domain.games.poker.PokerAction;
import com.graphsyndicate.domain.table.*;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Draws public slots; an empty felt position is distinct from a dealt, face-down card. */
public final class PokerRoundRenderer implements RoundRenderer {
    @Override
    public Board render(RoundView view, Skin skin, Consumer<ActionOption> onAction) {
        return new Board(view, skin, onAction);
    }

    static String card(RoundView view, String zone, int index) {
        String id = zone + ".card." + index;
        for (ViewItem item : view.items()) {
            if (item.kind() == ViewKind.CARD && item.id().equals(id)) return item.value();
        }
        return null;
    }

    static final class Board extends Table {
        private final Skin skin;
        private final List<CasinoButton> buttons = new ArrayList<>();

        Board(RoundView view, Skin skin, Consumer<ActionOption> onAction) {
            this.skin = skin;
            zone(view, "house", "Casa");
            zone(view, "community", "Comunitarias");
            zone(view, "player", "Tu mano");
            for (ViewItem item : view.items()) {
                if (item.kind() != ViewKind.CARD) {
                    add(UiText.wrap(UiText.body(item.label() + ": " + item.value(), skin))).growX().row();
                }
            }
            Table controls = new Table();
            for (ActionOption option : view.actions()) {
                CasinoButton.Variant style = option.action() == PokerAction.FOLD
                        ? CasinoButton.Variant.SECONDARY : CasinoButton.Variant.PRIMARY;
                CasinoButton button = new CasinoButton(option.label(), style, skin, () -> onAction.accept(option));
                buttons.add(button);
                controls.add(button).minWidth(160).height(54).pad(5);
            }
            add(controls).padTop(4);
        }

        private void zone(RoundView view, String zone, String title) {
            Table strip = new Table();
            strip.add(UiText.accent(title, skin)).width(175).left();
            for (int i = 0; i < 3; i++) {
                Table slot = new Table();
                slot.setBackground(skin.getDrawable(Styles.BADGE));
                slot.pad(3);
                String value = card(view, zone, i);
                if (value != null) slot.add(new PokerCardActor(value, skin)).grow();
                strip.add(slot).size(90, 116).pad(4);
            }
            add(strip).pad(3).row();
        }
    }
}
