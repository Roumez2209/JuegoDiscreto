package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.DealerPortrait;
import com.graphsyndicate.core.ui.Panel;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.domain.games.oracle.OracleAction;
import com.graphsyndicate.domain.table.ActionOption;
import com.graphsyndicate.domain.table.RoundView;

import java.util.LinkedHashMap;
import java.util.function.Consumer;

public final class OracleRenderer implements RoundRenderer {
    private final GraphSyndicateGame game;

    public OracleRenderer(GraphSyndicateGame game) { this.game = game; }

    @Override public Actor render(RoundView view, Skin skin, Consumer<ActionOption> onAction) {
        var formula = view.items().stream().filter(item -> item.id().equals("formula")).findFirst();
        if (formula.isEmpty()) return new GenericRoundRenderer().render(view, skin, onAction);

        var panel = new Panel(skin, Panel.Look.DARK);
        panel.pad(13);
        var portrait = new DealerPortrait(game, view.table());
        panel.add(portrait).size(220, 101).row();
        var line = UiText.body(view.finished() ? view.message()
                : "Oráculo · Las probabilidades te trajeron hasta aquí. Ahora demuestra tu lógica.", skin);
        line.setWrap(true);
        line.setAlignment(Align.center);
        panel.add(line).width(600).padBottom(12).row();

        String narrative = item(view, "narrative", formula.orElseThrow().value());
        var expression = UiText.wrap(UiText.body(narrative, skin));
        expression.setAlignment(Align.center);
        String difficulty = item(view, "difficulty", "");
        panel.add(UiText.accent(item(view, "story", "El desafío")
                + (difficulty.isEmpty() ? "" : " · " + difficulty), skin)).padBottom(5).row();
        panel.add(expression).width(610).padBottom(10).row();
        if (view.finished()) return panel;

        var assignment = new LinkedHashMap<String, Boolean>();
        var choices = new Table();
        var confirm = new CasinoButton("Presentar asignación", CasinoButton.Variant.PRIMARY, skin, () -> {
            onAction.accept(new ActionOption(new OracleAction(assignment), "Presentar asignación"));
        });
        confirm.accent(skin, game.characterTheme().button()).enabled(false);
        var variables = view.items().stream().filter(item -> item.id().startsWith("variable-")).toList();
        for (var variable : variables) {
            String name = variable.value();
            var statement = UiText.wrap(UiText.body(name + " · " + item(view, "proposition-" + name, name), skin));
            var state = UiText.accent("—", skin);
            choices.add(statement).width(365).left().padRight(8);
            choices.add(state).width(28);
            for (boolean value : new boolean[]{ true, false }) {
                choices.add(new CasinoButton(value ? "Sí" : "No", CasinoButton.Variant.SECONDARY, skin, () -> {
                    assignment.put(name, value);
                    state.setText(value ? "V" : "F");
                    confirm.enabled(assignment.size() == variables.size());
                })).width(63).height(32).pad(2);
            }
            choices.row();
        }
        panel.add(choices).padBottom(6).row();
        Table tools = new Table();
        tools.add(new CasinoButton("Acertijo", CasinoButton.Variant.SECONDARY, skin,
                () -> expression.setText(narrative))).pad(3);
        tools.add(new CasinoButton("Fórmula", CasinoButton.Variant.SECONDARY, skin,
                () -> expression.setText(formula.orElseThrow().value()))).pad(3);
        tools.add(new CasinoButton("Operadores", CasinoButton.Variant.SECONDARY, skin, () ->
                expression.setText("¬ invierte · ∧ ambas · ∨ al menos una · ⊕ exactamente una · → si… entonces · ↔ mismos valores")))
                .pad(3);
        panel.add(tools).row();
        panel.add(confirm).height(40).row();
        if (game.ambientMotion()) {
            portrait.getColor().a = 0;
            portrait.addAction(Actions.fadeIn(.9f));
        }
        return panel;
    }

    private static String item(RoundView view, String id, String fallback) {
        return view.items().stream().filter(item -> item.id().equals(id))
                .map(item -> item.value()).findFirst().orElse(fallback);
    }

}
