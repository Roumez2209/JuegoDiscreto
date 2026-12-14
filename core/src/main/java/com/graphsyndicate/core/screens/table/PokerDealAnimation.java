package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Action;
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
        flipCard(frame, .72f + .18f * index, face, skin, sound);
    }

    static void flipCard(Table frame, float delay, String face, Skin skin, Consumer<Cue> sound) {
        frame.addAction(Actions.sequence(Actions.delay(delay),
                Actions.scaleTo(.04f, 1.05f, .14f, Interpolation.sineIn),
                turn(frame, face, skin, sound),
                Actions.scaleTo(1f, 1f, .18f, Interpolation.sineOut)));
    }

    /** Duración de la carta sorpresa sin contar la espera inicial. */
    static final float SURPRISE_SECONDS = 1.3f;

    // Solo escala y rotación: cambiar la cara invalida el layout y desharía un moveBy.
    static void flipSurpriseCard(Table frame, float delay, String face, Skin skin, Consumer<Cue> sound) {
        float rest = frame.getRotation();
        frame.addAction(Actions.sequence(Actions.delay(delay),
                Actions.scaleTo(1.35f, 1.35f, .18f, Interpolation.sineOut),
                // Temblor creciente antes de revelar.
                Actions.sequence(Actions.rotateBy(3, .07f), Actions.rotateBy(-6, .1f), Actions.rotateBy(8, .1f),
                        Actions.rotateBy(-10, .1f), Actions.rotateTo(rest, .07f)),
                Actions.scaleTo(.04f, 1.14f, .24f, Interpolation.sineIn),
                turn(frame, face, skin, sound),
                Actions.scaleTo(1.35f, 1.35f, .26f, Interpolation.sineOut),
                Actions.parallel(Actions.scaleTo(1, 1, .18f, Interpolation.swingOut),
                        Actions.rotateTo(rest, .18f))));
    }

    private static Action turn(Table frame, String face, Skin skin, Consumer<Cue> sound) {
        return Actions.run(() -> {
            frame.clearChildren();
            frame.add(new PokerCardActor(face, skin)).grow();
            sound.accept(Cue.CARD_FLIP);
        });
    }
}
