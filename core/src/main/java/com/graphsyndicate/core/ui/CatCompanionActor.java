package com.graphsyndicate.core.ui;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.audio.AvSettings.Level;
import com.graphsyndicate.core.character.CatInteractionController;
import com.graphsyndicate.core.character.CatReaction;
import com.graphsyndicate.core.character.CharacterSessionState;

/** The companion owns its hit target, frames and click sequence separately from the portrait. */
public final class CatCompanionActor extends Group {
    private final GraphSyndicateGame game;
    private final CharacterSessionState state;
    private final boolean preview;
    private final CatInteractionController clicks = new CatInteractionController();
    private final Label title;
    private final Rectangle petBounds = new Rectangle();
    private CatReaction reaction;
    private float clock;
    private float elapsed;

    public CatCompanionActor(GraphSyndicateGame game, CharacterSessionState state) {
        this(game, state, false);
    }

    public CatCompanionActor(GraphSyndicateGame game, CharacterSessionState state, boolean preview) {
        this.game = game;
        this.preview = preview;
        this.state = state;
        setName(state.character().companionName());
        title = UiText.small("Dr. Miau", game.skin());
        title.setAlignment(Align.center);
        title.setTouchable(Touchable.disabled);
        title.setVisible(false);
        addActor(title);
        addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (state.sleeping()) {
                    state.wake();
                    clicks.clear();
                    react(CatReaction.WAKE);
                } else {
                    clicks.click();
                }
            }
        });
        setVisible(game.characterArt().available());
    }

    public void clearReaction() {
        reaction = null;
    }

    public void react(CatReaction next) {
        if (next == null || !isVisible()) {
            return;
        }
        reaction = next;
        elapsed = 0f;
        if (next.cue() != null) {
            game.audio().play(next.cue(), 1f, .1f);
        }
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        clock += delta;
        elapsed += delta;
        if (elapsed >= (reaction == CatReaction.DANCE || reaction == CatReaction.TRACK_BALL ? 2f : 1.15f)) {
            reaction = null;
        }
        CatReaction clicked = clicks.advance(delta);
        if (clicked != null) {
            react(clicked);
        }
        title.setVisible(reaction == CatReaction.MIAU);
        title.setBounds(0, getHeight() - 17, getWidth(), 19);
    }

    @Override
    public void draw(Batch batch, float alpha) {
        float previous = batch.getPackedColor();
        boolean motion = game.ambientMotion();
        String region = region();
        if (reaction == CatReaction.TRACK_BALL && motion && (int) (elapsed * 9f) % 2 == 1) {
            region = "gato/mirar-derecha";
        }
        float frameTime = motion ? (reaction == null ? clock : elapsed) : 0f;
        TextureRegion frame = game.characterArt().frame(region, frameTime, .14f,
                reaction == null || reaction == CatReaction.DANCE);
        if (frame == null) {
            frame = game.characterArt().region(region);
        }
        if (frame != null) {
            float jump = reaction == CatReaction.JUMP && motion
                    ? 18f * MathUtils.sin(MathUtils.PI * Math.min(1f, elapsed / .65f)) : 0f;
            batch.setColor(1, 1, 1, alpha);
            float breath = motion && reaction == null && region.equals("gato/reposo-nativo")
                    ? MathUtils.sin(clock * 3f) * 1.4f : 0f;
            ArtLayout.fit(frame, getX(), getY(), getWidth(), getHeight(), petBounds);
            batch.draw(frame, petBounds.x, petBounds.y + jump + breath, petBounds.width, petBounds.height);
            if (reaction == CatReaction.TOUCH_CARD) {
                batch.draw(game.skin().getRegion("card-back"), getX() + getWidth() * .78f, getY(),
                        getWidth() * .16f, getHeight() * .23f);
            }
            if (reaction == CatReaction.DANCE && motion) {
                drawDanceSparks(batch, alpha);
            }
        }
        batch.setPackedColor(previous);
        super.draw(batch, alpha);
    }

    private String region() {
        if (reaction != null) {
            if (preview && reaction == CatReaction.SLEEP) {
                return "gato/dormir-nativo";
            }
            if (reaction == CatReaction.PERCH && elapsed > .57f) {
                return CatReaction.GLASSES.region();
            }
            return reaction.region();
        }
        if (state.sleeping()) {
            return "gato/dormir-nativo";
        }
        if (preview || !game.ambientMotion()) {
            return "gato/reposo-nativo";
        }
        float cycle = clock % 19f;
        if (cycle > 17f) return "gato/estirar";
        if (cycle > 16f) return "gato/bostezo";
        if (cycle > 13f) return "gato/cola";
        if (cycle > 9f && cycle < 10.5f) return "gato/mirar-izquierda";
        if (cycle > 11f) return "gato/caminar";
        if (cycle > 8f) return "gato/sentado";
        return "gato/reposo-nativo";
    }

    private void drawDanceSparks(Batch batch, float alpha) {
        int count = Math.round(12 * game.settings().get(Level.PARTICLES));
        for (int i = 0; i < count; i++) {
            String color = switch (i % 3) {
                case 0 -> "blanco";
                case 1 -> "azul";
                default -> "naranja";
            };
            TextureRegion spark = game.characterArt().region("particulas/destello-" + color);
            if (spark != null) {
                float phase = (elapsed * .8f + i * .37f) % 1f;
                float x = getX() + getWidth() * (.5f + .62f * MathUtils.sin(i * 2.4f + phase));
                float y = getY() + getHeight() * phase;
                batch.setColor(1f, 1f, 1f, alpha * (1f - phase));
                batch.draw(spark, x, y, 14, 14);
            }
        }
    }
}
