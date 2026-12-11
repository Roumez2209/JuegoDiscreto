
package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;

import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.core.ui.theme.Styles;
import com.graphsyndicate.domain.games.poker.PokerAction;
import com.graphsyndicate.domain.table.*;

import java.util.ArrayList;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable;
import java.util.List;
import java.util.Objects;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Draws public slots; an empty felt position is distinct from a dealt, face-down card. */
public final class PokerRoundRenderer implements RoundRenderer {

    private final BooleanSupplier motion;

    public PokerRoundRenderer(BooleanSupplier motion) {
        this.motion = motion;
    }

    @Override
    public Board render(
            RoundView view,
            Skin skin,
            Consumer<ActionOption> onAction
    ) {
        return new Board(
                view,
                skin,
                onAction,
                motion.getAsBoolean()
        );
    }

    //Find a specific card published by the backend
    static String card(RoundView view, String zone, int index) {
        String id = zone + ".card." + index;

        for (ViewItem item : view.items()) {
            if (item.kind() == ViewKind.CARD
                    && item.id().equals(id)) {
                return item.value();
            }
        }

        return null;
    }

    static final class Board extends Table {

        private static final Color PLAYER_MARK = Color.valueOf("F4C653");
        private static final Color HOUSE_MARK = Color.valueOf("61CDE1");

        private final Skin skin;
        private final List<CasinoButton> buttons = new ArrayList<>();
        private final List<Slot> slots = new ArrayList<>();
        private final Table controls = new Table();
        private final Gate gate = new Gate();
        private final boolean motion;

        private record Slot(
                String zone,
                int index,
                Table frame,
                String value
        ) {
        }

        Board(
                RoundView view,
                Skin skin,
                Consumer<ActionOption> onAction,
                boolean motion
        ) {
            this.motion = motion;
            this.skin = skin;

            Table felt = new Table();

            //The shared skin owns the rail artwork
            if (!skin.has("poker-table", Texture.class)) {
                skin.add(
                        "poker-table",
                        new Texture(
                                Gdx.files.internal("casino/poker/table.png")
                        )
                );
            }

            var rail =
                    new com.badlogic.gdx.scenes.scene2d.utils
                            .TextureRegionDrawable(
                            skin.getRegion("poker-table")
                    );

            rail.setMinWidth(0);
            rail.setMinHeight(0);

            felt.setBackground(rail);
            felt.pad(0);

            add(felt)
                    .minWidth(view.finished() ? 310 : 480)
                    .growX()
                    .row();

            //Create the three card groups
            zone(felt, view, "house", "Casa");
            zone(felt, view, "community", "Comunitarias");
            zone(felt, view, "player", "Tu mano");

            //Highlight the best hands if the board starts finished
            if (view.finished()) {
                highlightBestCards(view);
            }

            //Display additional information from the backend
            for (ViewItem item : view.items()) {

                if (item.kind() != ViewKind.CARD
                        && !item.id().equals("payout")
                        && !isBestCardMarker(item.id())) {

                    add(
                            UiText.wrap(
                                    detailLabel(view, item)
                            )
                    ).growX().row();
                }
            }



            //Create the available action buttons
            for (ActionOption option : view.actions()) {

                CasinoButton.Variant style =
                        option.action() == PokerAction.FOLD
                                ? CasinoButton.Variant.SECONDARY
                                : CasinoButton.Variant.PRIMARY;

                CasinoButton button = new PokerControl(
                        option.action() == PokerAction.FOLD ? "Retirarse" : option.action() == PokerAction.CONTINUE ? "Continuar" : option.label(),
                        style,
                        skin,
                        () -> {
                            if (gate.claim()) {
                                enable(false);
                                onAction.accept(option);
                            }
                        }
                );

                buttons.add(button);

                controls.add(button)
                        .minWidth(160)
                        .height(54)
                        .pad(5);
            }

            add(controls).padTop(4);

            //Animate the initial card dealing
            if (!view.finished()) {

                if (motion) {
                    enable(false);

                    int dealt = 0;

                    for (Slot slot : slots) {
                        if (slot.value() != null) {
                            deal(
                                    slot.frame(),
                                    dealt++ * .065f
                            );
                        }
                    }

                    addAction(
                            Actions.sequence(
                                    Actions.delay(
                                            dealt * .065f + .26f
                                    ),
                                    Actions.run(this::ready)
                            )
                    );

                } else {
                    ready();
                }
            }
        }

        //Enable or disable the round action buttons
        private void enable(boolean enabled) {
            for (CasinoButton button : buttons) {
                button.enabled(enabled);
            }
        }

        //Allow a new action after the board is ready
        void ready() {
            gate.open();
            enable(true);
        }

        //Animate the cards without changing their slots
        private static void deal(Table frame, float delay) {

            var actor = frame.getChildren().first();

            actor.getColor().a = 0;

            actor.addAction(
                    Actions.sequence(
                            Actions.delay(delay),
                            Actions.moveBy(-24, 35),
                            Actions.parallel(
                                    Actions.fadeIn(.22f),
                                    Actions.moveBy(
                                            24,
                                            -35,
                                            .24f,
                                            Interpolation.fade
                                    )
                            )
                    )
            );
        }

        //Update the cards after CONTINUE or FOLD
        void finish(
                RoundView result,
                boolean fold,
                Runnable completed
        ) {
            // Completing the animation only publishes the existing receipt to the screen.
            // The gate also covers a skip on the same frame as natural completion.
            Gate completion = new Gate();
            completion.open();
            Runnable done = () -> {
                if (completion.claim()) completed.run();
            };
            controls.clearChildren();
            if (motion && !fold) {
                controls.add(new PokerControl("Saltar reparto", CasinoButton.Variant.SECONDARY, skin, done))
                        .height(48).pad(5);
            }

            for (Slot slot : slots) {
                String next = card(result, slot.zone(), slot.index());
                boolean house = slot.zone().equals("house");
                if (!Objects.equals(slot.value(), next)) {
                    boolean flip = motion && house && PokerCardActor.hasFace(next);
                    slot.frame().clearChildren();
                    if (next != null) {
                        var card = new PokerCardActor(flip ? "HIDDEN" : next, skin);
                        slot.frame().add(card).grow();
                        if (motion && slot.value() == null) {
                            float delay = house ? .28f : slot.zone().equals("player") ? 0f : .14f;
                            deal(slot.frame(), delay);
                        }
                        if (flip) flipHouseCard(slot, next);
                    }
                }
                if (motion && fold && slot.zone().equals("player")) {
                    slot.frame().addAction(Actions.parallel(Actions.fadeOut(.24f), Actions.moveBy(0, -12, .24f)));
                }
            }
            if (!motion) {
                highlightBestCards(result);
                done.run();
            } else if (fold) {
                addAction(Actions.sequence(Actions.delay(.28f), Actions.run(done)));
            } else {
                addAction(Actions.sequence(Actions.delay(1.42f), Actions.run(() -> {
                    highlightBestCards(result);
                    if (result.outcome() != RoundOutcome.DEMO) {
                        controls.add(UiText.accent("Comparando las manos", skin)).padLeft(12);
                    }
                }),
                        Actions.delay(.5f), Actions.run(done)));
            }
        }

        private void flipHouseCard(Slot slot, String face) {
            Table frame = slot.frame();
            frame.addAction(Actions.sequence(Actions.delay(.58f + .18f * slot.index()),
                    Actions.scaleTo(.04f, 1.05f, .14f, Interpolation.sineIn),
                    Actions.run(() -> {
                        frame.clearChildren();
                        frame.add(new PokerCardActor(face, skin)).grow();
                    }),
                    Actions.scaleTo(1f, 1f, .18f, Interpolation.sineOut)));
        }

        //Check if an item identifies a card in a best hand
        private static boolean isBestCardMarker(String id) {
            return id.matches(
                    "(player|house)\\.best\\.[0-2]"
            );
        }

        // The same community card may belong to both hands. Each owner gets its own edge.
        private void highlightBestCards(RoundView view) {
            if (!view.finished() || view.outcome() == RoundOutcome.FOLD) return;
            TextureRegion pixel = skin.getRegion(Styles.WHITE);
            for (Slot slot : slots) {
                String id = slot.zone() + ".card." + slot.index();
                if (!PokerCardActor.hasFace(card(view, slot.zone(), slot.index()))) continue;
                boolean player = false;
                boolean house = false;
                for (ViewItem item : view.items()) {
                    if (isBestCardMarker(item.id()) && id.equals(item.value())) {
                        if (item.id().startsWith("player.")) player = true;
                        else house = true;
                    }
                }
                if (!player && !house) continue;
                int bottom = player ? emphasis(view.outcome(), true) : 0;
                int top = house ? emphasis(view.outcome(), false) : 0;
                slot.frame().pad(top, 2, bottom, 2);
                slot.frame().setBackground(new BaseDrawable() {
                    @Override public void draw(Batch batch, float x, float y, float w, float h) {
                        float saved = batch.getPackedColor();
                        float alpha = batch.getColor().a;
                        batch.setColor(PLAYER_MARK.r, PLAYER_MARK.g, PLAYER_MARK.b, alpha);
                        if (bottom > 0) batch.draw(pixel, x, y, w, bottom);
                        batch.setColor(HOUSE_MARK.r, HOUSE_MARK.g, HOUSE_MARK.b, alpha);
                        if (top > 0) batch.draw(pixel, x, y + h - top, w, top);
                        batch.setPackedColor(saved);
                    }
                });
            }
        }

        // Use the official outcome; a draw gives both bands the same weight.
        private static int emphasis(RoundOutcome outcome, boolean player) {
            if (outcome == RoundOutcome.DRAW) return 5;
            return (player ? outcome == RoundOutcome.WON : outcome == RoundOutcome.LOST) ? 7 : 2;
        }

        private com.badlogic.gdx.scenes.scene2d.ui.Label detailLabel(RoundView view, ViewItem item) {
            boolean player = item.id().equals("player.best.category");
            if (!player && !item.id().equals("house.best.category")) {
                return UiText.body(item.label() + ": " + item.value(), skin);
            }
            String owner = player ? "Tu mano (abajo)" : "Casa (arriba)";
            String result = switch (view.outcome()) {
                case DRAW -> " · empate";
                case WON -> player ? " · ganadora" : "";
                case LOST -> player ? "" : " · ganadora";
                default -> "";
            };
            var label = UiText.body(owner + result + " · " + PokerHandCaption.describe(view, player, item.value()), skin);
            label.setColor(player ? PLAYER_MARK : HOUSE_MARK);
            return label;
        }

        //Create a group of three card positions
        private void zone(
                Table felt,
                RoundView view,
                String zone,
                String title
        ) {
            Table strip = new Table();
            Table seat = new Table();

            boolean community = zone.equals("community");
            boolean house = zone.equals("house");

            if (house) {

                Image portrait = new Image(
                        skin.getRegion("dealer-poker")
                );

                portrait.setScaling(
                        com.badlogic.gdx.utils.Scaling.fit
                );

                seat.add(portrait)
                        .size(52, 38)
                        .padRight(4);
            }

            seat.add(UiText.accent(title, skin));

            if (community) {
                felt.add(seat).padTop(4).row();
            } else {
                strip.add(seat).padRight(10);
            }

            //Reserve three positions for every group
            for (int i = 0; i < 3; i++) {

                Table slot = new Table();

                //Unpublished slots remain empty
                slot.pad(3);

                String value = card(view, zone, i);

                if (value != null) {
                    slot.add(
                            new PokerCardActor(value, skin)
                    ).grow();
                }

                slots.add(
                        new Slot(zone, i, slot, value)
                );

                float width = view.finished() ? 54 : 64;

                var cell = strip.add(slot).size(
                        width,
                        view.finished() ? 70 : 83
                );

                if (community) {
                    cell.pad(2);
                } else {

                    //Fan the private cards while keeping ranks visible
                    if (i > 0) {
                        cell.padLeft(-width * .27f);
                    }

                    slot.setTransform(true);
                    slot.setOrigin(width / 2, 5);
                    slot.setRotation(7 - i * 7);
                }
            }

            felt.add(strip)
                    .padTop(house ? 4 : 0)
                    .padBottom(community ? 5 : 2)
                    .row();
        }
    }

    //Prevent multiple actions from being sent at the same time
    static final class Gate {

        private boolean ready;

        void open() {
            ready = true;
        }

        boolean claim() {

            if (!ready) {
                return false;
            }

            ready = false;
            return true;
        }
    }
}
