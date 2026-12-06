package com.graphsyndicate.core.navigation;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Screen;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Centralized navigation. Each transition creates a fresh screen and disposes the previous one.
 *
 * <p>Requests are deferred until {@link #applyPending()} runs at the start of the next frame. A
 * button listener usually asks for navigation while its own stage is processing input; switching
 * immediately would dispose that stage in the middle of its event loop.</p>
 */
public final class ScreenNavigator {

    private final Game game;
    private final Map<ScreenId, Supplier<? extends Screen>> factories = new EnumMap<>(ScreenId.class);
    private ScreenId pending;
    private ScreenId current;

    public ScreenNavigator(Game game) {
        this.game = Objects.requireNonNull(game, "game");
    }

    public ScreenNavigator register(ScreenId id, Supplier<? extends Screen> factory) {
        factories.put(Objects.requireNonNull(id, "id"), Objects.requireNonNull(factory, "factory"));
        return this;
    }

    /** Requests a transition; it takes effect on the next {@link #applyPending()}. */
    public void goTo(ScreenId id) {
        pending = Objects.requireNonNull(id, "id");
    }

    public boolean hasPending() {
        return pending != null;
    }

    public ScreenId current() {
        return current;
    }

    /** Performs the pending transition, if any. Called by the game before rendering a frame. */
    public void applyPending() {
        if (pending == null) {
            return;
        }
        ScreenId target = pending;
        pending = null;
        Supplier<? extends Screen> factory = factories.get(target);
        if (factory == null) {
            throw new IllegalStateException("No screen registered for " + target);
        }
        Screen previous = game.getScreen();
        game.setScreen(factory.get()); // hides the previous screen and shows the new one
        current = target;
        if (previous != null) {
            previous.dispose();
        }
    }

    /** Hides and disposes the active screen. Used when the application shuts down. */
    public void disposeCurrent() {
        Screen screen = game.getScreen();
        game.setScreen(null);
        if (screen != null) {
            screen.dispose();
        }
        current = null;
        pending = null;
    }
}
