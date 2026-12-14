package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.audio.AvSettings.Level;
import com.graphsyndicate.core.screens.table.OraclePerformance.Beat;
import com.graphsyndicate.core.ui.Panel;
import com.graphsyndicate.core.ui.theme.Styles;

import java.util.function.Supplier;

/** Fondo por capas. Los destellos y el humo quedan detrás de todos los controles. */
final class OracleChamber extends Panel {
    private final GraphSyndicateGame game;
    private final Supplier<Beat> currentBeat;
    private float time;
    private float dim;
    private float bloom;

    OracleChamber(GraphSyndicateGame game, Skin skin, Supplier<Beat> currentBeat) {
        super(skin);
        this.game = game;
        this.currentBeat = currentBeat;
        var art = new OracleArtwork(skin);
        var room = art.image("camara-oraculo");
        var flame = new TextureRegion(art.texture("efecto-llama"));
        var smoke = new TextureRegion(art.texture("efecto-humo"));
        var flare = new TextureRegion(art.texture("efecto-destello"));
        var pixel = skin.getRegion(Styles.WHITE);
        setBackground(new BaseDrawable() {
            @Override public void draw(Batch batch, float x, float y, float width, float height) {
                float packed = batch.getPackedColor();
                float alpha = batch.getColor().a;
                room.draw(batch, x, y, width, height);
                float fx = x + width * .905f;
                float fy = y + height * .622f;
                float size = height * (.061f + .012f * MathUtils.sin(time * 12f));
                batch.setColor(1, .88f, .59f, alpha * (.65f - dim));
                batch.draw(flame, fx - size * .5f, fy - size * .22f, size, size);
                if (game.ambientMotion()) {
                    float strength = game.settings().get(Level.PARTICLES);
                    batch.setColor(.73f, .61f, .86f, alpha * strength * (.14f + dim * .34f));
                    float drift = MathUtils.sin(time * .52f) * width * .025f;
                    batch.draw(smoke, x + width * .69f + drift, y + height * .42f, width * .31f, height * .43f);
                }
                batch.setColor(.08f, .035f, .13f, alpha * dim);
                batch.draw(pixel, x, y, width, height);
                if (bloom > .01f) {
                    batch.setColor(1, .76f, .41f, alpha * bloom);
                    batch.draw(flare, x + width * .70f, y + height * .44f, width * .29f, height * .48f);
                }
                batch.setPackedColor(packed);
            }
        });
    }

    @Override public void act(float delta) {
        super.act(delta);
        boolean animated = game.ambientMotion();
        if (animated) time += delta;
        Beat beat = currentBeat.get();
        float darkness = switch (beat) {
            case SURPRISE -> .34f;
            case LOSS -> .52f;
            case WARN, DISAPPOINT -> .16f;
            default -> 0f;
        };
        dim = animated ? MathUtils.lerp(dim, darkness, Math.min(1f, 6f * delta)) : darkness;
        float glow = beat == Beat.WIN ? .60f : 0f;
        bloom = animated ? MathUtils.lerp(bloom, glow, Math.min(1f, 5f * delta)) : glow;
    }
}
