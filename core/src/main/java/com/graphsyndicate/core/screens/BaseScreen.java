package com.graphsyndicate.core.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.navigation.ScreenId;
import com.graphsyndicate.core.ui.AnimatedBackground;
import com.graphsyndicate.core.ui.ConfirmDialog;
import com.graphsyndicate.core.ui.ScreenTransition;
import com.graphsyndicate.core.ui.theme.Styles;
import com.graphsyndicate.core.ui.theme.Theme;

/**
 * Base class for every screen: one {@link Stage} with an {@link ExtendViewport} over the virtual
 * resolution, the felt background, a root table and input handling.
 *
 * <p>Resource ownership: the screen owns its stage (and whatever a subclass releases in
 * {@link #disposeOwnedResources()}). The stage is built on the game's shared batch, so
 * {@link Stage#dispose()} does not dispose that batch. The skin is shared too and is never disposed
 * here.</p>
 */
public abstract class BaseScreen implements Screen {

    protected final GraphSyndicateGame game;
    protected final Skin skin;
    protected final Stage stage;
    protected final Table root;

    protected BaseScreen(GraphSyndicateGame game) {
        this(game, false);
    }

    protected BaseScreen(GraphSyndicateGame game, boolean salon) {
        this.game = game;
        this.skin = game.skin();
        this.stage = new Stage(new ExtendViewport(Theme.VIRTUAL_WIDTH, Theme.VIRTUAL_HEIGHT), game.batch());

        stage.addActor(new AnimatedBackground(game, skin, salon));

        root = new Table();
        root.setFillParent(true);
        root.pad(Theme.PAD_L).top();
        stage.addActor(root);
    }

    @Override
    public final void show() {
        Gdx.input.setInputProcessor(stage);
        onShow();
        if (game.ambientMotion()) {
            root.moveBy(0f, -10f);
            root.addAction(Actions.moveBy(0f, 10f, 0.26f, Interpolation.pow2Out));
            stage.addActor(new ScreenTransition(skin.getRegion(Styles.WHITE), false));
        }
    }

    public final void coverForNavigation() {
        stage.cancelTouchFocus();
        if (Gdx.input.getInputProcessor() == stage) {
            Gdx.input.setInputProcessor(null);
        }
        stage.addActor(new ScreenTransition(skin.getRegion(Styles.WHITE), true));
    }

    /** Called each time the screen becomes active. Query the session here, not in render(). */
    protected void onShow() {
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(Theme.BACKGROUND);
        stage.getViewport().apply();
        stage.act(Math.min(delta, 1f / 30f));
        stage.draw();
    }

    @Override
    public void resize(int width, int height) {
        stage.getViewport().update(width, height, true);
    }

    @Override
    public void pause() {
    }

    @Override
    public void resume() {
    }

    @Override
    public void hide() {
        if (Gdx.input.getInputProcessor() == stage) {
            Gdx.input.setInputProcessor(null);
        }
    }

    @Override
    public final void dispose() {
        disposeOwnedResources();
        stage.dispose();
    }

    /** Override to release resources created by this screen. Never dispose the shared batch or skin. */
    protected void disposeOwnedResources() {
    }

    protected void goTo(ScreenId id) {
        game.navigator().goTo(id);
    }

    /** Asks for confirmation and, if accepted, discards the session and returns to the menu. */
    protected void confirmAbandon() {
        new ConfirmDialog(
                "Abandonar partida",
                "Se descartará la partida actual y volverás al menú principal. "
                        + "No se registra como derrota: la sesión simplemente se cierra.",
                "Abandonar",
                "Seguir jugando",
                skin,
                game::abandonSession
        ).show(stage);
    }
}
