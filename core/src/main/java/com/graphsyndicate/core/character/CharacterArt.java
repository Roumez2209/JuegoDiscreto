package com.graphsyndicate.core.character;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.Array;

import java.util.HashMap;
import java.util.Map;

/** Shared character and scene art, loaded from the game assets. */
public final class CharacterArt implements Disposable {
    private static final String PACKAGED_ATLAS = "casino/characters/atlas/personajes.atlas";
    private final TextureAtlas atlas;
    private final TextureAtlas nativeAtlas;
    private final Map<String, Animation<TextureRegion>> clips = new HashMap<>();

    public CharacterArt() {
        String configured = System.getProperty("graphsyndicate.characterAtlas");
        FileHandle file = configured == null ? Gdx.files.internal(PACKAGED_ATLAS) : Gdx.files.absolute(configured);
        atlas = file.exists() ? new TextureAtlas(file) : null;
        FileHandle supplement = file.sibling("nativo.atlas");
        nativeAtlas = supplement.exists() ? new TextureAtlas(supplement) : null;
        if (atlas == null) {
            Gdx.app.log("Personajes", "Atlas de personajes ausente. Ruta esperada: " + file.path());
        }
    }

    public boolean available() {
        return atlas != null;
    }

    public TextureRegion region(String name) {
        TextureRegion region = nativeAtlas == null ? null : nativeAtlas.findRegion(name);
        return region != null ? region : atlas == null ? null : atlas.findRegion(name);
    }

    public TextureRegion frame(String clip, float time, float secondsPerFrame, boolean loop) {
        if (atlas == null && nativeAtlas == null) {
            return null;
        }
        Animation<TextureRegion> animation = clips.computeIfAbsent(clip, name -> {
            var frames = nativeAtlas == null ? null : nativeAtlas.findRegions(name);
            if (frames == null || frames.isEmpty()) {
                frames = atlas == null ? new Array<>() : atlas.findRegions(name);
            }
            return frames.isEmpty() ? null : new Animation<>(1f, frames, Animation.PlayMode.NORMAL);
        });
        return animation == null ? null : animation.getKeyFrame(time / secondsPerFrame, loop);
    }

    public TextureRegion cinematicFrame(String clip, float progress) {
        // Load through the same cache and distribute all frames along the prescribed duration.
        frame(clip, 0, 1f, false);
        Animation<TextureRegion> animation = clips.get(clip);
        if (animation == null) {
            return null;
        }
        return animation.getKeyFrame(progress * animation.getAnimationDuration(), false);
    }

    public static boolean isBlinking(float elapsed) {
        return elapsed % 5.2f >= 5.08f;
    }

    public TextureRegion idle(CharacterDefinition character, float elapsed) {
        // Native standing art keeps the face legible while the actor animates its breathing.
        if (nativeAtlas != null) {
            TextureRegion standing = nativeAtlas.findRegion(character.id() + "/cuerpo");
            if (standing != null) {
                return standing;
            }
        }
        // Frame 2 is a blink. Alternate the two open-eyed poses between blinks.
        int index = isBlinking(elapsed) ? 2 : (int) (elapsed / .48f) % 2;
        return frame(character.id() + "/idle", index, 1f, false);
    }

    public TextureRegion portrait(CharacterDefinition character) {
        TextureRegion portrait = nativeAtlas == null ? null : nativeAtlas.findRegion(character.id() + "/emocion/neutral");
        return portrait != null ? portrait : region(character.id() + "/retrato");
    }

    @Override
    public void dispose() {
        if (atlas != null) {
            atlas.dispose();
        }
        if (nativeAtlas != null) {
            nativeAtlas.dispose();
        }
        clips.clear();
    }
}
