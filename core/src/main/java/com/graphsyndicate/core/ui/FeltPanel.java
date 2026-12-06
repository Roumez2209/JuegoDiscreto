package com.graphsyndicate.core.ui;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.graphsyndicate.core.ui.theme.Styles;
import com.graphsyndicate.core.ui.theme.Theme;

/** Table surface with repeating felt and a mirrored set of atlas corner ornaments. */
public final class FeltPanel extends Panel {

    public FeltPanel(Skin skin) {
        this(skin, false);
    }

    public FeltPanel(Skin skin, boolean showChips) {
        super(skin);
        Drawable felt = skin.getDrawable(Styles.FELT);
        TextureRegion corner = skin.getRegion("corner");
        TextureRegion pixel = skin.getRegion(Styles.WHITE);
        TextureRegion chips = skin.getRegion("chip-stack");
        setBackground(new BaseDrawable() {
            @Override
            public void draw(Batch batch, float x, float y, float width, float height) {
                float previous = batch.getPackedColor();
                float alpha = batch.getColor().a;
                batch.setColor(Theme.GOLD_DARK.r, Theme.GOLD_DARK.g, Theme.GOLD_DARK.b, alpha);
                batch.draw(pixel, x, y, width, height);
                batch.setColor(1, 1, 1, alpha);
                felt.draw(batch, x + 3, y + 3, width - 6, height - 6);
                if (showChips) {
                    batch.setColor(0.78f, 0.75f, 0.70f, alpha);
                    batch.draw(chips, x + width - 144f, y + 34f, 96f, 96f);
                    batch.setColor(1f, 1f, 1f, alpha);
                }
                float size = 58f;
                batch.draw(corner, x, y + height - size, size, size);
                batch.draw(corner, x + width, y + height - size, -size, size);
                batch.draw(corner, x, y + size, size, -size);
                batch.draw(corner, x + width, y + size, -size, -size);
                batch.setPackedColor(previous);
            }
        });
        pad(Theme.PAD_M);
    }
}
