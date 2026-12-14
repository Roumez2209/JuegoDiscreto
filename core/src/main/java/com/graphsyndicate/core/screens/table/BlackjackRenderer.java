package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;

import com.graphsyndicate.core.ui.theme.Styles;
import com.graphsyndicate.core.ui.theme.Theme;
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
            Table felt = new Table();
            if (!skin.has("blackjack-felt", Texture.class)) {
                skin.add("blackjack-felt", new Texture(Gdx.files.internal("casino/blackjack/table.png")));
            }
            var surface = new TextureRegionDrawable(skin.getRegion("blackjack-felt"));
            surface.setMinWidth(0);
            surface.setMinHeight(0);
            felt.setBackground(surface);
            felt.pad(17, 36, 25, 36);
            Stack stage = new Stack();
            stage.add(felt);
            Table shoe = new Table();
            shoe.top().left().pad(32, 48, 0, 0);
            boolean shuffle = motion && previous == null && !view.finished();
            boolean stood = previous != null && view.finished()
                    && previous.items().stream().filter(i -> i.id().startsWith("player.card.")).count()
                    == view.items().stream().filter(i -> i.id().startsWith("player.card.")).count();
            var pile = new Stack();
            Image top = null;
            for (int i = 0; i < 4; i++) {
                top = new Image(skin.getRegion(Styles.CARD_BACK));
                Table layer = new Table();
                layer.padBottom(i * 2).padLeft(i * 2);
                layer.add(top).size(36, 48);
                pile.add(layer);
                if (shuffle) {
                    // Separate two packets, interleave them, then square the shoe before dealing.
                    float side = i % 2 == 0 ? -1f : 1f;
                    layer.setTransform(true);
                    layer.addAction(Actions.sequence(Actions.delay(i * .035f),
                            Actions.parallel(Actions.moveBy(side * 18, 7, .17f, Interpolation.sineOut),
                                    Actions.rotateBy(side * 11, .17f)),
                            Actions.parallel(Actions.moveBy(-side * 18, -7, .23f, Interpolation.pow2Out),
                                    Actions.rotateBy(-side * 11, .23f))));
                }
            }
            if (shuffle) pile.addAction(Actions.sequence(Actions.run(() -> sound.accept(Cue.CARD_SLIDE)),
                    Actions.delay(.26f), Actions.run(() -> sound.accept(Cue.CARD_FLIP))));
            shoe.add(pile);
            stage.add(shoe);
            add(stage).growX().minWidth(320).minHeight(325).row();
            float last = 0;
            List<Label> scores = new ArrayList<>(2);
            List<Color> scoreColors = new ArrayList<>(2);
            for (String owner : List.of("dealer", "player")) {
                var cards = view.items().stream().filter(i -> i.id().startsWith(owner + ".card.")).toList();
                var score = view.items().stream().filter(i -> i.id().equals(owner + ".score")).findFirst().orElseThrow();
                var label = UiText.accent((owner.equals("dealer") ? "CASA" : "TU MANO") + "  ·  " + score.value(), skin);
                scores.add(label);
                int total = Integer.parseInt(score.value());
                scoreColors.add(total > 21 ? Theme.WARNING : total == 21 ? Theme.SUCCESS
                        : total >= 17 ? Theme.GOLD : Color.WHITE);
                felt.add(label).pad(3).row();
                Table row = new Table();
                felt.add(row).row();
                for (int i = 0; i < cards.size(); i++) {
                    ViewItem item = cards.get(i);
                    boolean flip = owner.equals("dealer") && previous != null && previous.items().stream()
                            .anyMatch(old -> old.id().equals(item.id()) && old.value().equals("HIDDEN") && !old.equals(item));
                    var slot = new Table();
                    slot.setTransform(true);
                    slot.setOrigin(32, 40);
                    slot.add(new PokerCardActor(motion && flip ? "HIDDEN" : item.value(), skin, true)).grow();
                    if (i > 0 && i % 5 == 0) row.row();
                    row.add(slot).size(64, 80).padLeft(i % 5 == 0 ? 0 : -10);
                    if (motion && stood && owner.equals("player")) {
                        // Set the hand down as a group before the dealer turns the hole card.
                        slot.addAction(Actions.sequence(Actions.delay(i * .035f),
                                Actions.parallel(Actions.moveBy(0, 6, .12f), Actions.rotateBy(-3, .12f)),
                                Actions.parallel(Actions.moveBy(0, -6, .18f), Actions.rotateBy(3, .18f))));
                    }
                    boolean changed = previous == null || !previous.items().contains(item);
                    if (motion && changed) {
                        if (flip) {
                            PokerDealAnimation.flipHouseCard(slot, i, item.value(), skin, sound);
                            last = Math.max(last, 1.3f);
                        } else {
                            float delay = previous == null ? (shuffle ? .56f : 0f) + .14f * (2*i + (owner.equals("player") ? 0 : 1))
                                    : view.finished() && owner.equals("dealer") ? 1.3f + .24f * Math.max(0, i-2) : 0f;
                            PokerDealAnimation.deal(slot, delay, top, skin, sound);
                            if (previous != null && owner.equals("player")) {
                                slot.addAction(Actions.sequence(Actions.delay(delay + .35f),
                                        Actions.scaleTo(1.12f, 1.12f, .12f, Interpolation.sineOut),
                                        Actions.scaleTo(1, 1, .18f, Interpolation.sineIn)));
                            }
                            last = Math.max(last, delay + .42f);
                        }
                    }
                }
                if (owner.equals("dealer")) {
                    var mark = UiText.heading("B L A C K J A C K", skin);
                    mark.setFontScale(.85f);
                    if (motion && stood) {
                        mark.setText("TE PLANTAS");
                        mark.addAction(Actions.sequence(Actions.run(() -> sound.accept(Cue.STACK)),
                                Actions.delay(.58f), Actions.fadeOut(.12f),
                                Actions.run(() -> mark.setText("TURNO DE LA CASA")), Actions.fadeIn(.16f),
                                Actions.delay(.5f), Actions.run(() -> mark.setText("B L A C K J A C K"))));
                    }
                    felt.add(mark).pad(10, 0, 10, 0).row();
                }
                if (motion && last > 0) {
                    label.getColor().a = 0;
                    label.addAction(Actions.sequence(Actions.delay(last), Actions.fadeIn(.1f)));
                }
            }
            for (int i = 0; i < scores.size(); i++) {
                Label score = scores.get(i);
                Color accent = scoreColors.get(i);
                if (motion) {
                    // Start the accent after both the official card and score have been revealed.
                    score.addAction(Actions.sequence(Actions.delay(last + .12f), Actions.color(accent, .2f)));
                } else {
                    score.setColor(accent);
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

        Table scoreline(Skin skin) {
            Table totals = new Table();
            for (ViewItem item : view.items()) {
                if (item.id().equals("dealer.score") || item.id().equals("player.score")) {
                    String seat = item.id().equals("dealer.score") ? "Casa" : "Tu mano";
                    totals.add(UiText.accent(seat + " · " + item.value(), skin)).padRight(18);
                }
            }
            return totals;
        }

        void enable(boolean enabled) {
            ready = enabled;
            for (var button : buttons) button.enabled(enabled);
        }
    }
}
