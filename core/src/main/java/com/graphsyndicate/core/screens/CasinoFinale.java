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

final class CasinoFinale extends Panel {
    private boolean completed;

    CasinoFinale(GraphSyndicateGame game, SessionController session, Runnable done) {
        super(game.skin(), Look.DARK);
        Skin skin = game.skin();
        boolean analytical = session.character() != null && session.character().hasCat();
        pad(18);
        add(UiText.title("EL ORÁCULO CEDE", skin)).padBottom(14).row();
        Group scene = new Group();
        place(scene, picture(skin, "booth", 760, 280), 0, 0);
        var host = picture(skin, "dealer-oracle", 280, 225);
        place(scene, host, 392, 32);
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
        var speech = UiText.accent("El Oráculo inclina la cabeza.", skin);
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
            speech.setText("Oráculo · «Has demostrado tu lógica. El casino se inclina ante ti.»");
        }), Actions.delay(2.1f), Actions.run(() -> {
            speech.setText(analytical ? "«Una demostración completa.»" : "«¡Lo conseguimos, Tato!»");
            if (protagonist != null) {
                protagonist.addAction(Actions.moveBy(90, 0, 1.25f, Interpolation.sine));
            }
            if (companion != null) {
                companion.addAction(Actions.moveBy(94, 11, 1.15f, Interpolation.sine));
            }
            game.audio().play(Cue.VICTORY);
        }), Actions.delay(1.65f), Actions.run(() -> {
            speech.setText("El salón celebra al vencedor.");
            game.audio().play(Cue.PROFILE_WIN);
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
