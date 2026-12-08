package com.graphsyndicate.core.ui;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.audio.AvSettings.Level;
import com.graphsyndicate.core.character.CharacterSessionState;
import com.graphsyndicate.core.character.TatoInteractionController;
import com.graphsyndicate.core.character.TatoReaction;

/** Tato animates approved poses independently of Sexpeda's portrait. */
public final class TatoCompanionActor extends Actor {
    private final GraphSyndicateGame game;
    private final CharacterSessionState state;
    private final TatoInteractionController clicks = new TatoInteractionController();
    private final Rectangle petBounds = new Rectangle();
    private float time;
    private float elapsed;
    private TatoReaction reaction;

    public TatoCompanionActor(GraphSyndicateGame game, CharacterSessionState state) {
        this.game = game;
        this.state = state;
        setName(state.character().companionName());
        addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (state.sleeping()) {
                    state.wake();
                    clicks.clear();
                    react(TatoReaction.WAKE);
                } else {
                    state.activity();
                    clicks.click();
                }
            }
        });
    }

    public void react(TatoReaction next) {
        reaction = next;
        elapsed = 0f;
        if (isVisible() && next.cue() != null) {
            game.audio().play(next.cue(), 1f, 0f);
        }
    }

    public void clearReaction() {
        reaction = null;
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        if (!isVisible()) {
            clicks.clear();
            clearReaction();
            return;
        }
        time += delta;
        elapsed += delta;
        if (reaction != null && elapsed >= reaction.duration()) {
            clearReaction();
        }
        TatoReaction clicked = clicks.advance(delta);
        if (clicked != null) {
            react(clicked);
        }
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        float previous = batch.getPackedColor();
        batch.setColor(1f, 1f, 1f, parentAlpha * getColor().a);
        if (reaction != null) {
            drawReaction(game, batch, reaction, elapsed, getX(), getY(), getWidth(), getHeight(), petBounds);
        } else {
            String pose = state.sleeping() ? "dormir" : "sentado";
            float sway = !state.sleeping() && game.ambientMotion() && time % 9f > 3f
                    ? MathUtils.sin(time * 5f) * 2f : 0f;
            drawPose(game, batch, pose, getX(), getY(), getWidth(), getHeight(), sway, petBounds);
        }
        batch.setPackedColor(previous);
    }

    static void drawReaction(GraphSyndicateGame game, Batch batch, TatoReaction reaction, float time,
                             float x, float y, float width, float height, Rectangle bounds) {
        boolean motion = game.ambientMotion();
        float t = MathUtils.clamp(time / reaction.duration(), 0f, 1f);
        float envelope = MathUtils.sin(MathUtils.PI * t);
        float beat = MathUtils.sin(t * MathUtils.PI2 * 3f);
        String pose = reaction.pose();
        float rotation = 0f;
        float lift = 0f;
        float slide = 0f;
        if (motion) {
            switch (reaction) {
                case PAW, POKER_WIN -> pose = t < .15f ? "sentado" : "pata";
                case TAIL, ROULETTE_WIN -> {
                    rotation = beat * 7f * envelope;
                }
                case ALERT, WAKE -> lift = Math.max(0f, beat) * .09f * height;
                case SALUTE -> {
                    pose = t < .28f ? "sentado" : "pata";
                    rotation = 8f * envelope;
                }
                case DANCE -> {
                    pose = beat > 0f ? "pata" : "celebrar";
                    rotation = beat * 12f * envelope;
                    lift = Math.abs(beat) * .08f * height * envelope;
                }
                case JACKPOT, SLOT_WIN -> lift = Math.abs(beat) * .13f * height * envelope;
                case COMFORT -> {
                    pose = t < .25f ? "sentado" : "pata";
                    slide = -.11f * width * envelope;
                }
                case BLACKJACK_WIN -> lift = envelope * .18f * height;
                case ORACLE_WIN -> rotation = -11f * envelope;
                case BALL -> slide = beat * .09f * width * envelope;
                case CARDS, CHIPS -> slide = -.07f * width * envelope;
                case WATCH, SLEEP -> { }
            }
        }
        drawPose(game, batch, pose, x + slide, y + lift, width, height, rotation, bounds);
        if (motion && (reaction == TatoReaction.JACKPOT || reaction == TatoReaction.SLOT_WIN
                || reaction == TatoReaction.DANCE || reaction == TatoReaction.SALUTE
                || reaction == TatoReaction.ORACLE_WIN)) {
            drawSparks(game, batch, reaction, t, bounds);
        }
    }

    private static void drawPose(GraphSyndicateGame game, Batch batch, String pose, float x, float y,
                                 float width, float height, float rotation, Rectangle bounds) {
        var sprite = game.characterArt().region("tato/" + pose);
        if (sprite == null) {
            return;
        }
        ArtLayout.fit(sprite, x, y, width, height, bounds);
        batch.draw(sprite, bounds.x, bounds.y, bounds.width / 2f, 0f, bounds.width, bounds.height,
                -1f, 1f, rotation);
    }

    private static void drawSparks(GraphSyndicateGame game, Batch batch, TatoReaction reaction,
                                   float time, Rectangle bounds) {
        var spark = game.characterArt().region(reaction == TatoReaction.ORACLE_WIN
                ? "particulas/pi" : "particulas/destello-amarillo");
        if (spark == null) {
            return;
        }
        int count = Math.round(9 * game.settings().get(Level.PARTICLES));
        for (int i = 0; i < count; i++) {
            float angle = MathUtils.PI2 * (i / (float) count + time * .3f);
            float radius = bounds.width * (.2f + .23f * time);
            float size = bounds.width * .09f * MathUtils.sin(MathUtils.PI * time);
            batch.draw(spark, bounds.x + bounds.width / 2f + MathUtils.cos(angle) * radius - size / 2f,
                    bounds.y + bounds.height * .58f + MathUtils.sin(angle) * radius - size / 2f, size, size);
        }
    }
}
