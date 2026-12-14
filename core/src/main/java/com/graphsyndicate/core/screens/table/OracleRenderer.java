package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.DealerPortrait;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.core.ui.theme.Theme;
import com.graphsyndicate.domain.games.oracle.OracleAction;
import com.graphsyndicate.domain.table.ActionOption;
import com.graphsyndicate.domain.table.RoundView;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.function.Consumer;

public final class OracleRenderer implements RoundRenderer {
    private final GraphSyndicateGame game;

    public OracleRenderer(GraphSyndicateGame game) { this.game = game; }

    @Override public Actor render(RoundView view, Skin skin, Consumer<ActionOption> onAction) {
        var clues = view.items().stream().filter(item -> item.id().startsWith("clue-")).toList();
        if (clues.isEmpty()) return new GenericRoundRenderer().render(view, skin, onAction);

        var board = new Table();
        board.defaults().pad(4);
        var header = new Table();
        header.add(new DealerPortrait(game, view.table())).size(160, 74).padRight(12);
        var story = new Table();
        story.add(UiText.accent(item(view, "story") + " · " + item(view, "difficulty"), skin)).left().row();
        story.add(UiText.wrap(UiText.body(item(view, "narrative"), skin))).growX().left();
        header.add(story).growX();
        board.add(header).growX().row();

        var assignment = new LinkedHashMap<String, Boolean>();
        var markers = new ArrayList<Label>();
        var variables = view.items().stream().filter(item -> item.id().startsWith("variable-")).toList();
        var progress = UiText.accent("0 / " + variables.size() + " respuestas", skin);
        var confirm = new CasinoButton("Confirmar decisión", CasinoButton.Variant.PRIMARY, skin, () ->
                onAction.accept(new ActionOption(new OracleAction(assignment), "Confirmar decisión"))).enabled(false);
        confirm.accent(skin, game.characterTheme().button());

        var columns = new Table();
        var clueRows = new Table().top();
        List<Label> texts = new ArrayList<>();
        for (int i = 0; i < clues.size(); i++) {
            var clue = clues.get(i);
            var label = UiText.wrap(UiText.body((i + 1) + ". " + clue.label(), skin));
            if (view.finished()) {
                String verdict = item(view, "verdict-" + i);
                label.setText((i + 1) + ". " + verdict + " · " + clue.label());
                label.setColor(verdict.equals("Cumplida") ? Theme.SUCCESS : Theme.RED_HOVER);
            }
            texts.add(label);
            clueRows.add(label).minWidth(0).growX().left().pad(5, 8, 5, 8).row();
        }
        columns.add(clueRows).minWidth(330).growX().top();
        if (!view.finished()) {
            var questions = new Table().top();
            questions.add(progress).colspan(4).left().padBottom(4).row();
            for (var variable : variables) {
                String name = variable.value();
                var question = UiText.wrap(UiText.body(name + " · " + item(view, "proposition-" + name), skin));
                var marker = UiText.accent("—", skin);
                markers.add(marker);
                questions.add(question).minWidth(0).growX().left();
                questions.add(marker).width(29).padLeft(3);
                for (boolean value : new boolean[]{ true, false }) {
                    questions.add(new CasinoButton(value ? "Sí" : "No", CasinoButton.Variant.SECONDARY, skin, () -> {
                        assignment.put(name, value);
                        marker.setText(value ? "Sí" : "No");
                        progress.setText(assignment.size() + " / " + variables.size() + " respuestas");
                        confirm.enabled(assignment.size() == variables.size());
                    })).size(55, 35).pad(2);
                }
                questions.row();
            }
            columns.add(questions).minWidth(265).growX().top().padLeft(8);
        }
        board.add(columns).grow().row();
        if (view.finished()) {
            board.add(UiText.wrap(UiText.body(item(view, "reasoning"), skin))).growX().row();
        }
        var tools = new Table();
        boolean[] logic = {false};
        var toggle = new CasinoButton("Ver lógica", CasinoButton.Variant.SECONDARY, skin, () -> {
            logic[0] = !logic[0];
            for (int i = 0; i < clues.size(); i++) {
                String verdict = view.finished() ? item(view, "verdict-" + i) + " · " : "";
                texts.get(i).setText((i + 1) + ". " + verdict + (logic[0] ? clues.get(i).value() : clues.get(i).label()));
            }
        });
        tools.add(toggle).height(38).padRight(4);
        if (!view.finished()) {
            tools.add(new CasinoButton("Limpiar respuestas", CasinoButton.Variant.SECONDARY, skin, () -> {
                assignment.clear();
                markers.forEach(marker -> marker.setText("—"));
                progress.setText("0 / " + variables.size() + " respuestas");
                confirm.enabled(false);
            })).height(38).padRight(4);
            tools.add(confirm).height(38);
        }
        board.add(tools).growX();
        return board;
    }

    private static String item(RoundView view, String id) {
        return view.items().stream().filter(item -> item.id().equals(id))
                .map(item -> item.value()).findFirst().orElse("");
    }
}
