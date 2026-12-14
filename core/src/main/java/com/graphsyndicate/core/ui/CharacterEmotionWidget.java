package com.graphsyndicate.core.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.character.CatReaction;
import com.graphsyndicate.core.character.CompanionReaction;
import com.graphsyndicate.core.character.TatoReaction;
import com.graphsyndicate.core.character.CharacterArt;
import com.graphsyndicate.core.character.CharacterEmotion;
import com.graphsyndicate.core.character.CharacterSessionState;
import com.graphsyndicate.core.ui.theme.Styles;
import com.graphsyndicate.core.ui.theme.Theme;
import com.graphsyndicate.core.audio.AvSettings.Level;

import static com.graphsyndicate.core.character.CharacterEmotion.*;

/** Session portrait and optional independent companion, inside a reserved layout slot. */
public final class CharacterEmotionWidget extends Group {
    public enum Mount {
        HUD("67b39b"), BOOTH("ffc486"), SUMMARY("e9c167");

        private final Color light;

        Mount(String light) {
            this.light = Color.valueOf(light);
        }
    }

    private final GraphSyndicateGame game;
    private final CharacterSessionState state;
    private final CatCompanionActor cat;
    private final TatoCompanionActor dog;
    private final Group companionSlot;
    private final Label name;
    private final Label companionName;
    private static final float NAME_BOTTOM_INSET = 9f;
    private static final float NAME_DIVIDER_GAP = 4f;
    private final float nameHeight;
    private final float footerHeight;
    private final Mount mount;
    private final Color trim;
    private final TextureRegion pixel;
    private java.util.function.Function<CharacterEmotion, TextureRegion> scenePortrait = emotion -> null;
    private final Vector2 gaze = new Vector2();
    private final Vector2 pointer = new Vector2();
    private float pulse;
    private CharacterEmotion resting = NEUTRAL;
    private CharacterEmotion active = NEUTRAL;
    private CharacterEmotion previous = NEUTRAL;
    private float timer;
    private float fade = 1f;
    private float clock;

    public CharacterEmotionWidget(GraphSyndicateGame game, CharacterSessionState state, Mount mount) {
        this.game = game;
        this.state = state;
        this.mount = mount;
        trim = state == null ? Theme.GOLD : Color.valueOf(state.character().trim());
        pixel = game.skin().getRegion(Styles.WHITE);
        setTouchable(Touchable.childrenOnly);
        companionSlot = new Group() {
            @Override
            protected void drawChildren(Batch batch, float parentAlpha) {
                batch.flush();
                if (clipBegin(0, 0, getWidth(), getHeight())) {
                    super.drawChildren(batch, parentAlpha);
                    batch.flush();
                    clipEnd();
                }
            }
        };
        companionSlot.setTouchable(Touchable.childrenOnly);
        addActor(companionSlot);
        if (state != null && state.character().hasCat()) {
            cat = new CatCompanionActor(game, state);
            companionSlot.addActor(cat);
        } else {
            cat = null;
        }
        dog = state != null && !state.character().hasCat() ? new TatoCompanionActor(game, state) : null;
        if (dog != null) {
            dog.setVisible(game.characterArt().region("tato/sentado") != null);
            companionSlot.addActor(dog);
        }
        name = UiText.body(state == null ? "" : state.character().name(), game.skin());
        companionName = UiText.small(state == null ? "" : state.character().companionName(), game.skin());
        name.setAlignment(Align.center);
        companionName.setAlignment(Align.center);
        nameHeight = Math.max(lineHeight(name), lineHeight(companionName));
        footerHeight = NAME_BOTTOM_INSET + nameHeight + NAME_DIVIDER_GAP;
        name.setTouchable(Touchable.disabled);
        companionName.setTouchable(Touchable.disabled);
        addActor(name);
        addActor(companionName);
        setName("Medallón emocional");
    }

    /** Permite aplicar retratos de la escena al medallón de esta pantalla. */
    public void useScenePortraits(java.util.function.Function<CharacterEmotion, TextureRegion> portraits) {
        scenePortrait = portraits;
    }

    public void rest(CharacterEmotion emotion) {
        resting = emotion;
    }

    public void finishReaction() {
        timer = 0f;
        change(resting);
        if (cat != null) {
            cat.clearReaction();
        }
        if (dog != null) {
            dog.clearReaction();
        }
    }

    public void signal() {
        if (game.ambientMotion()) {
            pulse = 1f;
        }
    }

    public void react(CharacterEmotion emotion, CompanionReaction companion) {
        signal();
        timer = 1.5f;
        change(emotion);
        if (dog != null) {
            state.wake();
            if (companion instanceof TatoReaction reaction) {
                dog.react(reaction);
            } else if (companion instanceof CatReaction context) {
                dog.react(switch (context) {
                    case TOUCH_CHIP -> TatoReaction.CHIPS;
                    case TOUCH_CARD -> TatoReaction.CARDS;
                    case TRACK_BALL -> TatoReaction.BALL;
                    default -> TatoReaction.WATCH;
                });
            }
        }
        if (cat != null && companion instanceof CatReaction reaction) {
            state.wake();
            cat.react(reaction);
        }
    }

    private void change(CharacterEmotion next) {
        if (next != active) {
            previous = active;
            active = next;
            fade = 0f;
        }
    }

    private static float lineHeight(Label label) {
        var font = label.getStyle().font;
        return Math.max(label.getPrefHeight(), font.getLineHeight() + Math.abs(font.getDescent()));
    }

    @Override
    protected void sizeChanged() {
        float portrait = portraitSize();
        float available = Math.max(0f, getWidth() - portrait - 22f);
        float height = Math.max(0f, getHeight() - footerHeight - 7f);
        companionSlot.setBounds(portrait + 16f, footerHeight + 2f, available, height);
        float pet = Math.min(available, Math.max(0f, height - 12f));
        float petX = (available - pet) / 2f;
        if (cat != null) {
            cat.setBounds(petX, 1, pet, pet);
        }
        if (dog != null) {
            dog.setBounds(petX, 1, pet, pet);
        }
        float nameWidth = Math.min(portrait + 12, Math.max(portrait, name.getPrefWidth()));
        name.setBounds(8 + (portrait - nameWidth) / 2, NAME_BOTTOM_INSET, nameWidth, nameHeight);
        companionName.setBounds(companionSlot.getX(), NAME_BOTTOM_INSET, available, nameHeight);
    }

    private float portraitSize() {
        return Math.max(0f, Math.min(getHeight() - footerHeight - 10f, getWidth() * .59f));
    }

    @Override
    public void act(float delta) {
        if (state == null) {
            return;
        }
        clock += delta;
        pulse = Math.max(0f, pulse - delta * 1.8f);
        getColor().a = game.ambientMotion() ? Math.min(1f, .5f + clock * 1.8f) : 1f;
        if (game.ambientMotion() && getStage() != null && portraitSize() > 0f) {
            pointer.set(Gdx.input.getX(), Gdx.input.getY());
            screenToLocalCoordinates(pointer);
            float radius = portraitSize();
            pointer.sub(radius * .5f + 8f, radius * .5f + footerHeight);
            float range = 1f - MathUtils.clamp(pointer.len() / (radius * 4), 0f, 1f);
            pointer.limit(1f).scl(range);
            gaze.lerp(pointer, Math.min(1f, delta * 6f));
        } else {
            gaze.setZero();
        }
        fade = Math.min(1f, fade + delta * 7f);
        timer -= delta;
        CompanionReaction idle = state.advance(delta);
        if (cat != null && idle instanceof CatReaction reaction) {
            cat.react(reaction);
        }
        if (dog != null && idle instanceof TatoReaction reaction) {
            dog.react(reaction);
        }
        if (timer <= 0f) {
            change(state.inactive() >= 14f ? (cat == null ? BORED : FOCUSED) : resting);
        }
        super.act(delta);
    }

    @Override
    public void draw(Batch batch, float alpha) {
        if (state == null) {
            return;
        }
        float color = batch.getPackedColor();
        float parentAlpha = alpha;
        alpha *= getColor().a;
        float size = portraitSize();
        float x = getX() + 8;
        float y = getY() + footerHeight + 4;
        if (size <= 0f) {
            return;
        }
        boolean motion = game.ambientMotion();
        float kick = motion ? pulse : 0f;
        float scale = motion ? 1f + MathUtils.sin(clock * 2.4f) * .026f + kick * .05f : 1f;
        float face = size * .77f * scale;
        String id = state.character().id();
        drawMount(batch, color, alpha, x, y, size, kick);
        if (motion && fade < 1f) {
            drawFace(batch, id, previous, x, y, size, face, alpha * (1f - fade));
        }
        CharacterEmotion emotion = motion && timer <= 0f && CharacterArt.isBlinking(clock) ? BLINK : active;
        drawFace(batch, id, emotion, x, y, size, face, motion ? alpha * fade : alpha);
        TextureRegion frame = game.characterArt().region("medallon/" + id);
        if (frame != null) {
            Color light = mount.light;
            batch.setColor(.68f + light.r * .27f + kick * .05f,
                    .66f + light.g * .28f + kick * .06f, .65f + light.b * .31f + kick * .04f, alpha);
            batch.draw(frame, x, y, size, size);
            if (motion) {
                drawReflection(batch, x, y, size, alpha, kick);
            }
        }
        batch.setPackedColor(color);
        super.draw(batch, parentAlpha);
    }

    private void drawMount(Batch batch, float color, float alpha, float x, float y, float size, float kick) {
        float left = getX();
        float bottom = getY() + 1;
        float width = getWidth();
        batch.setColor(.53f, .58f, .55f, alpha);
        game.skin().getDrawable(Styles.PANEL_DARK).draw(batch, left, bottom, width, getHeight() - 2);
        batch.setColor(.045f, .04f, .053f, .84f * alpha);
        game.effects().drawInCircle(batch, pixel, x, y, size,
                x + size / 2f, y + size / 2f, size * .425f);
        Color light = mount.light;
        batch.setColor(light.r, light.g, light.b, alpha * (.48f + kick * .38f));
        batch.draw(pixel, left + 9, bottom + 3, width - 18, 2);
        batch.setColor(.035f, .035f, .045f, .85f * alpha);
        batch.draw(pixel, left + size + 12, bottom + footerHeight - 6, width - size - 20, 7);
        batch.setColor(light.r, light.g, light.b, .56f * alpha);
        batch.draw(pixel, left + 10, bottom + footerHeight, width - 20, 1);
        batch.setPackedColor(color);
    }

    private void drawReflection(Batch batch, float x, float y, float size, float alpha, float kick) {
        float intensity = game.settings().get(Level.PARTICLES);
        float sweep = clock * .72f + 1.9f;
        float radius = size * .44f;
        for (int i = 0; i < 3; i++) {
            float angle = sweep - i * .13f;
            float sparkX = x + size / 2 + radius * MathUtils.cos(angle);
            float sparkY = y + size / 2 + radius * MathUtils.sin(angle);
            batch.setColor(trim.r, trim.g, trim.b, alpha * intensity * (.36f + kick * .45f) / (1 + i));
            batch.draw(pixel, sparkX, sparkY, 3 + kick * 2, 2);
        }
        if (kick > 0f && intensity > 0f) {
            TextureRegion spark = game.characterArt().region("particulas/destello-blanco");
            if (spark != null) {
                for (int i = 0; i < 4; i++) {
                    float angle = .62f + 1.44f * i;
                    float distance = size * (.44f + .075f * (1f - kick));
                    batch.setColor(trim.r, trim.g, trim.b, alpha * intensity * kick);
                    batch.draw(spark, x + size / 2 + distance * MathUtils.cos(angle) - 5,
                            y + size / 2 + distance * MathUtils.sin(angle) - 5, 10, 10);
                }
            }
        }
    }

    private void drawFace(Batch batch, String id, CharacterEmotion emotion,
                          float x, float y, float size, float face, float alpha) {
        TextureRegion region = scenePortrait.apply(emotion);
        if (region == null) region = game.characterArt().region(id + "/emocion/" + emotion.region());
        if (region == null) {
            region = game.skin().getRegion(Styles.CHIP);
        }
        Color light = mount.light;
        batch.setColor(.83f + light.r * .16f, .83f + light.g * .16f, .83f + light.b * .16f, alpha);
        float inset = (size - face) / 2;
        game.effects().drawInCircle(batch, region, x + inset + gaze.x * 1.3f,
                y + inset + gaze.y + size * .018f, face, x + size / 2f,
                y + size / 2f, size * .404f);
    }
}
