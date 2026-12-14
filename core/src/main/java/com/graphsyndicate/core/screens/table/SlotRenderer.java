package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.WidgetGroup;
import com.badlogic.gdx.scenes.scene2d.utils.ScissorStack;
import com.badlogic.gdx.utils.Align;
import com.graphsyndicate.core.GraphSyndicateGame;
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
            spin = new CasinoButton("Girar", CasinoButton.Variant.PRIMARY, skin,
                    () -> onAction.accept(view.actions().getFirst()));
            spin.setBounds(625, 55, 183, 55);
            spin.setVisible(!view.actions().isEmpty());
            machine.addActor(spin);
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
                batch.setColor(i % 3 == 0 ? accent : GOLD);
                batch.draw(art.lamp, x - 11, 548, 22, 22);
                batch.setColor(DORMANT);
                batch.draw(art.lamp, x - 11, 137, 22, 22);
            }
            for (int i = 0; i < 8; i++) {
                batch.setColor(i % 2 == 0 ? accent : GOLD);
                batch.draw(art.lamp, 84, 187 + i * 30, 18, 18);
                batch.draw(art.lamp, 818, 187 + i * 30, 18, 18);
            }
        }

        private void drawLever(Batch batch) {
            batch.setColor(PAYLINE);
            batch.draw(art.white, 878, 251, 12, 115);
            batch.setColor(GOLD);
            batch.draw(art.white, 880, 251, 3, 115);
            batch.setColor(Color.WHITE);
            batch.draw(art.lever, 865, 345, 42, 42);
        }

        void reveal(RoundView result, Runnable complete) {
            spin.setVisible(false);
            readReels(result);
            complete.run();
        }
    }
}
