package com.graphsyndicate.core.screens;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.utils.Align;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.audio.AudioManager.Cue;
import com.graphsyndicate.core.audio.AudioManager.MusicMix;
import com.graphsyndicate.core.audio.AvSettings.Level;
import com.graphsyndicate.core.navigation.ScreenId;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.ChipFlight;
import com.graphsyndicate.core.ui.DisplayText;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.core.ui.theme.Theme;
import com.graphsyndicate.core.ui.theme.Styles;
import com.graphsyndicate.domain.map.Vertex;

import java.util.Locale;

/** Layered ticket window and dealer greeting. Every amount is a snapshot from the accepted flow. */
public final class TicketScreen extends BaseScreen {

    public record Admission(Vertex table, int price, int previousBalance, int balance) {}

    private static final float WIDTH = 1200f;
    private static final float HEIGHT = 660f;

    private final boolean welcome;
    private final Admission admission;
    private final int initial;
    private final int finalBalance;
    private final Label balance;
    private final Label dialogue;
    private final Label receipt;
    private final CasinoButton advance;
    private final ChipFlight flight;
    private final float balanceScale;
    private final TextureRegion doorway;
    private final Booth booth = new Booth();
    private boolean completed;
    private boolean soundedDebit;
    private boolean doorsReady;
    private boolean leaving;
    private float doorTime;
    private float time;
    private int displayed = Integer.MIN_VALUE;

    public TicketScreen(GraphSyndicateGame game, Admission admission) {
        super(game);
        this.admission = admission;
        TextureRegion salon = skin.getRegion("salon");
        doorway = new TextureRegion(salon, salon.getRegionWidth() * 2 / 3, 36, 142, 248);
        welcome = admission == null;
        finalBalance = welcome ? game.session().state().tokens() : admission.balance();
        initial = welcome ? 0 : admission.previousBalance();
        int amount = welcome ? finalBalance : admission.price();

        root.center().pad(0);
        booth.setSize(WIDTH, HEIGHT);
        root.add(booth).size(WIDTH, HEIGHT);
        Label marquee = UiText.heading(welcome ? "TAQUILLA" : DisplayText.vertex(admission.table()).toUpperCase(Locale.ROOT), skin);
        centered(marquee, 350, 493, 500, 48);
        balance = UiText.heading("", skin);
        balanceScale = balance.getStyle().font.getData().scaleX;
        centered(balance, 965, 594, 176, 48);
        dialogue = UiText.body(welcome ? "Bienvenido a Graph Syndicate." : greeting(admission.table()), skin);
        centered(dialogue, 290, 123, 620, 35);
        receipt = UiText.accent(welcome ? "" : "Entrada · " + amount + " fichas", skin);
        centered(receipt, 280, 66, 640, 43);
        advance = new CasinoButton("Omitir", CasinoButton.Variant.SECONDARY, skin, this::advance);
        advance.setBounds(949, 47, 186, 54);
        booth.addActor(advance);
        addDoorControl(152, 148);
        addDoorControl(907, 148);
        Vector2 point = new Vector2(600, 274);
        Vector2 hud = new Vector2(954, 620);
        float lead = game.ambientMotion() ? 1.05f : .27f;
        flight = new ChipFlight(game, amount, welcome ? point : hud, welcome ? hud : point,
                lead, welcome, welcome);
        if (game.ambientMotion()) {
            booth.addActor(flight);
        }
        setBalance(initial);
    }

    private void addDoorControl(float x, float y) {
        Actor entrance = new Actor();
        entrance.setBounds(x, y, 151, 274);
        entrance.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float localX, float localY) {
                if (doorsReady) {
                    game.audio().play(Cue.PRESS);
                    advance();
                }
            }
        });
        booth.addActor(entrance);
    }

    private void centered(Label label, float x, float y, float width, float height) {
        label.setAlignment(Align.center);
        label.setBounds(x, y, width, height);
        label.setTouchable(Touchable.disabled);
        booth.addActor(label);
    }

    @Override
    protected void onShow() {
        game.audio().setMusicMix(MusicMix.DIALOGUE);
        float pitch = welcome ? .82f : switch (admission.table()) {
            case ROULETTE -> 1.05f;
            case POKER -> 1.22f;
            case BLACKJACK -> .94f;
            case ORACLE -> .72f;
            case SLOT -> 1.46f;
            case START -> 1f;
        };
        game.audio().play(Cue.CHARACTER, pitch, 0f);
        if (!welcome) {
            game.audio().play(Cue.PAYMENT, pitch, -.15f);
        }
    }

    private void update(float delta) {
        time += delta;
        if (completed) {
            doorTime += delta;
            if (doorTime >= .68f && !doorsReady) {
                doorsReady = true;
                advance.setText(welcome ? "Entrar al casino" : "Jugar");
            }
            return;
        }
        if (!game.ambientMotion()) {
            if (time >= .7f) {
                complete();
            }
            return;
        }
        boolean transferring = flight.isTransferring();
        game.audio().setMusicMix(transferring ? MusicMix.CHIPS : MusicMix.DIALOGUE);
        if (!welcome && transferring && !soundedDebit) {
            soundedDebit = true;
            game.audio().play(Cue.CHIP_REMOVE);
        }
        int moved = flight.receivedAmount();
        setBalance(welcome ? moved : initial - (int) Math.round(((long) initial - finalBalance)
                * (moved / (double) Math.max(1, admission.price()))));
        if (flight.finished()) {
            complete();
        }
    }

    private void setBalance(int amount) {
        if (amount == displayed) {
            return;
        }
        displayed = amount;
        balance.setText(amount + " fichas");
        if (game.ambientMotion()) {
            balance.clearActions();
            balance.setColor(Theme.GOLD_HOVER);
            balance.setFontScale(balanceScale * 1.09f);
            balance.addAction(Actions.sequence(Actions.delay(.065f), Actions.run(() -> balance.setFontScale(balanceScale)),
                    Actions.color(Theme.CREAM, .18f)));
        }
    }

    private void complete() {
        completed = true;
        game.audio().setMusicMix(MusicMix.DIALOGUE);
        setBalance(finalBalance);
        receipt.setText(welcome ? "Recibiste " + finalBalance + " fichas" : "Entrada pagada · " + admission.price() + " fichas");
        dialogue.setText(welcome ? "El salón te espera." : "La mesa está lista.");
        if (welcome) {
            game.audio().play(Cue.WELCOME);
        } else {
            game.audio().play(Cue.STACK);
        }
        game.audio().play(Cue.DIALOGUE);
        game.audio().play(Cue.DOOR);
        if (!game.ambientMotion()) {
            doorTime = .68f;
        }
    }

    @Override
    public void hide() {
        game.audio().setMusicMix(MusicMix.NORMAL);
        super.hide();
    }

    private void advance() {
        if (leaving) {
            return;
        }
        leaving = true;
        goTo(welcome ? ScreenId.MAP : ScreenId.TABLE);
    }

    private static String greeting(Vertex table) {
        return switch (table) {
            case ROULETTE -> "Adelante. La rueda te espera.";
            case POKER -> "Bienvenido. Toma asiento.";
            case BLACKJACK -> "Pasa. Todo está listo.";
            case ORACLE -> "Adelante. Tengo una proposición para ti.";
            case SLOT -> "¡Llegaste! Los rodillos esperan.";
            case START -> "Bienvenido al casino.";
        };
    }

    private final class Booth extends Group {
        @Override
        public void act(float delta) {
            super.act(delta);
            update(delta);
        }

        @Override
        protected void drawChildren(Batch batch, float alpha) {
            float before = batch.getPackedColor();
            float ambient = game.ambientMotion() ? time : 0f;
            paint(batch, "booth", 0, 0, WIDTH, HEIGHT, 1, 1, 1, alpha);
            game.effects().draw(batch, skin.getRegion(Styles.WHITE), WIDTH, HEIGHT, ambient, false);
            float open = completed ? Interpolation.pow3Out.apply(MathUtils.clamp(doorTime / .68f, 0, 1)) : 0f;
            if (open > 0f) {
                batch.setColor(.74f, .61f, .54f, alpha * open);
                batch.draw(doorway, 152, 148, 152, 274);
                batch.draw(doorway, 1058, 148, -152, 274);
            }
            float panelWidth = 151f * (1f - .84f * open);
            paint(batch, "door-leaf", 152, 148, panelWidth, 274, 1, 1, 1, alpha);
            paint(batch, "door-leaf", 1058, 148, -panelWidth, 274, 1, 1, 1, alpha);
            float entry = game.ambientMotion() ? Interpolation.pow3Out.apply(MathUtils.clamp(time * 2.5f, 0, 1)) : 1f;
            float bob = 3.6f * MathUtils.sin(ambient * 3.5f);
            float lean = !completed ? MathUtils.sin(MathUtils.clamp((ambient - .55f) * 2.3f, 0, 1) * MathUtils.PI) * 11 : 0;
            String portrait = welcome ? "owner" : "dealer-" + admission.table().name().toLowerCase(Locale.ROOT);
            if (welcome && !completed && game.ambientMotion()) {
                if (time >= 1.32f && time < 3.26f) {
                    portrait = "owner-deal";
                } else if (time >= .54f && time < 1.32f) {
                    portrait = "owner-show";
                }
            }
            paint(batch, portrait, 470 + lean, 236 + bob - 19 * (1 - entry), 260, 196, 1, 1, 1, alpha * entry);
            if (!welcome && game.ambientMotion() && time > .7f && !completed) {
                float reach = Interpolation.sineOut.apply(MathUtils.clamp((time - .7f) / .4f, 0, 1));
                paint(batch, "hand", 542 + reach * 22, 246 - reach * 17, 110, 79, 1, 1, 1, alpha * reach);
            }
            paint(batch, "glass", 394 + MathUtils.sin(ambient * .9f) * 13, 257, 416, 160, .63f, .90f, 1f, alpha * .43f);
            paint(batch, "counter", 362, 167, 476, 101, 1, 1, 1, alpha);
            float light = .80f + .20f * MathUtils.sin(ambient * 3f);
            paint(batch, "sign", 424, 475, 352, 82, 1, light, .79f, alpha);
            paint(batch, "lamp", 318, 386, 64, 85, 1, light, .83f, alpha);
            paint(batch, "lamp", 817, 386, 64, 85, 1, light, .83f, alpha);
            batch.setColor(1f, 1f, 1f, alpha);
            skin.getDrawable(Styles.PANEL_DARK).draw(batch, 934, 593, 215, 53);
            skin.getDrawable(Styles.PANEL_DARK).draw(batch, 320, 63, 560, 98);
            paint(batch, "chip-green", 939, 605, 29, 29, 1, 1, 1, alpha);
            float particles = game.settings().get(Level.PARTICLES);
            if (game.ambientMotion() && particles > 0) {
                for (int i = 0; i < 19; i++) {
                    float phase = i * 4.16f + ambient * .67f;
                    float x = 120 + i * 83 % 960 + 13 * MathUtils.sin(phase);
                    float y = 146 + (i * 51 + ambient * 17) % 420;
                    paint(batch, "gold-spark", x, y, 7 + i % 7, 7 + i % 7,
                            1, .83f, .46f, alpha * particles * (.3f + .24f * MathUtils.sin(phase)));
                }
            }
            batch.setPackedColor(before);
            super.drawChildren(batch, alpha);
        }

        private void paint(Batch batch, String region, float x, float y, float width, float height,
                           float r, float g, float b, float alpha) {
            batch.setColor(r, g, b, alpha);
            batch.draw(skin.getRegion(region), x, y, width, height);
        }
    }
}
