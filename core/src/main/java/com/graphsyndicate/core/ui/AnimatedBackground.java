package com.graphsyndicate.core.ui;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.audio.AvSettings.Level;
import com.graphsyndicate.core.ui.theme.Styles;
import com.graphsyndicate.core.ui.theme.Theme;

/** Shared environmental layer. Its motion is driven by elapsed presentation time. */
public final class AnimatedBackground extends Widget {

    private final GraphSyndicateGame game;
    private final TextureRegion scene;
    private final TextureRegion pixel;
    private float time;

    public AnimatedBackground(GraphSyndicateGame game, Skin skin, boolean salon) {
        this.game = game;
        scene = salon ? skin.getRegion("salon") : null;
        pixel = skin.getRegion(Styles.WHITE);
        setFillParent(true);
        setTouchable(Touchable.disabled);
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        if (game.ambientMotion()) {
            time += delta;
        }
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        validate();
        float previous = batch.getPackedColor();
        float width = getWidth();
        float height = getHeight();
        if (scene != null) {
            float travel = 16f;
            float scale = Math.max((width + 2 * travel) / scene.getRegionWidth(),
                    (height + 2 * travel) / scene.getRegionHeight());
            float sceneWidth = scene.getRegionWidth() * scale;
            float sceneHeight = scene.getRegionHeight() * scale;
            float light = 0.94f + 0.06f * MathUtils.sin(time * 0.82f);
            batch.setColor(light, light, 0.96f, parentAlpha);
            batch.draw(scene, -travel + travel * MathUtils.sin(time * 0.23f),
                    (height - sceneHeight) / 2 + travel * MathUtils.sin(time * 0.16f),
                    sceneWidth, sceneHeight);
        }
        game.effects().draw(batch, pixel, width, height, time, false);
        int count = game.ambientMotion() ? Math.round(48 * game.settings().get(Level.PARTICLES)) : 0;
        for (int i = 0; i < count; i++) {
            float phase = i * 1.67f;
            float x = (i * 191f % 997f) * width / 997f;
            float y = ((i * 83f + time * (5f + i % 4)) % height);
            float opacity = (scene == null ? 0.14f : 0.34f) * (0.55f + 0.45f * MathUtils.sin(time + phase));
            float size = 2f + i % 3;
            var tint = switch (i % 4) {
                case 0 -> Theme.BLUE_LIGHT;
                case 1 -> Theme.SUCCESS;
                case 2 -> Theme.RED_HOVER;
                default -> Theme.EMBER;
            };
            batch.setColor(tint.r, tint.g, tint.b, opacity * parentAlpha);
            batch.draw(pixel, Math.round(x + 15f * MathUtils.sin(time * 0.45f + phase)), Math.round(y), size, size);
        }
        batch.setPackedColor(previous);
    }
}
