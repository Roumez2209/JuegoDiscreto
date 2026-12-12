package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import com.graphsyndicate.core.audio.AudioManager.Cue;
import com.graphsyndicate.core.ui.theme.Styles;
import java.util.function.Consumer;

final class PokerDealAnimation {
    // Fly the back from the dealer. The published face appears only when the card lands.
    static void deal(Table frame, float delay, Image dealer, Skin skin, Consumer<Cue> sound) {
        var face = frame.getChildren().first();
        face.setVisible(false);
        var back = new Image(skin.getRegion(Styles.CARD_BACK));
        frame.addActor(back);
        back.setVisible(false);
        back.addAction(Actions.sequence(Actions.delay(delay), Actions.run(() -> {
            frame.validate();
            Vector2 from = dealer.localToActorCoordinates(frame,
                    new Vector2(dealer.getWidth() / 2, dealer.getHeight() / 2));
            back.setSize(face.getWidth(), face.getHeight());
            back.setOrigin(Align.center);
            back.setPosition(from.x, from.y, Align.center);
            back.setScale(.45f);
            back.setRotation(-24);
            back.setVisible(true);
            sound.accept(Cue.CARD_SLIDE);
            back.addAction(Actions.sequence(Actions.parallel(
                    Actions.moveTo(face.getX(), face.getY(), .34f, Interpolation.pow3Out),
                    Actions.rotateTo(0, .34f, Interpolation.sineOut),
                    Actions.scaleTo(1, 1, .34f, Interpolation.sineOut)),
                    Actions.run(() -> face.setVisible(true)), Actions.removeActor()));
        })));
    }

    static void flipHouseCard(Table frame, int index, String face, Skin skin, Consumer<Cue> sound) {

        frame.addAction(Actions.sequence(Actions.delay(.72f + .18f * index),
                Actions.scaleTo(.04f, 1.05f, .14f, Interpolation.sineIn),
                Actions.run(() -> {
                    frame.clearChildren();
                    frame.add(new PokerCardActor(face, skin)).grow();
                    sound.accept(Cue.CARD_FLIP);
                }),
                Actions.scaleTo(1f, 1f, .18f, Interpolation.sineOut)));
    }
}
