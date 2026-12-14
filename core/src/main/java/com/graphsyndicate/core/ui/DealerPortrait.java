package com.graphsyndicate.core.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.ui.theme.Styles;
import com.graphsyndicate.domain.table.TableType;
import java.util.Locale;

/** Public gestures use a separate hand sprite; the portrait keeps its original proportions. */
public final class DealerPortrait extends Widget {
    private final GraphSyndicateGame game;
    private final TextureRegion portrait;
    private final TextureRegion hand;
    private final TextureRegion light;
    private final TableType table;
    private final Color hue;
    private final Rectangle bounds = new Rectangle();
    private float time;
    private float gesture;

    public DealerPortrait(GraphSyndicateGame game, TableType table) {
        this.game = game;
        this.table = table;
        portrait = game.skin().getRegion("dealer-" + table.name().toLowerCase(Locale.ROOT));
        hand = game.skin().getRegion("hand");
        light = game.skin().getRegion(Styles.WHITE);
        hue = Color.valueOf(switch (table) {
            case ORACLE -> "6152a6";
            case POKER -> "76538a";
            case BLACKJACK -> "4e7762";
            case SLOT -> "b3834c";
            case ROULETTE -> "9f6153";
        });
        setTouchable(Touchable.disabled);
    }

    public void gesture() { if (game.ambientMotion()) gesture = 1; }

    @Override public void act(float delta) {
        super.act(delta);
        if (game.ambientMotion()) time += delta;
        gesture = Math.max(0, gesture - delta);
    }

    @Override public void draw(Batch batch, float parentAlpha) {
        float alpha = parentAlpha * getColor().a;
        float packed = batch.getPackedColor();
        float glimmer = .16f + .04f * MathUtils.sin(time * 1.9f);
        batch.setColor(hue.r, hue.g, hue.b, alpha * glimmer);
        batch.draw(light, getX() + getWidth() * .15f, getY() + 2, getWidth() * .7f, 2);
        float y = getY() + (game.ambientMotion() ? MathUtils.sin(time * 1.7f) * 2f : 0);
        batch.setColor(1, 1, 1, alpha);
        drawFit(batch, portrait, getX(), y, getWidth(), getHeight());
        if (gesture > 0 && table != TableType.ORACLE) {
            float reach = MathUtils.sin(gesture * MathUtils.PI);
            batch.setColor(1, 1, 1, alpha * reach);
            drawFit(batch, hand, getX() + getWidth() * (.42f + .08f * reach), getY(),
                    getWidth() * .42f, getHeight() * .35f);
        }
        batch.setPackedColor(packed);
    }

    private void drawFit(Batch batch, TextureRegion region, float x, float y, float width, float height) {
        ArtLayout.fit(region, x, y, width, height, bounds);
        batch.draw(region, bounds.x, bounds.y, bounds.width, bounds.height);
    }

}
