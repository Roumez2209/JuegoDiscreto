package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import com.graphsyndicate.core.ui.Panel;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.domain.table.RoundOutcome;
import com.graphsyndicate.domain.table.RoundView;

final class PokerComparison {
    private static Table handColumn(Skin skin, RoundView view, boolean player, boolean animate) {
        boolean winner = player ? view.outcome() == RoundOutcome.WON : view.outcome() == RoundOutcome.LOST;
        Panel column = new Panel(skin, winner ? Panel.Look.HIGHLIGHT : Panel.Look.DARK);
        column.pad(5);
        column.add(UiText.accent(player ? "TU MANO" : "CASA", skin)).row();
        Table faces = new Table();
        for (String face : PokerHandCaption.faces(view, player)) {
            var card = new PokerCardActor(face, skin, true);
            if (animate) {
                // Alternate seats so the eye can follow each pair of published cards.
                float delay = .08f + faces.getChildren().size * .15f + (player ? 0f : .075f);
                card.setTransform(true);
                card.setOrigin(20.5f, 24);
                card.setScale(.16f, .82f);
                card.setRotation(player ? -9 : 9);
                card.getColor().a = 0;
                card.addAction(Actions.sequence(Actions.delay(delay), Actions.parallel(
                        Actions.fadeIn(.13f), Actions.rotateTo(0, .22f, Interpolation.sineOut),
                        Actions.scaleTo(1, 1, .22f, Interpolation.swingOut))));
            }
            faces.add(card).size(41, 48).pad(2);
        }
        column.add(faces).row();
        var caption = UiText.wrap(UiText.small(PokerHandCaption.describe(view, player), skin));
        caption.setAlignment(Align.center);
        column.add(caption).width(145).row();
        if (animate && winner) {
            // Pulse once after the last face settles, then return to reading size.
            column.setTransform(true);
            column.addAction(Actions.sequence(Actions.delay(.72f),
                    Actions.run(() -> column.setOrigin(Align.center)),
                    Actions.scaleTo(1.045f, 1.045f, .12f, Interpolation.sineOut),
                    Actions.scaleTo(1, 1, .19f, Interpolation.sineIn)));
        }
        return column;
    }

    // Both the felt and the cinematic read the same published cards and tie breaker.
    static Table create(Skin skin, RoundView view, boolean animate) {
        Table comparison = new Table();
        comparison.add(handColumn(skin, view, true, animate)).width(160).top().padRight(4);
        comparison.add(handColumn(skin, view, false, animate)).width(160).top().padLeft(4).row();
        var reason = UiText.wrap(UiText.body(PokerHandCaption.reason(view), skin));
        reason.setName("Explicación de la mano");
        if (animate) {
            reason.getColor().a = 0;
            reason.addAction(Actions.sequence(Actions.delay(.88f), Actions.fadeIn(.20f)));
        }
        comparison.add(reason)
                .colspan(2).width(322).padTop(5);
        return comparison;
    }

}
