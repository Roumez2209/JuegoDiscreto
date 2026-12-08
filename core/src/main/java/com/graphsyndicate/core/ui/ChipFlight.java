package com.graphsyndicate.core.ui;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import java.util.function.Consumer;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.audio.AudioManager.Cue;
import com.graphsyndicate.core.audio.AvSettings.Level;

/** Presentation-only transfer. A large amount is batched into at most 60 visual chips. */
public final class ChipFlight extends Actor {

    private static final float STAGGER = .034f;
    private static final float DROP = .31f;
    private static final float FLIGHT = .66f;

    private final GraphSyndicateGame game;
    private final TextureRegion[] chips;
    private final TextureRegion spark;
    private final Consumer<Vector2> source;
    private final Consumer<Vector2> destination;
    private final Vector2 from = new Vector2();
    private final Vector2 to = new Vector2();
    private final int amount;
    private final int count;
    private final boolean staging;
    private final boolean melodic;
    private final float lead;
    private final float sendAt;
    private float elapsed;
    private int landed;
    private int received;

    public ChipFlight(GraphSyndicateGame game, int amount, Consumer<Vector2> source, Consumer<Vector2> destination, float lead,
                      boolean staging, boolean melodic) {
        this.game = game;
        this.amount = Math.max(0, amount);
        this.count = Math.min(this.amount, 60);
        this.source = source;
        this.destination = destination;
        this.lead = lead;
        this.staging = staging;
        this.melodic = melodic;
        sendAt = lead + (staging ? DROP + STAGGER * count + .19f : 0);
        chips = new TextureRegion[]{art("fichas/roja", "chip-red"),
                art("fichas/azul", "chip-blue"), art("fichas/verde", "chip-green")};
        spark = art("fichas/destello", "gold-spark");
        setTouchable(Touchable.disabled);
    }

    private TextureRegion art(String name, String fallback) {
        TextureRegion nativeRegion = game.characterArt().region(name);
        return nativeRegion == null ? game.skin().getRegion(fallback) : nativeRegion;
    }

    /** An anchor is evaluated after Scene2D layout, in actual Stage coordinates. */
    public static Consumer<Vector2> anchor(Actor actor, float x, float y) {
        return point -> actor.localToStageCoordinates(point.set(actor.getWidth() * x, actor.getHeight() * y));
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        elapsed += delta;
        if (staging) {
            while (landed < count && elapsed >= lead + landed * STAGGER + DROP * .64f) {
                game.audio().play(landed % 5 == 0 ? Cue.COLLISION : Cue.CHIP, .9f + .07f * (landed % 4), -.1f);
                landed++;
            }
            if (landed == count && elapsed >= sendAt && elapsed - delta < sendAt && count > 0) {
                game.audio().play(Cue.STACK);
            }
        }
        while (received < count && elapsed >= sendAt + received * STAGGER + FLIGHT) {
            if (melodic) {
                game.audio().count(received, count);
            } else {
                game.audio().play(Cue.CHIP, .82f + .04f * (received % 5), .1f);
            }
            received++;
        }
    }

    public boolean isTransferring() {
        return count > 0 && elapsed >= lead && received < count;
    }

    public int receivedAmount() {
        return count == 0 ? amount : (int) ((long) amount * received / count);
    }

    public boolean finished() {
        return elapsed >= lead && received == count;
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        source.accept(from);
        destination.accept(to);
        getParent().stageToLocalCoordinates(from);
        getParent().stageToLocalCoordinates(to);
        float previous = batch.getPackedColor();
        float particles = game.settings().get(Level.PARTICLES);
        boolean motion = game.ambientMotion();
        for (int i = 0; i < count; i++) {
            float local = elapsed - sendAt - i * STAGGER;
            float drop = (elapsed - lead - i * STAGGER) / DROP;
            float spread = staging ? ((i % 9) - 4) * 15f : 0f;
            float x = from.x + spread;
            float y = from.y + (staging ? 4f * (i % 5) : 0f);
            if (local < 0f) {
                if (!staging || drop < 0f) {
                    continue;
                }
                float bounce = Interpolation.bounceOut.apply(MathUtils.clamp(drop, 0f, 1f));
                y += motion ? (1f - bounce) * 72f : 0f;
                drawChip(batch, chips[i % chips.length], x, y, 35f,
                        motion ? -22f * (1f - bounce) : 0f, parentAlpha);
            } else if (local < FLIGHT) {
                float t = local / FLIGHT;
                float travel = Interpolation.sine.apply(t);
                x = MathUtils.lerp(x, to.x, travel);
                y = MathUtils.lerp(y, to.y, travel) + (motion ? MathUtils.sin(t * MathUtils.PI) * (67f + i % 3 * 16f) : 0f);
                float size = MathUtils.lerp(35, 21, travel);
                drawChip(batch, chips[i % chips.length], x, y, size,
                        motion ? t * (i % 2 == 0 ? 270 : -270) : 0, parentAlpha);
            } else if (motion && i % 3 == 0 && local < FLIGHT + .18f && particles > 0f) {
                float fade = 1f - (local - FLIGHT) / .18f;
                float size = 24f + 44f * (1f - fade);
                drawChip(batch, spark, to.x, to.y, size, i * 19f, parentAlpha * fade * particles);
            }
        }
        batch.setPackedColor(previous);
    }

    private void drawChip(Batch batch, TextureRegion region, float x, float y, float size,
                          float angle, float alpha) {
        batch.setColor(1f, 1f, 1f, alpha);
        float width = size * Math.min(1f, region.getRegionWidth() / (float) region.getRegionHeight());
        float height = size * Math.min(1f, region.getRegionHeight() / (float) region.getRegionWidth());
        batch.draw(region, x - width / 2f, y - height / 2f,
                width / 2f, height / 2f, width, height, 1f, 1f, angle);
    }
}
