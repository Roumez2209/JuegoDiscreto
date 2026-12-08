package com.graphsyndicate.core.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.audio.AudioManager.Cue;
import com.graphsyndicate.core.character.CharacterDefinition;
import com.graphsyndicate.core.ui.theme.Styles;

/** Portrait and foil border for a selectable card. */
public final class CharacterSelectionCard extends Group {
    public static final float WIDTH = 247f;
    public static final float HEIGHT = 248f;

    private final GraphSyndicateGame game;
    private final TextureRegion portrait;
    private final Label name;
    private final TextureRegion pixel;
    private final Color primary;
    private final Color trim;
    private final TextureRegion frame;
    private boolean hovered;
    private boolean selected;
    private float lift;

    public CharacterSelectionCard(GraphSyndicateGame game, CharacterDefinition character, Runnable choose) {
        this.game = game;
        portrait = game.characterArt().portrait(character);
        pixel = game.skin().getRegion(Styles.WHITE);
        primary = Color.valueOf(character.primary());
        trim = Color.valueOf(character.trim());
        frame = game.characterArt().region("marco/" + character.id());
        setSize(WIDTH, HEIGHT);
        setName(character.name());
        name = UiText.body(character.name(), game.skin());
        name.setAlignment(Align.center);
        name.setBounds(0, 10, WIDTH, 33);
        addActor(name);
        addListener(new ClickListener() {
            @Override
            public void enter(InputEvent event, float x, float y, int pointer, Actor from) {
                if (pointer == -1 && (from == null || !from.isDescendantOf(CharacterSelectionCard.this))) {
                    hovered = true;
                    game.audio().play(Cue.HOVER);
                }
            }

            @Override
            public void exit(InputEvent event, float x, float y, int pointer, Actor to) {
                if (pointer == -1 && (to == null || !to.isDescendantOf(CharacterSelectionCard.this))) {
                    hovered = false;
                }
            }

            @Override
            public void clicked(InputEvent event, float x, float y) {
                choose.run();
            }
        });
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    @Override
    public void act(float delta) {
        // Move the artwork within the fixed hit target.
        float target = hovered && game.ambientMotion() ? 7f : 0f;
        lift += (target - lift) * Math.min(1f, delta * 16f);
        name.setY(10f + lift);
        super.act(delta);
    }

    @Override
    public void draw(Batch batch, float alpha) {
        float previous = batch.getPackedColor();
        float x = getX();
        float y = getY() + lift;
        batch.setColor(0f, 0f, 0f, .55f * alpha);
        batch.draw(pixel, x + 5, y - 7, WIDTH, HEIGHT);
        batch.setColor(trim.r, trim.g, trim.b, (selected ? 1f : hovered ? .88f : .48f) * alpha);
        batch.draw(pixel, x, y, WIDTH, HEIGHT);
        batch.setColor(.07f, .055f, .11f, alpha);
        batch.draw(pixel, x + 3, y + 3, WIDTH - 6, HEIGHT - 6);
        batch.setColor(primary.r, primary.g, primary.b, (hovered || selected ? .46f : .23f) * alpha);
        batch.draw(pixel, x + 7, y + 34, WIDTH - 14, HEIGHT - 41);
        batch.setColor(1, 1, 1, alpha);
        if (portrait != null) {
            float height = HEIGHT - 59;
            float width = height * portrait.getRegionWidth() / portrait.getRegionHeight();
            batch.draw(portrait, x + (WIDTH - width) * .5f, y + 45, width, height);
        }
        if (frame != null) {
            batch.setColor(1f, 1f, 1f, (selected || hovered ? 1f : .65f) * alpha);
            batch.draw(frame, x - 6, y - 6, WIDTH + 12, HEIGHT + 12);
            batch.setColor(.05f, .04f, .08f, .92f * alpha);
            batch.draw(pixel, x + 24, y + 12, WIDTH - 48, 27);
        }
        batch.setPackedColor(previous);
        super.draw(batch, alpha);
    }
}
