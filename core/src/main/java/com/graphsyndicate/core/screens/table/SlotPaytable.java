package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.graphsyndicate.core.ui.Panel;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.domain.games.slot.SlotRules;

final class SlotPaytable extends Panel {
    SlotPaytable(Skin skin, SlotArtwork art) {
        super(skin, Look.DARK);
        setName("Tabla de premios SLOT");
        setTouchable(Touchable.enabled);
        pad(8, 26, 7, 26);
        add(UiText.heading("Tabla de premios", skin)).colspan(2).padBottom(2).row();
        add(combination(art, 3, 3, 3)).left();
        add(UiText.accent("3 iguales  ·  " + SlotRules.JACKPOT_PAYOUT + " fichas", skin))
                .expandX().right().row();
        add(combination(art, 2, 4, 2)).left();
        add(UiText.accent("2 iguales  ·  " + SlotRules.PAIR_PAYOUT + " fichas", skin))
                .expandX().right().row();
        var family = new Table();
        for (int index = 0; index < SlotRules.SYMBOLS.size(); index++) {
            family.add(new Image(art.symbol(index))).size(34).padRight(5);
        }
        add(family).left().padTop(2);
        add(UiText.small("Cualquier símbolo · cualquier posición", skin)).right();
    }

    private static Table combination(SlotArtwork art, int... indices) {
        Table row = new Table();
        for (int i = 0; i < indices.length; i++) {
            var sprite = new Image(art.symbol(indices[i]));
            if (i == 1 && indices[0] != indices[i]) sprite.setColor(new Color(1, 1, 1, .5f));
            row.add(sprite).size(49).padRight(6);
        }
        return row;
    }
}
