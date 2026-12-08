package com.graphsyndicate.core.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.character.CharacterDefinition;
import com.graphsyndicate.core.ui.theme.Styles;

/** Full-body stage with a gentle idle and a short reveal on selection. */
public final class CharacterPreview extends Widget {
    private static final float REVEAL_SECONDS = .66f;
    private final GraphSyndicateGame game;
    private final TextureRegion pixel;
    private final com.badlogic.gdx.math.Rectangle fitted = new com.badlogic.gdx.math.Rectangle();
    private CharacterDefinition character;
    private Color trim;
    private float time;
    private float reveal = REVEAL_SECONDS;

    public CharacterPreview(GraphSyndicateGame game) {
        this.game = game;
        pixel = game.skin().getRegion(Styles.WHITE);
        setTouchable(Touchable.disabled);
    }

    public void show(CharacterDefinition character, boolean animate) {
        this.character = character;
        time = 0f;
        trim = Color.valueOf(character.trim());
        reveal = animate && game.ambientMotion() ? 0f : REVEAL_SECONDS;
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        if (game.ambientMotion()) {
            time += delta;
            reveal = Math.min(REVEAL_SECONDS, reveal + delta);
        }
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        if (character == null) {
            return;
        }
        float previous = batch.getPackedColor();
        boolean motion = game.ambientMotion();
        float progress = motion ? Interpolation.pow3Out.apply(reveal / REVEAL_SECONDS) : 1f;
        float center = getX() + getWidth() / 2;
        float base = getY() + 42;
        float height = (getHeight() - 72) * (.96f + .04f * progress);
        String id = character.id();
        TextureRegion sprite = motion ? animatedFrame(id) : game.characterArt().region(id + "/cuerpo");
        float idle = motion ? MathUtils.sin(time * 2f) * 4f : 0f;
        float haloY = getY() + getHeight() * .53f;

        batch.setColor(trim.r, trim.g, trim.b, .44f * parentAlpha);
        float radius = 198f;
        float edge = radius * (float) Math.sqrt(2f);
        batch.draw(pixel, center - radius, haloY, 0, 0, edge, 2, 1, 1, 45);
        batch.draw(pixel, center, haloY - radius, 0, 0, edge, 2, 1, 1, 45);
        batch.draw(pixel, center - radius, haloY, 0, 0, edge, 2, 1, 1, -45);
        batch.draw(pixel, center, haloY + radius, 0, 0, edge, 2, 1, 1, -45);
        batch.draw(pixel, center - 163, base - 11, 326, 2);
        batch.setColor(trim.r, trim.g, trim.b, (.25f + .5f * progress) * parentAlpha);
        batch.draw(pixel, center - 89, base - 15, 178, 3);
        batch.setColor(1f, 1f, 1f, (.34f + .66f * progress) * parentAlpha);
        if (sprite != null) {
            float boxWidth = getWidth() - 28f;
            var box = ArtLayout.fit(sprite, center - boxWidth / 2f + 23 * (1f - progress),
                    base + idle - 13 * (1f - progress), boxWidth, height, fitted);
            batch.draw(sprite, box.x, box.y, box.width, box.height);
        }
        batch.setPackedColor(previous);
    }

    private TextureRegion animatedFrame(String id) {
        if (reveal < REVEAL_SECONDS) {
            return game.characterArt().cinematicFrame(id + "/seleccion", reveal / REVEAL_SECONDS);
        }
        float cycle = time % 16f;
        String pose = character.hasCat() ? "gafas" : "cruzar-brazos";
        if (cycle >= 13f) {
            return game.characterArt().frame(id + "/" + pose, cycle - 13f, .25f, false);
        }
        return game.characterArt().idle(character, time);
    }
}
