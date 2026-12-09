package com.graphsyndicate.core.screens;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Scaling;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.graphsyndicate.core.ui.ArtLayout;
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
import com.graphsyndicate.core.ui.CharacterEmotionWidget;
import com.graphsyndicate.core.character.CharacterEmotion;
import com.graphsyndicate.core.character.CatReaction;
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
    private static final float HEIGHT = 675f;

    private final boolean welcome;
    private final Admission admission;
    private final int initial;
    private final int finalBalance;
    private final Label balance;
    private final Label dialogue;
    private final Label receipt;
    private final CasinoButton advance;
    private final ChipFlight flight;
    private final CharacterEmotionWidget medallion;
    private boolean reactedToTransfer;
    private final float balanceScale;
    private final GlyphLayout balanceMeasure = new GlyphLayout();
    private final TextureRegion doorway;
    private final Booth booth = new Booth();
    private final Image counter;
    private final Rectangle fitted = new Rectangle();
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
        TextureRegion salon = game.characterArt().region("salon/arquitectura");
        if (salon == null) {
            salon = skin.getRegion("salon");
        }
        doorway = new TextureRegion(salon, salon.getRegionWidth() * 2 / 3, salon.getRegionHeight() / 10,
                Math.round(salon.getRegionWidth() * .222f), Math.round(salon.getRegionHeight() * .689f));
        welcome = admission == null;
        finalBalance = welcome ? game.session().state().tokens() : admission.balance();
        initial = welcome ? 0 : admission.previousBalance();
        int amount = welcome ? finalBalance : admission.price();

        root.center().pad(0);
        booth.setSize(WIDTH, HEIGHT);
        root.add(booth).size(WIDTH, HEIGHT);
        counter = layer("counter", 359, 164, 482, 111);
        Image meterChip = layer("chip-green", 940, 605, 29, 29);
        Label marquee = UiText.heading(welcome ? "TAQUILLA" : DisplayText.vertex(admission.table()).toUpperCase(Locale.ROOT), skin);
        centered(marquee, 350, 493, 500, 48);
        balance = UiText.heading("", skin);
        balanceScale = balance.getStyle().font.getData().scaleX;
        centered(balance, 973, 591, 179, 57);
        var presentation = game.session().presentation();
        trackCharacterActivity(presentation);
        medallion = new CharacterEmotionWidget(game, presentation, CharacterEmotionWidget.Mount.BOOTH);
        medallion.setBounds(925, 426, 238, 157);
        booth.addActor(medallion);
        var character = game.session().character();
        String welcomeLine = character == null ? "Bienvenido a Graph Syndicate."
                : "Te esperaba, " + character.name() + ". Pasa a mi casino.";
        dialogue = UiText.body(welcome ? welcomeLine : greeting(admission.table()), skin);
        centered(dialogue, 290, 123, 620, 35);
        receipt = UiText.accent(welcome ? "" : "Entrada · " + amount + " fichas", skin);
        centered(receipt, 280, 66, 640, 43);
        advance = new CasinoButton("Omitir", CasinoButton.Variant.SECONDARY, skin, this::advance);
        advance.setBounds(949, 47, 186, 54);
        booth.addActor(advance);
        addDoorControl(152, 148);
        addDoorControl(907, 148);
        var point = ChipFlight.anchor(counter, .5f, .94f);
        var hud = ChipFlight.anchor(meterChip, .5f, .5f);
        float lead = game.ambientMotion() ? 1.05f : .27f;
        flight = new ChipFlight(game, amount, welcome ? point : hud, welcome ? hud : point,
                lead, welcome, welcome);
        if (game.ambientMotion()) {
            booth.addActor(flight);
        }
        setBalance(initial);
    }

    private Image layer(String region, float x, float y, float width, float height) {
        TextureRegion nativeRegion = game.characterArt().region("taquilla/" + region);
        Image image = new Image(nativeRegion != null ? nativeRegion : skin.getRegion(region));
        image.setScaling(Scaling.fit);
        image.setBounds(x, y, width, height);
        image.setTouchable(Touchable.disabled);
        image.setName(region);
        booth.addActor(image);
        return image;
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
            medallion.rest(game.session().character() != null && game.session().character().hasCat()
                    ? CharacterEmotion.THOUGHTFUL : CharacterEmotion.CONFIDENT);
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
                reactToTransfer();
                complete();
            }
            return;
        }
        boolean transferring = flight.isTransferring();
        if (transferring) {
            reactToTransfer();
        }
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

    private void reactToTransfer() {
        if (reactedToTransfer) {
            return;
        }
        reactedToTransfer = true;
        var character = game.session().character();
        if (character != null) {
            medallion.react(character.hasCat() ? CharacterEmotion.FOCUSED : CharacterEmotion.CONFIDENT,
                    CatReaction.TOUCH_CHIP);
            game.audio().play(Cue.PROFILE_REACT);
        }
    }

    private void setBalance(int amount) {
        if (amount == displayed) {
            return;
        }
        displayed = amount;
        String readout = amount + " fichas";
        balance.setText(readout);
        var font = balance.getStyle().font;
        balanceMeasure.setText(font, readout);
        float fit = Math.min(balanceScale, font.getScaleX() * (balance.getWidth() - 12f) / balanceMeasure.width);
        balance.setFontScale(fit);
        if (game.ambientMotion()) {
            balance.clearActions();
            balance.setColor(Theme.GOLD_HOVER);
            balance.setFontScale(Math.min(fit * 1.09f, font.getScaleX() * (balance.getWidth() - 8f) / balanceMeasure.width));
            balance.addAction(Actions.sequence(Actions.delay(.065f), Actions.run(() -> balance.setFontScale(fit)),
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
            TextureRegion architecture = game.characterArt().region("taquilla/arquitectura");
            batch.setColor(1, 1, 1, alpha);
            if (architecture != null) {
                batch.flush();
                if (clipBegin(0, 0, WIDTH, HEIGHT)) {
                    ArtLayout.cover(batch, architecture, 0, 0, WIDTH, HEIGHT, .5f, .5f);
                    batch.flush();
                    clipEnd();
                }
            } else {
                paint(batch, "booth", 0, 0, WIDTH, HEIGHT, 1, 1, 1, alpha);
            }
            game.effects().draw(batch, skin.getRegion(Styles.WHITE), WIDTH, HEIGHT, ambient, false);
            float open = completed ? Interpolation.pow3Out.apply(MathUtils.clamp(doorTime / .68f, 0, 1)) : 0f;
            drawDoor(batch, 152, 148, open, false, alpha);
            drawDoor(batch, 907, 148, open, true, alpha);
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
            paint(batch, portrait, 447 + lean, 236 + bob - 19 * (1 - entry), 306, 219, 1, 1, 1, alpha * entry);
            if (!welcome && game.ambientMotion() && time > .7f && !completed) {
                float reach = Interpolation.sineOut.apply(MathUtils.clamp((time - .7f) / .4f, 0, 1));
                paint(batch, "hand", 542 + reach * 22, 246 - reach * 17, 110, 79, 1, 1, 1, alpha * reach);
            }
            paint(batch, "glass", 394 + MathUtils.sin(ambient * .9f) * 13, 257, 416, 160, .63f, .90f, 1f, alpha * .12f);
            float light = .80f + .20f * MathUtils.sin(ambient * 3f);
            paint(batch, "sign", 424, 475, 352, 82, 1, light, .79f, alpha);
            paint(batch, "lamp", 318, 386, 64, 85, 1, light, .83f, alpha);
            paint(batch, "lamp", 817, 386, 64, 85, 1, light, .83f, alpha);
            batch.setColor(1f, 1f, 1f, alpha);
            skin.getDrawable(Styles.PANEL).draw(batch, 925, 584, 238, 71);
            skin.getDrawable(Styles.PANEL_DARK).draw(batch, 320, 63, 560, 98);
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

        private void drawDoor(Batch batch, float x, float y, float open, boolean mirrored,
                              float alpha) {
            batch.flush();
            if (!clipBegin(x, y, 151, 274)) {
                return;
            }
            if (open > 0f) {
                batch.setColor(.74f, .61f, .54f, alpha * open);
                ArtLayout.cover(batch, doorway, x, y, 151, 274, .5f, .5f);
            }
            TextureRegion leaf = game.characterArt().region("taquilla/door-leaf");
            if (leaf == null) {
                leaf = skin.getRegion("door-leaf");
            }
            float shift = open * 139 * (mirrored ? 1 : -1);
            Rectangle box = ArtLayout.fit(leaf, x + shift, y, 151, 274, fitted);
            if (open < 1f && box.width < 146f) {
                batch.setColor(.13f, .035f, .057f, alpha);
                batch.draw(skin.getRegion(Styles.WHITE), x + shift, y, 151, 274);
            }
            batch.setColor(1, 1, 1, alpha);
            batch.draw(leaf, mirrored ? box.x + box.width : box.x, box.y,
                    mirrored ? -box.width : box.width, box.height);
            batch.flush();
            clipEnd();
        }

        private void paint(Batch batch, String name, float x, float y, float width, float height,
                           float r, float g, float b, float alpha) {
            TextureRegion region = game.characterArt().region("taquilla/" + name);
            if (region == null) {
                region = skin.getRegion(name);
            }
            Rectangle box = ArtLayout.fit(region, x, y, width, height, fitted);
            batch.setColor(r, g, b, alpha);
            batch.draw(region, box.x, box.y, box.width, box.height);
        }
    }
}
