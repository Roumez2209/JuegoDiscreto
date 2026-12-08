package com.graphsyndicate.core.ui;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.character.CharacterSessionState;

/** Tato's poses are cosmetic and independent of Sexpeda's portrait. */
public final class TatoCompanionActor extends Actor {
    private final GraphSyndicateGame game;
    private final CharacterSessionState state;
    private float time;
    private float reactionTime;
    private String reaction;

    public TatoCompanionActor(GraphSyndicateGame game, CharacterSessionState state) {
        this.game = game;
        this.state = state;
        setName(state.character().companionName());
        addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (reactionTime <= 0f) {
                    state.activity();
                    react("pata");
                }
            }
        });
    }

    public void react(String pose) {
        reaction = pose;
        reactionTime = 1.3f;
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        time += delta;
        reactionTime = Math.max(0f, reactionTime - delta);
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        boolean motion = game.ambientMotion();
        float cycle = time % 9f;
        String pose = reactionTime > 0f ? reaction
                : state.inactive() >= 30f ? "dormir"
                : motion && cycle > 7f ? "asomar"
                : motion && cycle > 3f && (int) (time * 5f) % 2 == 1 ? "cola" : "sentado";
        var sprite = game.characterArt().region("tato/" + pose);
        if (sprite == null) {
            return;
        }
        float previous = batch.getPackedColor();
        float size = Math.min(getWidth(), getHeight());
        float bob = motion && !pose.equals("dormir") ? MathUtils.sin(time * 3f) * 1.8f : 0f;
        batch.setColor(1f, 1f, 1f, parentAlpha * getColor().a);
        batch.draw(sprite, getX() + (getWidth() + size) / 2f, getY() + bob, -size, size);
        batch.setPackedColor(previous);
    }
}
