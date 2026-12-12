package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.graphsyndicate.core.audio.AudioManager.Cue;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.domain.table.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public final class BlackjackRenderer implements RoundRenderer {
    private final BooleanSupplier motion;
    private final Consumer<Cue> sound;

    public BlackjackRenderer(BooleanSupplier motion, Consumer<Cue> sound) {
        this.motion = motion;
        this.sound = sound;
    }

    @Override public Board render(RoundView view, Skin skin, Consumer<ActionOption> send) {
        return new Board(view, null, skin, send, motion.getAsBoolean(), sound);
    }

    static final class Board extends Table {
        final RoundView view;
        private final List<CasinoButton> buttons = new ArrayList<>();
        private boolean ready;
        final float revealTime;

        Board(RoundView view, RoundView previous, Skin skin, Consumer<ActionOption> send,
              boolean motion, Consumer<Cue> sound) {
            this.view = view;
            float last = 0;
            for (String owner : List.of("dealer", "player")) {
                var cards = view.items().stream().filter(i -> i.id().startsWith(owner + ".card.")).toList();
                var score = view.items().stream().filter(i -> i.id().equals(owner + ".score")).findFirst().orElseThrow();
                var label = UiText.accent((owner.equals("dealer") ? "CASA" : "TU MANO") + "  ·  " + score.value(), skin);
                add(label).pad(3).row();
                Table row = new Table();
                add(row).row();
                for (int i = 0; i < cards.size(); i++) {
                    ViewItem item = cards.get(i);
                    var face = new PokerCardActor(item.value(), skin, true);
                    if (i > 0 && i % 7 == 0) row.row();
                    row.add(face).size(48, 56).pad(2);
                    // Keep previously visible cards still. Reveal only new or changed positions.
                    boolean changed = previous == null || !previous.items().contains(item);
                    if (motion && changed) {
                        float delay = previous == null ? (.12f * (2*i + (owner.equals("player") ? 1 : 0)))
                                : view.finished() ? .16f * i : 0f;
                        face.setTransform(true);
                        face.setOrigin(24, 28);
                        face.setScale(.05f, .86f);
                        face.getColor().a = 0;
                        face.addAction(Actions.sequence(Actions.delay(delay),
                                Actions.run(() -> sound.accept(view.finished() ? Cue.CARD_FLIP : Cue.CARD_SLIDE)),
                                Actions.parallel(Actions.fadeIn(.12f), Actions.scaleTo(1, 1, .22f, Interpolation.sineOut))));
                        last = Math.max(last, delay + .24f);
                    }
                }
                if (motion && last > 0) {
                    label.getColor().a = 0;
                    label.addAction(Actions.sequence(Actions.delay(last), Actions.fadeIn(.1f)));
                }
            }
            revealTime = last;
            Table controls = new Table();
            add(controls).padTop(5);
            for (ActionOption option : view.actions()) {
                var button = new CasinoButton(option.label(), CasinoButton.Variant.PRIMARY, skin, () -> {
                    if (!ready) return;
                    enable(false);
                    send.accept(option);
                });
                buttons.add(button);
                controls.add(button).minWidth(135).height(46).pad(4);
            }
            enable(false);
            // A second click on HIT must not carry over into the newly rendered hand.
            addAction(Actions.sequence(Actions.delay(Math.max(last, .28f)), Actions.run(() -> enable(true))));
        }

        void enable(boolean enabled) {
            ready = enabled;
            for (var button : buttons) button.enabled(enabled);
        }
    }
}
