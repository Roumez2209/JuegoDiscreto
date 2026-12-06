package com.graphsyndicate.core;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.graphsyndicate.core.navigation.ScreenId;
import com.graphsyndicate.core.navigation.ScreenNavigator;
import com.graphsyndicate.core.screens.BaseScreen;
import com.graphsyndicate.core.screens.MainMenuScreen;
import com.graphsyndicate.core.screens.MapScreen;
import com.graphsyndicate.core.screens.ResultScreen;
import com.graphsyndicate.core.screens.table.GenericRoundRenderer;
import com.graphsyndicate.core.screens.table.RoundRenderers;
import com.graphsyndicate.core.screens.table.TableScreen;
import com.graphsyndicate.core.session.GameApiFactories;
import com.graphsyndicate.core.session.SessionController;
import com.graphsyndicate.core.ui.ScreenTransition;
import com.graphsyndicate.core.ui.theme.SkinFactory;
import com.graphsyndicate.domain.GameApi;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Application entry point shared by all platforms.
 *
 * <p>Owns the resources shared by every screen (the {@link SpriteBatch} and the {@link Skin}), the
 * {@link ScreenNavigator} and the current game's {@link SessionController}. Screens borrow the shared
 * resources and must not dispose them; they are released once in {@link #dispose()}.</p>
 */
public class GraphSyndicateGame extends Game {

    private final Supplier<GameApi> sessionFactory;
    private final RoundRenderers roundRenderers;

    private SpriteBatch batch;
    private Skin skin;
    private ScreenNavigator navigator;
    private SessionController session;
    private String pendingNotice;
    private Preferences preferences;
    private float coverRemaining;

    /** Uses the S1-06 demo tables. */
    public GraphSyndicateGame() {
        this(GameApiFactories.demo());
    }

    /** @param sessionFactory creates one new {@link GameApi} for each game started from the menu */
    public GraphSyndicateGame(Supplier<GameApi> sessionFactory) {
        this.sessionFactory = Objects.requireNonNull(sessionFactory, "sessionFactory");
        this.roundRenderers = new RoundRenderers(new GenericRoundRenderer());
    }

    @Override
    public void create() {
        preferences = Gdx.app.getPreferences("graph-syndicate");
        batch = new SpriteBatch();
        skin = SkinFactory.create();
        navigator = new ScreenNavigator(this)
                .register(ScreenId.MAIN_MENU, () -> new MainMenuScreen(this))
                .register(ScreenId.MAP, () -> new MapScreen(this))
                .register(ScreenId.TABLE, () -> new TableScreen(this))
                .register(ScreenId.RESULT, () -> new ResultScreen(this));
        navigator.goTo(ScreenId.MAIN_MENU);
        navigator.applyPending();
    }

    @Override
    public void render() {
        if (navigator.hasPending() && ambientMotion() && getScreen() instanceof BaseScreen previous) {
            if (coverRemaining == 0f) {
                coverRemaining = ScreenTransition.COVER_SECONDS;
                previous.coverForNavigation();
            }
            super.render();
            coverRemaining = Math.max(0f, coverRemaining - Math.min(Gdx.graphics.getDeltaTime(), 1f / 30f));
            if (coverRemaining == 0f) {
                navigator.applyPending();
            }
            return;
        }
        navigator.applyPending();
        super.render();
    }

    @Override
    public void dispose() {
        if (navigator != null) {
            navigator.disposeCurrent();
        }
        if (skin != null) {
            skin.dispose();
        }
        if (batch != null) {
            batch.dispose();
        }
    }

    // Game lifecycle.

    /** Discards any current game, creates a new session and opens the map. */
    public void startNewGame() {
        session = new SessionController(sessionFactory.get());
        pendingNotice = null;
        navigator.goTo(ScreenId.MAP);
    }

    /**
     * Discards the current session and returns to the main menu. It does not report a defeat to the
     * domain: S1-06 has no such operation, and abandoning is a UI decision.
     */
    public void abandonSession() {
        session = null;
        pendingNotice = null;
        navigator.goTo(ScreenId.MAIN_MENU);
    }

    public boolean hasSession() {
        return session != null;
    }

    public boolean ambientMotion() {
        return preferences.getBoolean("ambient-motion", true);
    }

    public void setAmbientMotion(boolean enabled) {
        preferences.putBoolean("ambient-motion", enabled).flush();
    }

    // Shared services for screens.

    /** The current game's controller, or null when no game is running. */
    public SessionController session() {
        return session;
    }

    public SpriteBatch batch() {
        return batch;
    }

    public Skin skin() {
        return skin;
    }

    public ScreenNavigator navigator() {
        return navigator;
    }

    public RoundRenderers roundRenderers() {
        return roundRenderers;
    }

    /** Leaves a message for the next screen (for example, a table error shown on the map). */
    public void postNotice(String message) {
        pendingNotice = message;
    }

    /** Returns and clears the pending message, or null. */
    public String consumeNotice() {
        String notice = pendingNotice;
        pendingNotice = null;
        return notice;
    }
}
