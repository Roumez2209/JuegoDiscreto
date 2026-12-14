
package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable;
import com.badlogic.gdx.utils.Align;
import com.graphsyndicate.core.audio.AudioManager.Cue;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.theme.Styles;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.domain.games.poker.PokerAction;
import com.graphsyndicate.domain.table.ActionOption;
import com.graphsyndicate.domain.table.RoundOutcome;
import com.graphsyndicate.domain.table.RoundView;
import com.graphsyndicate.domain.table.ViewItem;
import com.graphsyndicate.domain.table.ViewKind;
import java.util.ArrayList;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.List;
import java.util.Objects;


/** Draws public slots; an empty felt position is distinct from a dealt, face-down card. */
public final class PokerRoundRenderer implements RoundRenderer {

    static final int PRIVATE_SLOTS = 4;
    static final int COMMUNITY_SLOTS = 3;

    // Cuánto se queda la mesa antes de ceder a la pantalla de resultado.
    private static final float SHOWDOWN_HOLD = 1f;
    private static final float MOMENT_HOLD = 2.4f;

    // Empieza cuando la última carta de la casa ya se volteó.
    private static final float SURPRISE_DELAY = 1.8f;

    private final BooleanSupplier motion;

    private final Consumer<Cue> sound;

    public PokerRoundRenderer(BooleanSupplier motion) {
        this(motion, ignored -> {});
    }

    public PokerRoundRenderer(BooleanSupplier motion, Consumer<Cue> sound) {
        this.sound = sound;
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
                motion.getAsBoolean(), sound
        );
    }

    static int slotsFor(String zone) {
        return zone.equals("community") ? COMMUNITY_SLOTS : PRIVATE_SLOTS;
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
        private static final Color DANGER = Color.valueOf("FF4D5E");

        private final Skin skin;
        private final Consumer<Cue> sound;
        private Image dealer;
        private final Table felt = new Table();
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
                boolean motion, Consumer<Cue> sound
        ) {
            this.motion = motion;
            this.sound = sound;
            this.skin = skin;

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
                showCues(view);
            }

            //Display additional information from the backend
            for (ViewItem item : view.items()) {

                if (item.kind() != ViewKind.CARD
                        && !item.id().equals("payout")
                        && !item.id().equals("showdown.reason")
                        && !item.id().equals("showdown.close")
                        && !item.id().equals("bonus.trips")
                        && !item.id().endsWith(".best.description")
                        && !item.id().endsWith(".best.category")
                        && !isBestCardMarker(item.id())) {

                    add(
                            UiText.wrap(
                                    UiText.body(item.label() + ": " + item.value(), skin)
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

                    // Deal around the table before starting the next pass.
                    for (int index = 0; index < PRIVATE_SLOTS; index++) {
                        for (Slot slot : slots) {
                            if (slot.index() == index && slot.value() != null) {
                                PokerDealAnimation.deal(slot.frame(), dealt++ * .13f, dealer, skin, sound);
                            }
                        }
                    }

                    addAction(
                            Actions.sequence(
                                    Actions.delay(
                                            dealt * .13f + .45f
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

            // Tras "Saltar reparto" las animaciones pendientes quedan mudas.
            Consumer<Cue> live = cue -> {
                if (completion.isOpen()) sound.accept(cue);
            };
            List<Integer> flipOrder = PokerHandCaption.houseFlipOrder(result);
            for (Slot slot : slots) {
                String next = card(result, slot.zone(), slot.index());
                boolean house = slot.zone().equals("house");
                boolean surprise = slot.zone().equals("player") && slot.index() == PRIVATE_SLOTS - 1;
                if (!Objects.equals(slot.value(), next)) {
                    boolean flip = motion && (house || surprise) && PokerCardActor.hasFace(next);
                    slot.frame().clearChildren();
                    if (next != null) {
                        var card = new PokerCardActor(flip ? "HIDDEN" : next, skin);
                        slot.frame().add(card).grow();
                        if (motion && slot.value() == null) {
                            float delay = house ? .28f : surprise ? .42f : slot.zone().equals("player") ? 0f : .14f;
                            PokerDealAnimation.deal(slot.frame(), delay, dealer, skin, live);
                        }
                        if (flip && house) {
                            PokerDealAnimation.flipCard(slot.frame(), .72f + .22f * flipOrder.indexOf(slot.index()),
                                    next, skin, live);
                        } else if (flip) {
                            PokerDealAnimation.flipSurpriseCard(slot.frame(), SURPRISE_DELAY, next, skin, live);
                        }
                    }
                }
                if (motion && fold && slot.zone().equals("player")) {
                    slot.frame().addAction(Actions.parallel(Actions.fadeOut(.24f), Actions.moveBy(0, -12, .24f)));
                }
            }
            if (!motion) {
                highlightBestCards(result);
                showCues(result);
                done.run();
            } else if (fold) {
                addAction(Actions.sequence(Actions.delay(.28f), Actions.run(done)));
            } else {
                float reveal = SURPRISE_DELAY + PokerDealAnimation.SURPRISE_SECONDS;
                addAction(Actions.sequence(Actions.delay(reveal), Actions.run(() -> {
                    highlightBestCards(result);
                    if (result.outcome() != RoundOutcome.DEMO) {
                        controls.add(UiText.accent("Comparando las manos", skin)).padLeft(12);
                    }
                    Table badge = showCues(result);
                    if (completion.isOpen()) celebrate(result, badge, live);
                }),
                        Actions.delay(PokerHandCaption.closeCall(result) != null
                                || PokerHandCaption.tripsBonus(result) > 0 ? MOMENT_HOLD : SHOWDOWN_HOLD),
                        Actions.run(done)));
            }
        }

        // Repite lo que publicó la mesa; devuelve la insignia del bono para animarla.
        private Table showCues(RoundView view) {
            String call = PokerHandCaption.closeCall(view);
            if (call != null) controls.add(UiText.accent(call, skin)).padLeft(12);
            int bonus = PokerHandCaption.tripsBonus(view);
            if (bonus == 0) return null;
            Table badge = new Table();
            badge.setTransform(true);
            badge.add(UiText.accent("¡TRÍO! +" + bonus, skin));
            controls.add(badge).padLeft(12);
            return badge;
        }

        private void celebrate(RoundView view, Table badge, Consumer<Cue> live) {
            validate();
            liftMarkedCards();
            float x = felt.getX() + felt.getWidth() / 2;
            float y = felt.getY() + felt.getHeight() / 2;
            if (badge != null) {
                badge.setOrigin(Align.center);
                badge.addAction(Actions.sequence(Actions.scaleTo(1.3f, 1.3f, .12f), Actions.scaleTo(1, 1, .18f)));
                burst(x, y);
                stamp("¡TRÍO! +" + PokerHandCaption.tripsBonus(view), PLAYER_MARK, x, y);
                live.accept(Cue.STACK);
                later(.25f, Cue.CHIP, live);
                later(.5f, Cue.STACK, live);
            }
            if (PokerHandCaption.closeCall(view) != null) {
                flash();
                shake();
                stamp(PokerHandCaption.closeCall(view).toUpperCase(java.util.Locale.ROOT), DANGER, x, y);
                live.accept(Cue.COLLISION);
                later(.45f, Cue.COLLISION, live);
            }
        }

        private void later(float delay, Cue cue, Consumer<Cue> live) {
            addAction(Actions.sequence(Actions.delay(delay), Actions.run(() -> live.accept(cue))));
        }

        // Las cartas que la mesa marcó saltan una tras otra.
        private void liftMarkedCards() {
            int order = 0;
            for (Slot slot : slots) {
                Table frame = slot.frame();
                if (frame.getBackground() == null) continue;
                if (!frame.isTransform()) {
                    frame.setTransform(true);
                    frame.setOrigin(Align.center);
                }
                frame.addAction(Actions.sequence(Actions.delay(.08f * order++),
                        Actions.scaleTo(1.22f, 1.22f, .14f), Actions.scaleTo(1, 1, .22f)));
            }
        }

        // Sello grande que cae sobre el tapete y late dos veces.
        private void stamp(String text, Color color, float x, float y) {
            var label = UiText.heading(text, skin);
            label.setColor(color);
            label.setFontScale(3.5f);
            Table stamp = new Table();
            stamp.setName("Momento del enfrentamiento");
            stamp.setTouchable(Touchable.disabled);
            stamp.setBackground(skin.newDrawable(Styles.WHITE, new Color(.03f, .05f, .07f, .9f)));
            stamp.add(label).pad(8, 22, 8, 22);
            stamp.pack();
            stamp.setTransform(true);
            stamp.setOrigin(Align.center);
            stamp.setPosition(x, y, Align.center);
            stamp.setScale(3);
            stamp.setRotation(-16);
            stamp.getColor().a = 0;
            addActor(stamp);
            stamp.addAction(Actions.sequence(
                    Actions.parallel(Actions.fadeIn(.1f), Actions.rotateTo(-6, .3f),
                            Actions.scaleTo(1, 1, .3f, Interpolation.swingOut)),
                    Actions.repeat(2, Actions.sequence(Actions.delay(.25f),
                            Actions.scaleTo(1.14f, 1.14f, .12f), Actions.scaleTo(1, 1, .18f)))));
        }

        private void burst(float x, float y) {
            Color[] colors = {PLAYER_MARK, HOUSE_MARK, Color.WHITE};
            for (int i = 0; i < 48; i++) {
                Image spark = new Image(skin.newDrawable(Styles.WHITE, colors[i % colors.length]));
                spark.setTouchable(Touchable.disabled);
                spark.setSize(9, 9);
                spark.setPosition(x, y, Align.center);
                addActor(spark);
                float angle = i * 137.5f;
                float reach = 90 + (i % 5) * 35;
                float dx = com.badlogic.gdx.math.MathUtils.cosDeg(angle) * reach;
                float dy = com.badlogic.gdx.math.MathUtils.sinDeg(angle) * reach;
                spark.addAction(Actions.sequence(Actions.parallel(
                        Actions.sequence(Actions.moveBy(dx, dy + 40, .45f, Interpolation.pow2Out),
                                Actions.moveBy(dx * .25f, -150, .8f, Interpolation.pow2In)),
                        Actions.rotateBy(540, 1.25f),
                        Actions.sequence(Actions.delay(.8f), Actions.fadeOut(.45f))),
                        Actions.removeActor()));
            }
        }

        private void flash() {
            Image red = new Image(skin.newDrawable(Styles.WHITE, DANGER));
            red.setTouchable(Touchable.disabled);
            red.setBounds(0, 0, getWidth(), getHeight());
            red.getColor().a = 0;
            addActor(red);
            red.addAction(Actions.sequence(Actions.alpha(.45f, .08f), Actions.alpha(0, .22f),
                    Actions.alpha(.3f, .08f), Actions.alpha(0, .35f), Actions.removeActor()));
        }

        // Los giros suman cero para que el tapete termine derecho.
        private void shake() {
            felt.setTransform(true);
            felt.setOrigin(Align.center);
            var swings = Actions.sequence();
            for (float degrees : new float[] {2.5f, -5, 4, -3, 2, -1.5f, 1}) {
                swings.addAction(Actions.rotateBy(degrees, .06f));
            }
            felt.addAction(swings);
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

        //Create a group of card positions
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

                dealer = new Image(
                        skin.getRegion("dealer-poker")
                );

                dealer.setScaling(
                        com.badlogic.gdx.utils.Scaling.fit
                );

                seat.add(dealer)
                        .size(52, 38)
                        .padRight(4);
            }

            seat.add(UiText.accent(title, skin));

            if (community) {
                felt.add(seat).padTop(4).row();
            } else {
                strip.add(seat).padRight(10);
            }

            //Reserve every position of the group
            int count = slotsFor(zone);
            for (int i = 0; i < count; i++) {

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
                    slot.setRotation((count - 1) * 3.5f - i * 7);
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

        boolean isOpen() {
            return ready;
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
