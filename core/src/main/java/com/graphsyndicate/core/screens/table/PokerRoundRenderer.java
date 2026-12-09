package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.core.ui.theme.Styles;
import com.graphsyndicate.domain.games.poker.PokerAction;
import com.graphsyndicate.domain.table.*;

import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import java.util.function.BooleanSupplier;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Draws public slots; an empty felt position is distinct from a dealt, face-down card. */
public final class PokerRoundRenderer implements RoundRenderer {
    private final BooleanSupplier motion;

    public PokerRoundRenderer(BooleanSupplier motion) {
        this.motion = motion;
    }

    @Override
    public Board render(RoundView view, Skin skin, Consumer<ActionOption> onAction) {
        return new Board(view, skin, onAction, motion.getAsBoolean());
    }

    static String card(RoundView view, String zone, int index) {
        String id = zone + ".card." + index;
        for (ViewItem item : view.items()) {
            if (item.kind() == ViewKind.CARD && item.id().equals(id)) return item.value();
        }
        return null;
    }

    static final class Board extends Table {
        private final Skin skin;
        private final List<CasinoButton> buttons = new ArrayList<>();

        private final List<Slot> slots = new ArrayList<>();
        private final Gate gate = new Gate();
        private final boolean motion;
        private record Slot(String zone, int index, Table frame, String value) {}

        Board(RoundView view, Skin skin, Consumer<ActionOption> onAction, boolean motion) {
            this.motion = motion;
            this.skin = skin;
            Table felt = new Table();
            // The shared skin owns the rail artwork for the lifetime of the game.
            if (!skin.has("poker-table", Texture.class)) {
                skin.add("poker-table", new Texture(Gdx.files.internal("casino/poker/table.png")));
            }
            var rail = new com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable(skin.getRegion("poker-table"));
            rail.setMinWidth(0);
            rail.setMinHeight(0);
            felt.setBackground(rail);
            felt.pad(0);
            add(felt).minWidth(view.finished() ? 310 : 480).growX().row();
            zone(felt, view, "house", "Casa");
            zone(felt, view, "community", "Comunitarias");
            zone(felt, view, "player", "Tu mano");
            for (ViewItem item : view.items()) {
                if (item.kind() != ViewKind.CARD) {
                    add(UiText.wrap(UiText.body(item.label() + ": " + item.value(), skin))).growX().row();
                }
            }
            Table controls = new Table();
            for (ActionOption option : view.actions()) {
                CasinoButton.Variant style = option.action() == PokerAction.FOLD
                        ? CasinoButton.Variant.SECONDARY : CasinoButton.Variant.PRIMARY;
                CasinoButton button = new CasinoButton(option.label(), style, skin, () -> {
                    if (gate.claim()) {
                        enable(false);
                        onAction.accept(option);
                    }
                });
                buttons.add(button);
                controls.add(button).minWidth(160).height(54).pad(5);
            }
            add(controls).padTop(4);
            if (!view.finished()) {
                if (motion) {
                    enable(false);
                    int dealt = 0;
                    for (Slot slot : slots) {
                        if (slot.value() != null) deal(slot.frame(), dealt++ * .065f);
                    }
                    addAction(Actions.sequence(Actions.delay(dealt * .065f + .26f), Actions.run(this::ready)));
                } else ready();
            }
        }

        private void enable(boolean enabled) {
            for (CasinoButton button : buttons) button.enabled(enabled);
        }

        void ready() {
            gate.open();
            enable(true);
        }

        // Animate the content inside a fixed slot so layout and resizing still own the frame.
        private static void deal(Table frame, float delay) {
            var actor = frame.getChildren().first();
            actor.getColor().a = 0;
            actor.addAction(Actions.sequence(Actions.delay(delay), Actions.moveBy(-24, 35),
                    Actions.parallel(Actions.fadeIn(.22f), Actions.moveBy(24, -35, .24f, Interpolation.fade))));
        }

        void finish(RoundView result, boolean fold, Runnable completed) {
            // Replace only changed faces. Even a finished round may still publish HIDDEN.
            int changed = 0;
            for (Slot slot : slots) {
                String next = card(result, slot.zone(), slot.index());
                if (!java.util.Objects.equals(slot.value(), next)) {
                    slot.frame().clearChildren();
                    if (next != null) {
                        boolean reveal = motion && slot.zone().equals("house") && PokerCardActor.hasFace(next);
                        slot.frame().add(new PokerCardActor(reveal ? "HIDDEN" : next, skin)).grow();
                        if (motion) {
                            float delay = .12f * changed++;
                            deal(slot.frame(), delay);
                            if (reveal) {
                                slot.frame().addAction(Actions.sequence(Actions.delay(delay + .27f), Actions.run(() -> {
                                    slot.frame().clearChildren();
                                    slot.frame().add(new PokerCardActor(next, skin)).grow();
                                })));
                            }
                        }
                    }
                }
                if (motion && result.outcome() == com.graphsyndicate.domain.table.RoundOutcome.DRAW
                        && slot.zone().equals("community") && next != null) {
                    slot.frame().addAction(Actions.sequence(Actions.alpha(.6f), Actions.fadeIn(.3f)));
                }
                if (motion && fold && slot.zone().equals("player")) {
                    slot.frame().addAction(Actions.parallel(Actions.fadeOut(.24f), Actions.moveBy(0, -12, .24f)));
                }
            }
            if (motion) {
                addAction(Actions.sequence(Actions.delay(.35f + .12f * changed), Actions.run(completed)));
            } else completed.run();
        }

        private void zone(Table felt, RoundView view, String zone, String title) {
            Table strip = new Table();
            Table seat = new Table();
            boolean community = zone.equals("community");
            boolean house = zone.equals("house");
            if (house) {
                Image portrait = new Image(skin.getRegion("dealer-poker"));
                portrait.setScaling(com.badlogic.gdx.utils.Scaling.fit);
                seat.add(portrait).size(52, 38).padRight(4);
            }
            seat.add(UiText.accent(title, skin));
            if (community) felt.add(seat).padTop(4).row();
            else strip.add(seat).padRight(10);
            for (int i = 0; i < 3; i++) {
                Table slot = new Table();
                if (community) slot.setBackground(skin.getDrawable(Styles.BADGE));
                slot.pad(3);
                String value = card(view, zone, i);
                if (value != null) slot.add(new PokerCardActor(value, skin)).grow();
                slots.add(new Slot(zone, i, slot, value));
                float width = view.finished() ? 54 : 64;
                var cell = strip.add(slot).size(width, view.finished() ? 70 : 83);
                if (community) cell.pad(2);
                else {
                    // Fan the private cards at each seat while keeping their corner ranks visible.
                    if (i > 0) cell.padLeft(-width * .27f);
                    slot.setTransform(true);
                    slot.setOrigin(width / 2, 5);
                    slot.setRotation(7 - i * 7);
                }
            }
            felt.add(strip).padTop(house ? 4 : 0).padBottom(community ? 5 : 2).row();
        }
    }

    // A button press consumes the decision until the session explicitly rejects it.
    static final class Gate {
        private boolean ready;
        void open() { ready = true; }
        boolean claim() {
            if (!ready) return false;
            ready = false;
            return true;
        }
    }
}
