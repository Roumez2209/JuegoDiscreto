package com.graphsyndicate.core.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;

import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.graphsyndicate.core.character.CharacterSessionState;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.ScreenUtils;
import com.graphsyndicate.core.ui.DesignStage;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.audio.AvSettings.Option;
import com.graphsyndicate.core.navigation.ScreenId;
import com.graphsyndicate.core.ui.AnimatedBackground;
import com.graphsyndicate.core.ui.ConfirmDialog;
import com.graphsyndicate.core.ui.ScreenTransition;
import com.graphsyndicate.core.ui.theme.Styles;
import com.graphsyndicate.core.ui.theme.Theme;

/**
 * Base class for every screen: one {@link DesignStage} over the Full HD world, the felt background, a root table and input handling.
 *
 * <p>Resource ownership: the screen owns its stage (and whatever a subclass releases in
 * {@link #disposeOwnedResources()}). The stage is built on the game's shared batch, so
 * {@link Stage#dispose()} does not dispose that batch. The skin is shared too and is never disposed
 * here.</p>
 */
public abstract class BaseScreen implements Screen {

    protected final GraphSyndicateGame game;
    protected final Skin skin;
    protected final DesignStage stage;
    protected final Table root;
    protected final AnimatedBackground background;
    private final Widget crt;
    private float shake;

    protected BaseScreen(GraphSyndicateGame game) {
        this(game, false);
    }

    protected BaseScreen(GraphSyndicateGame game, boolean salon) {
        this.game = game;
        this.skin = game.skin();
        this.stage = new DesignStage(game.batch());

        background = new AnimatedBackground(game, skin, salon);
        if (game.hasSession()) {
            var identity = game.characterTheme();
            background.frontPalette(identity.ambient(), identity.trim());
        }
        stage.addActor(background);

        root = new Table();
        root.setFillParent(true);
        root.pad(Theme.PAD_L).top();
        stage.addActor(root);
        crt = new Widget() {
            @Override
            public void draw(Batch batch, float parentAlpha) {
                if (game.settings().get(Option.CRT)) {
                    validate();
                    game.effects().draw(batch, skin.getRegion(Styles.WHITE), getWidth(), getHeight(), 0, true);
                }
            }
        };
        crt.setFillParent(true);
        crt.setTouchable(Touchable.disabled);
        stage.addActor(crt);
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
        stage.getViewport().apply(true);
        if (shake > 0f) {
            shake = Math.max(0f, shake - delta);
            stage.getCamera().position.x += (float) Math.sin(180 * shake) * 22f * shake;
            stage.getCamera().update();
        }
        stage.act(Math.min(delta, 1f / 30f));
        crt.toFront();
        stage.draw();
    }

    protected final void trackCharacterActivity(CharacterSessionState presentation) {
        if (presentation == null) {
            return;
        }
        stage.addCaptureListener(new InputListener() {
            @Override
            public boolean mouseMoved(InputEvent event, float x, float y) {
                presentation.activity();
                return false;
            }

            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                presentation.activity();
                return false;
            }

            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                presentation.activity();
                return false;
            }

            @Override
            public boolean scrolled(InputEvent event, float x, float y, float amountX, float amountY) {
                presentation.activity();
                return false;
            }
        });
    }

    protected final void shakeCamera() {
        if (game.ambientMotion() && game.settings().get(Option.SHAKE)) {
            shake = .19f;
        }
    }

    @Override
    public void resize(int width, int height) {
        stage.resize(width, height);
        layout(width * 9L < height * 14L);
    }

    /** Taller windows can devote extra room to portraits and keep the playing area intact. */
    protected void layout(boolean tall) {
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
