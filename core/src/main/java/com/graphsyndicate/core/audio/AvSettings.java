package com.graphsyndicate.core.audio;

import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.math.MathUtils;

/** In-game preferences shared by the renderer, cutscenes and sound bank. */
public final class AvSettings {

    public enum Level {
        MASTER("Volumen general", .82f), MUSIC("Volumen de música", .30f), EFFECTS("Volumen de efectos", .90f), PARTICLES("Partículas", .75f);

        private final String title;
        private final float initial;

        Level(String title, float initial) {
            this.title = title;
            this.initial = initial;
        }

        public String title() {
            return title;
        }
    }

    public enum Option {
        MUTE_MUSIC("Silenciar música", false), MUTE_EFFECTS("Silenciar efectos", false), SHAKE("Vibración de cámara", true), CRT("Efecto CRT", false),
        REDUCED("Movimiento reducido", false), SKIP("Omitir introducciones", false);

        private final String title;
        private final boolean initial;

        Option(String title, boolean initial) {
            this.title = title;
            this.initial = initial;
        }

        public String title() {
            return title;
        }
    }

    private final Preferences storage;

    public AvSettings(Preferences storage) {
        this.storage = storage;
        if (!storage.contains(Option.REDUCED.name()) && storage.contains("ambient-motion")) {
            set(Option.REDUCED, !storage.getBoolean("ambient-motion", true));
            save();
        }
    }

    public float get(Level level) {
        return storage.getFloat(level.name(), level.initial);
    }

    public boolean get(Option option) {
        return storage.getBoolean(option.name(), option.initial);
    }

    public void set(Level level, float value) {
        storage.putFloat(level.name(), MathUtils.clamp(value, 0f, 1f));
    }

    public void set(Option option, boolean value) {
        storage.putBoolean(option.name(), value);
    }

    public void save() {
        storage.flush();
    }
}
