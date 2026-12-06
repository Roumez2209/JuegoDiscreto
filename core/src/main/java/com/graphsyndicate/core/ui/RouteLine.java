package com.graphsyndicate.core.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;

/**
 * Straight segment between two map nodes, drawn with the skin's white pixel (no ShapeRenderer, so it
 * needs no extra GPU resources and batches with the rest of the stage).
 */
public class RouteLine extends Actor {

    private final TextureRegion pixel;

    /**
     * @param inset distance removed from both ends so the line stops at the node borders
     */
    public RouteLine(TextureRegion pixel, Vector2 from, Vector2 to, float inset, float thickness, Color color) {
        this.pixel = pixel;
        Vector2 direction = new Vector2(to).sub(from);
        float length = Math.max(0f, direction.len() - 2f * inset);
        direction.nor();
        Vector2 start = new Vector2(from).mulAdd(direction, inset);
        setBounds(start.x, start.y - thickness / 2f, length, thickness);
        setOrigin(0f, thickness / 2f);
        setRotation(MathUtils.atan2(direction.y, direction.x) * MathUtils.radiansToDegrees);
        setColor(color);
        setTouchable(Touchable.disabled);
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        Color color = getColor();
        Color previous = batch.getColor().cpy();
        batch.setColor(color.r, color.g, color.b, color.a * parentAlpha);
        batch.draw(pixel, getX(), getY(), getOriginX(), getOriginY(), getWidth(), getHeight(),
                getScaleX(), getScaleY(), getRotation());
        batch.setColor(previous);
    }
}
