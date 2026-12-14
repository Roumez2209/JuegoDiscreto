package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.domain.games.oracle.LogicalOperator;

/** Ejercicio independiente del caso que se está jugando. */
final class OracleTutorial {
    private static final String[] PAGES = {
            "1 / Abre el expediente\nEn el archivo, pulsa una carta para ampliar su pista. Las letras bajo la evidencia señalan qué hechos debes comparar.",
            "2 / Reconstruye los hechos\nImagina dos luces de prueba, A y B. La pista dice que exactamente una está encendida. Cambia sus estados y contrasta tu ejemplo.",
            "3 / Presenta una teoría\nMarca todos los hechos y presenta tu teoría. Un error consume una oportunidad. En el segundo error, el Oráculo señala una contradicción. Puedes omitir esta guía y volver a abrirla desde el caso."
    };

    private OracleTutorial() {
    }

    static void show(Stage stage, Skin skin, OracleArtwork artwork) {
        var dialog = new Dialog("Manual del investigador", skin);
        dialog.setModal(true);
        dialog.key(com.badlogic.gdx.Input.Keys.ESCAPE, false);
        var content = dialog.getContentTable();
        var explanation = UiText.wrap(UiText.body("", skin));
        content.add(explanation).width(420).pad(12).row();
        var exercise = new com.badlogic.gdx.scenes.scene2d.ui.Table();
        var result = UiText.wrap(UiText.small("", skin));
        var values = new boolean[2];
        var a = new CasinoButton("A: apagada", CasinoButton.Variant.SECONDARY, skin, null);
        var b = new CasinoButton("B: apagada", CasinoButton.Variant.SECONDARY, skin, null);
        Runnable update = () -> {
            a.setText(values[0] ? "A: encendida" : "A: apagada");
            b.setText(values[1] ? "B: encendida" : "B: apagada");
            result.setText(LogicalOperator.XOR.evaluate(values[0], values[1])
                    ? "La pista ⊕ se cumple." : "La pista ⊕ exige una sola luz encendida.");
        };
        toggle(a, values, 0, update);
        toggle(b, values, 1, update);
        exercise.add(a).pad(3);
        exercise.add(b).pad(3).row();
        exercise.add(result).colspan(2).width(375).pad(6).row();
        exercise.add(UiText.wrap(UiText.small("¬ invierte · ∧ exige ambas · ∨ exige al menos una\n"
                + "⊕ exige exactamente una · → exige la segunda si ocurre la primera\n"
                + "↔ exige que ambas coincidan", skin))).colspan(2).width(420).pad(6);
        var illustration = new com.badlogic.gdx.scenes.scene2d.ui.Image(artwork.image("expediente"));
        content.add(illustration).size(60).row();
        content.add(exercise).width(420).row();
        var page = new int[1];
        var next = new CasinoButton("Continuar", CasinoButton.Variant.PRIMARY, skin, null);
        Runnable refresh = () -> {
            explanation.setText(PAGES[page[0]]);
            exercise.setVisible(page[0] == 1);
            illustration.setVisible(page[0] != 1);
            content.getCell(exercise).height(page[0] == 1 ? exercise.getPrefHeight() : 0);
            content.getCell(illustration).height(page[0] == 1 ? 0 : 60);
            next.setText(page[0] == PAGES.length - 1 ? "Abrir el caso" : "Continuar");
            dialog.pack();
            dialog.setPosition((stage.getWidth() - dialog.getWidth()) / 2,
                    (stage.getHeight() - dialog.getHeight()) / 2);
        };
        next.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
            @Override public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                if (++page[0] == PAGES.length) dialog.hide(null);
                else refresh.run();
            }
        });
        dialog.getButtonTable().add(next).pad(5);
        dialog.button(new CasinoButton("Cerrar guía", CasinoButton.Variant.SECONDARY, skin, null), false);
        update.run();
        refresh.run();
        dialog.show(stage, null);
    }

    private static void toggle(CasinoButton button, boolean[] values, int index, Runnable update) {
        button.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
            @Override public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                values[index] = !values[index];
                update.run();
            }
        });
    }
}
