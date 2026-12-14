package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.audio.AudioManager.Cue;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.Panel;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.domain.table.ActionOption;
import com.graphsyndicate.domain.table.RoundView;
import com.graphsyndicate.domain.table.ViewKind;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.IntStream;

public final class SlotRenderer implements RoundRenderer {
    private final GraphSyndicateGame game;

    public SlotRenderer(GraphSyndicateGame game) { this.game = game; }

    @Override public Actor render(RoundView view, Skin skin, Consumer<ActionOption> onAction) {
        return new Reels(game, view, skin, onAction);
    }

    static List<String> symbols(RoundView view) {
        return IntStream.range(0, 3).mapToObj(index -> view.items().stream()
                .filter(item -> item.kind() == ViewKind.SYMBOL && item.id().equals("reel." + index))
                .findFirst().orElseThrow().value()).toList();
    }

    static final class Reels extends Panel {
        private final GraphSyndicateGame game;
        private final Label[] windows = new Label[3];
        private final Table controls = new Table();
        private final Label phase;

        Reels(GraphSyndicateGame game, RoundView view, Skin skin, Consumer<ActionOption> onAction) {
            super(skin, Look.DARK);
            this.game = game;
            pad(18);
            add(UiText.title("SLOT", skin)).padBottom(10).row();
            add(UiText.accent("BONUS GRATIS", skin)).padBottom(14).row();
            var values = symbols(view);
            Table bank = new Table();
            for (int i = 0; i < windows.length; i++) {
                var pocket = new Panel(skin, Look.HIGHLIGHT);
                windows[i] = UiText.heading(values.get(i), skin);
                windows[i].setAlignment(Align.center);
                pocket.add(windows[i]).grow();
                bank.add(pocket).size(112, 98).pad(4);
            }
            add(bank).padBottom(12).row();
            phase = UiText.body(view.finished() ? "Resultado confirmado" : "Acciona la palanca", skin);
            add(phase).height(34).row();
            for (var option : view.actions()) {
                controls.add(new CasinoButton(option.label(), CasinoButton.Variant.PRIMARY, skin,
                        () -> onAction.accept(option))).minWidth(132).height(44).pad(4);
            }
            add(controls).padTop(8);
        }

        void reveal(RoundView result, Runnable complete) {
            controls.setVisible(false);
            var values = symbols(result);
            if (!game.ambientMotion()) {
                complete.run();
                return;
            }
            phase.setText("Rodillos en movimiento");
            game.audio().play(Cue.WHEEL_DRIVE, .78f, 0f);
            for (int i = 0; i < windows.length; i++) {
                Label window = windows[i];
                String official = values.get(i);
                int reel = i;
                boolean last = reel == windows.length - 1;
                window.setText("···");
                window.addAction(Actions.sequence(
                        Actions.repeat(4 + i * 2, Actions.sequence(
                                Actions.moveBy(0, 9, .07f), Actions.moveBy(0, -9, .07f))),
                        Actions.run(() -> {
                            window.setText(official);
                            game.audio().play(Cue.COLLISION, .83f + reel * .13f, (reel - 1) * .28f);
                            if (last) game.audio().play(Cue.WHEEL_RESULT, .85f, 0f);
                            if (last) addAction(Actions.run(complete));
                        })));
            }
        }
    }
}
