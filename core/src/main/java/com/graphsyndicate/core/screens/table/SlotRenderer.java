package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.WidgetGroup;
import com.badlogic.gdx.scenes.scene2d.utils.ScissorStack;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.audio.AudioManager.Cue;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.domain.games.slot.SlotRules;
import com.graphsyndicate.domain.table.ActionOption;
import com.graphsyndicate.domain.table.RoundView;
import com.graphsyndicate.domain.table.ViewKind;

import java.util.List;
import java.util.function.Consumer;
import java.util.stream.IntStream;

public final class SlotRenderer implements RoundRenderer {
    private final GraphSyndicateGame game;

    public SlotRenderer(GraphSyndicateGame game) {
        this.game = game;
    }

    @Override
    public Actor render(RoundView view, Skin skin, Consumer<ActionOption> onAction) {
        return new Reels(game, view, skin, onAction);
    }

    static List<String> symbols(RoundView view) {
        return IntStream.range(0, 3).mapToObj(index -> view.items().stream()
                .filter(item -> item.kind() == ViewKind.SYMBOL && item.id().equals("reel." + index))
                .findFirst().orElseThrow().value()).toList();
    }

    static final class Reels extends WidgetGroup {
        private static final int WIDTH = 960;
        private static final int HEIGHT = 572;
        private static final int[] RESTING = {2, 0, 4};
        private static final float[] WINDOW_X = {134, 362, 590};
        private static final float WINDOW_Y = 170;
        private static final float WINDOW_WIDTH = 204;
        private static final float WINDOW_HEIGHT = 210;
        private static final float STRIDE = 136;
        private static final float SYMBOL_SIZE = 128;
        private static final Color GOLD = Color.valueOf("ffd47a");
        private static final Color DORMANT = Color.valueOf("795038");
        private static final Color PAYLINE = Color.valueOf("a76c2f");
        private static final Color SHADOW = Color.valueOf("38202a");

        private final GraphSyndicateGame game;
        private final Group machine = new Group();
        private final SlotArtwork art;
        private final Color accent;
        private final Rectangle clipping = new Rectangle();
        private final Rectangle scissors = new Rectangle();
        private final float[] positions = new float[3];
        private final Label marquee;
        private final Label phase;
        private final CasinoButton spin;
        private final Actor leverHit = new Actor();
        private final int[] starts = new int[SlotMotion.REELS];
        private final int[] targets = new int[SlotMotion.REELS];
        private float spinTime;
        private int stopped;
        private boolean submitted;
        private Runnable secondStop;
        private Runnable finished;

        Reels(GraphSyndicateGame game, RoundView view, Skin skin, Consumer<ActionOption> onAction) {
            this.game = game;
            art = new SlotArtwork(skin);
            accent = game.characterTheme().route();
            setTouchable(Touchable.childrenOnly);
            machine.setSize(WIDTH, HEIGHT);
            machine.setTouchable(Touchable.childrenOnly);
            addActor(machine);
            machine.addActor(new Actor() {
                @Override
                public void draw(Batch batch, float parentAlpha) {
                    drawCabinet(batch);
                }
            });
            marquee = text(UiText.title("TRAGAMONEDAS", skin), 180, 465, 580, 62);
            marquee.setColor(GOLD);
            phase = text(UiText.accent(view.finished() ? "Resultado confirmado" : "BONUS GRATIS", skin),
                    290, 431, 360, 29);
            phase.setColor(GOLD);
            readReels(view);
            Runnable pull = () -> {
                if (submitted || view.actions().isEmpty()) return;
                submitted = true;
                spinDisabled();
                onAction.accept(view.actions().getFirst());
            };
            spin = new CasinoButton("Girar", CasinoButton.Variant.PRIMARY, skin, pull);
            spin.setBounds(625, 55, 183, 55);
            spin.setVisible(!view.actions().isEmpty());
            machine.addActor(spin);
            leverHit.setName("Palanca");
            leverHit.setBounds(857, 236, 68, 172);
            leverHit.setTouchable(view.finished() ? Touchable.disabled : Touchable.enabled);
            leverHit.addListener(new ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    pull.run();
                }
            });
            machine.addActor(leverHit);
        }

        private void spinDisabled() {
            spin.setDisabled(true);
            leverHit.setTouchable(Touchable.disabled);
        }

        @Override
        public void act(float delta) {
            super.act(delta);
            if (finished == null) return;
            spinTime += delta;
            for (int i = 0; i < positions.length; i++) {
                positions[i] = SlotMotion.position(starts[i], targets[i], i, spinTime);
            }
            while (stopped < positions.length && spinTime >= SlotMotion.stopTime(stopped)) {
                game.audio().play(Cue.COLLISION, .84f + stopped * .14f, (stopped - 1) * .56f);
                if (++stopped == 2) secondStop.run();
            }
            if (spinTime >= SlotMotion.endTime()) finishSpin();
        }

        private Label text(Label label, float x, float y, float width, float height) {
            label.setAlignment(Align.center);
            label.setTouchable(Touchable.disabled);
            label.setBounds(x, y, width, height);
            machine.addActor(label);
            return label;
        }

        @Override
        public void layout() {
            float scale = Math.min(getWidth() / WIDTH, getHeight() / HEIGHT);
            machine.setScale(scale);
            machine.setPosition((getWidth() - WIDTH * scale) / 2, (getHeight() - HEIGHT * scale) / 2);
        }

        private void readReels(RoundView view) {
            var values = symbols(view);
            for (int i = 0; i < positions.length; i++) {
                positions[i] = symbolIndex(values.get(i), i);
            }
        }

        static int symbolIndex(String value, int reel) {
            if (value.equals("?")) return RESTING[reel];
            int index = SlotRules.SYMBOLS.indexOf(value);
            if (index < 0) throw new IllegalArgumentException("Unknown slot symbol: " + value);
            return index;
        }

        private void drawCabinet(Batch batch) {
            batch.setColor(Color.WHITE);
            batch.draw(art.cabinet, 0, 0, WIDTH, HEIGHT);
            for (int i = 0; i < positions.length; i++) drawReel(batch, i);
            drawLamps(batch);
            drawLever(batch);
            batch.setColor(Color.WHITE);
        }

        private void drawReel(Batch batch, int reel) {
            float x = WINDOW_X[reel];
            batch.setColor(Color.WHITE);
            batch.draw(art.ivory, x, WINDOW_Y, WINDOW_WIDTH, WINDOW_HEIGHT);
            clipping.set(x, WINDOW_Y, WINDOW_WIDTH, WINDOW_HEIGHT);
            batch.flush();
            getStage().calculateScissors(clipping, scissors);
            if (!ScissorStack.pushScissors(scissors)) return;
            float center = WINDOW_Y + WINDOW_HEIGHT / 2;
            float position = positions[reel];
            int nearest = Math.round(position);
            for (int index = nearest - 1; index <= nearest + 1; index++) {
                float offset = (index - position) * STRIDE;
                float shade = 1 - .53f * Math.min(1, Math.abs(offset) / STRIDE);
                batch.setColor(shade, shade, shade, 1);
                batch.draw(art.symbol(index), x + (WINDOW_WIDTH - SYMBOL_SIZE) / 2,
                        center + offset - SYMBOL_SIZE / 2, SYMBOL_SIZE, SYMBOL_SIZE);
            }
            for (int band = 0; band < 4; band++) {
                batch.setColor(SHADOW.r, SHADOW.g, SHADOW.b, .21f - .047f * band);
                batch.draw(art.white, x, WINDOW_Y + band * 8, WINDOW_WIDTH, 8);
                batch.draw(art.white, x, WINDOW_Y + WINDOW_HEIGHT - (band + 1) * 8, WINDOW_WIDTH, 8);
            }
            batch.setColor(PAYLINE);
            batch.draw(art.white, x + 1, center - 1, 29, 2);
            batch.draw(art.white, x + WINDOW_WIDTH - 30, center - 1, 29, 2);
            batch.flush();
            ScissorStack.popScissors();
        }

        private void drawLamps(Batch batch) {
            for (int i = 0; i < 18; i++) {
                float x = 102 + i * 42;
                lamp(batch, i, x - 11, 548, 22, true);
                lamp(batch, 43 - i, x - 11, 137, 22, false);
            }
            for (int i = 0; i < 8; i++) {
                lamp(batch, 51 - i, 84, 187 + i * 30, 18, true);
                lamp(batch, 25 - i, 818, 187 + i * 30, 18, true);
            }
        }

        private void lamp(Batch batch, int index, float x, float y, float size, boolean idleOn) {
            int sweep = (int) (spinTime * 24) - index;
            boolean on = finished == null ? idleOn : Math.floorMod(sweep, 52) < 12;
            batch.setColor(on ? index % 3 == 0 ? accent : GOLD : DORMANT);
            batch.draw(art.lamp, x, y, size, size);
        }

        private void drawLever(Batch batch) {
            float pull = SlotMotion.lever(spinTime);
            float handleY = 345 - 118 * pull;
            float handleX = 865 + 36 * (float) Math.sin(Math.PI * pull / 2);
            float pivotX = 885;
            float pivotY = 250;
            float dx = handleX + 21 - pivotX;
            float dy = handleY + 21 - pivotY;
            float length = (float) Math.hypot(dx, dy);
            float rotation = (float) Math.toDegrees(Math.atan2(dy, dx));
            batch.setColor(PAYLINE);
            batch.draw(art.white, pivotX, pivotY - 6, 0, 6, length, 12, 1, 1, rotation,
                    0, 0, 1, 1, false, false);
            batch.setColor(GOLD);
            batch.draw(art.white, pivotX, pivotY - 2, 0, 2, length, 4, 1, 1, rotation,
                    0, 0, 1, 1, false, false);
            batch.setColor(Color.WHITE);
            batch.draw(art.lever, handleX, handleY, 42, 42);
        }

        void reveal(RoundView result, Runnable beforeLastReel, Runnable complete) {
            var values = symbols(result);
            for (int i = 0; i < targets.length; i++) {
                starts[i] = Math.round(positions[i]);
                targets[i] = SlotMotion.stopAt(starts[i], symbolIndex(values.get(i), i), i);
            }
            secondStop = beforeLastReel;
            finished = complete;
            spin.setVisible(false);
            phase.setText("Rodillos en movimiento");
            game.audio().play(Cue.PAYMENT, .85f, -.4f);
            if (!game.ambientMotion()) {
                finishSpin();
            } else {
                game.audio().play(Cue.WHEEL_DRIVE, .72f, 0f);
            }
        }

        private void finishSpin() {
            spinTime = SlotMotion.endTime();
            for (int i = 0; i < positions.length; i++) positions[i] = targets[i];
            Runnable complete = finished;
            finished = null;
            game.audio().play(Cue.WHEEL_RESULT, .82f, .35f);
            complete.run();
        }
    }
}
