package com.graphsyndicate.core.screens;

import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Scaling;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.audio.AudioManager.Cue;
import com.graphsyndicate.core.audio.AudioManager.MusicMix;
import com.graphsyndicate.core.session.SessionController;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.Panel;
import com.graphsyndicate.core.ui.TableCharacterPose;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.domain.GameStatus;

final class CasinoFinale extends Panel {
    private boolean completed;

    CasinoFinale(GraphSyndicateGame game, SessionController session, GameStatus status, Runnable done) {
        super(game.skin(), Look.DARK);
        Skin skin = game.skin();
        boolean won = status == GameStatus.WON;
        boolean analytical = session.character() != null && session.character().hasCat();
        pad(18);
        add(UiText.title(won ? "EL ORÁCULO CEDE" : "EL CASINO CIERRA SUS PUERTAS", skin)).padBottom(14).row();
        Group scene = new Group();
        place(scene, picture(skin, "booth", 760, 280), 0, 0);
        var host = picture(skin, won ? "dealer-oracle" : "owner", 280, 225);
        var leftDoor = picture(skin, "door-leaf", 220, 270);
        var rightDoor = picture(skin, "door-leaf", 220, 270);
        place(scene, host, 450, 32);
        place(scene, leftDoor, 0, 4);
        place(scene, rightDoor, 540, 4);
        leftDoor.setVisible(false);
        rightDoor.setVisible(false);
        host.getColor().a = 0;
        TableCharacterPose protagonist = session.presentation() == null ? null
                : new TableCharacterPose(game, session.presentation());
        if (protagonist != null) {
            protagonist.setSize(255, 232);
            place(scene, protagonist, 86, 18);
        }
        var companionArt = game.characterArt().region(analytical ? "gato/sentado" : "tato/sentado");
        Image companion = companionArt == null ? null : new Image(companionArt);
        if (companion != null) {
            companion.setScaling(Scaling.fit);
            companion.setSize(91, 94);
            place(scene, companion, 247, 18);
        }
        add(scene).size(760, 280).row();
        var speech = UiText.accent(won ? "El Oráculo inclina la cabeza." : "El encargado se acerca a la mesa.", skin);
        add(speech).height(48).row();
        Runnable finish = () -> {
            if (completed) return;
            completed = true;
            clearActions();
            game.audio().setMusicMix(MusicMix.NORMAL);
            done.run();
        };
        Table controls = new Table();
        controls.add(new CasinoButton("Omitir escena", CasinoButton.Variant.SECONDARY, skin, finish))
                .height(43).minWidth(195);
        add(controls).row();

        game.audio().setMusicMix(MusicMix.CHIPS);
        addAction(Actions.sequence(Actions.delay(.55f), Actions.run(() -> {
            host.addAction(Actions.parallel(Actions.fadeIn(.6f), Actions.moveBy(-32, 0, .6f)));
            game.audio().play(Cue.DIALOGUE);
            speech.setText(won ? "Oráculo · «Has demostrado tu lógica. El casino se inclina ante ti.»"
                    : "Encargado · «Me temo que su tiempo aquí ha terminado.»");
        }), Actions.delay(2.1f), Actions.run(() -> {
            speech.setText(won ? (analytical ? "«Una demostración completa.»" : "«¡Lo conseguimos, Tato!»")
                    : (analytical ? "«Tomaré nota para la próxima.»" : "«Vamos, Tato. Hoy toca marcharse.»"));
            if (protagonist != null) {
                protagonist.addAction(Actions.parallel(Actions.moveBy(won ? 90 : -200, 0, 1.25f,
                        Interpolation.sine), Actions.alpha(won ? 1f : .12f, 1.25f)));
            }
            if (companion != null) {
                companion.addAction(Actions.moveBy(won ? 94 : -220, won ? 11 : 0, 1.15f, Interpolation.sine));
            }
            if (won) game.audio().play(Cue.VICTORY);
        }), Actions.delay(1.65f), Actions.run(() -> {
            speech.setText(won ? "El salón celebra al vencedor." : "Las puertas se cierran.");
            game.audio().play(won ? Cue.PROFILE_WIN : Cue.DOOR);
            if (!won) {
                leftDoor.setVisible(true);
                rightDoor.setVisible(true);
                leftDoor.addAction(Actions.moveTo(164, 4, .82f, Interpolation.sine));
                rightDoor.addAction(Actions.moveTo(378, 4, .82f, Interpolation.sine));
            }
        }), Actions.delay(1.4f), Actions.run(finish)));
    }

    private static Image picture(Skin skin, String region, float width, float height) {
        var image = new Image(skin.getRegion(region));
        image.setScaling(Scaling.fit);
        image.setSize(width, height);
        return image;
    }

    private static void place(Group scene, com.badlogic.gdx.scenes.scene2d.Actor actor, float x, float y) {
        actor.setPosition(x, y);
        scene.addActor(actor);
    }
}
