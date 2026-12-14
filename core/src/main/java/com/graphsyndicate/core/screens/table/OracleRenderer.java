package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.ui.CasinoButton;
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
        var portrait = new Image(skin.getRegion("dealer-oracle"));
        portrait.setScaling(Scaling.fit);
        panel.add(portrait).size(250, 147).row();
        var line = UiText.body(view.finished() ? view.message()
                : "Oráculo · Las probabilidades te trajeron hasta aquí. Ahora demuestra tu lógica.", skin);
        line.setWrap(true);
        line.setAlignment(Align.center);
        panel.add(line).width(600).padBottom(12).row();

        var expression = UiText.heading(formula.orElseThrow().value(), skin);
        expression.setWrap(true);
        expression.setAlignment(Align.center);
        panel.add(expression).width(620).padBottom(14).row();
        if (view.finished()) return panel;

        var assignment = new LinkedHashMap<String, Boolean>();
        var choices = new Table();
        var confirm = new CasinoButton("Presentar asignación", CasinoButton.Variant.PRIMARY, skin,
                () -> onAction.accept(new ActionOption(new OracleAction(assignment), "Presentar asignación")));
        confirm.enabled(false);
        var variables = view.items().stream().filter(item -> item.id().startsWith("variable-")).toList();
        for (var variable : variables) {
            String name = variable.value();
            var choice = new CasinoButton(name + " · —", CasinoButton.Variant.SECONDARY, skin, null);
            choice.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) {
                    boolean value = !assignment.getOrDefault(name, false);
                    assignment.put(name, value);
                    choice.setText(name + " · " + (value ? "V" : "F"));
                    confirm.enabled(assignment.size() == variables.size());
                }
            });
            choices.add(choice).width(94).height(44).pad(3);
        }
        panel.add(choices).padBottom(8).row();
        panel.add(confirm).height(44).row();
        if (game.ambientMotion()) {
            portrait.getColor().a = 0;
            portrait.addAction(Actions.fadeIn(.9f));
        }
        return panel;
    }
}
