package com.graphsyndicate.core.ui;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.character.CharacterSessionState;
import com.graphsyndicate.core.ui.theme.Styles;
import com.graphsyndicate.domain.table.TableType;

/** Ambient pose alongside an active table. Round results have their own stage. */
public final class TableCharacterPose extends Widget {
    private final GraphSyndicateGame game;
    private final CharacterSessionState state;
    private TableType table;
    private float time;

    public TableCharacterPose(GraphSyndicateGame game, CharacterSessionState state) {
        this.game = game;
        this.state = state;
        setTouchable(Touchable.disabled);
    }

    public void watch(TableType table) {
        this.table = table;
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        time += delta;
    }

    @Override
    public void draw(Batch batch, float alpha) {
        TextureRegion frame = frame();
        if (frame == null) {
            return;
        }
        float aspect = frame.getRegionWidth() / (float) frame.getRegionHeight();
        float width = Math.min(getWidth(), getHeight() * aspect);
        float height = width / aspect;
        float x = getX() + (getWidth() - width) / 2f;
        float idle = game.ambientMotion() ? com.badlogic.gdx.math.MathUtils.sin(time * 2.1f) * 2f : 0f;
        float y = getY() + (getHeight() - height) / 2f + idle;
        float old = batch.getPackedColor();
        batch.setColor(1f, 1f, 1f, alpha);
        batch.draw(frame, x, y, width, height);
        if (table == TableType.POKER && !state.character().hasCat()) {
            var cards = game.skin().getRegion(Styles.CARD_BACK);
            batch.draw(cards, x + width * .51f, y + height * .48f, width * .13f, width * .18f);
            batch.draw(cards, x + width * .57f, y + height * .49f, width * .13f, width * .18f);
        }
        batch.setPackedColor(old);
    }

    private TextureRegion frame() {
        var character = state.character();
        var art = game.characterArt();
        String id = character.id();
        if (!game.ambientMotion()) {
            return art.region(id + "/cuerpo");
        }
        boolean cat = character.hasCat();
        if (state.inactive() >= 14f) {
            return cat ? art.frame(id + "/portatil", time, .4f, true) : art.region(id + "/bostezo");
        }
        float cycle = time % 12f;
        if (cycle >= 7f && table != null) {
            return switch (table) {
                case ORACLE, POKER -> cat ? art.frame(id + "/portatil", time, .4f, true) : art.region(id + "/pensar");
                case ROULETTE -> cat ? art.region(id + "/fichas")
                        : art.frame(id + "/estirarse", cycle - 7f, .3f, false);
                default -> art.frame(id + "/estirarse", cycle - 7f, .3f, false);
            };
        }
        return art.region(id + "/cuerpo");
    }
}
