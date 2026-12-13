package com.graphsyndicate.domain;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.character.CharacterCatalog;
import com.graphsyndicate.core.navigation.ScreenId;
import com.graphsyndicate.core.session.GameApiFactories;
import com.graphsyndicate.core.session.SessionController;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.domain.map.Graph;
import com.graphsyndicate.domain.map.Vertex;

public final class BlackjackCapture extends GraphSyndicateGame {
    private final int width;
    private final int height;
    private SessionController controller;

    private BlackjackCapture(int width, int height) {
        this.width = width;
        this.height = height;
    }
    @Override public SessionController session() { return controller; }

    @Override public void create() {
        super.create();
        controller = new SessionController(new GameSession(new Graph(), GameApiFactories.casinoTables(), () -> Boolean.getBoolean("loss") ? 0L : 1L),
                CharacterCatalog.ALL.getFirst());
        travel(Vertex.ROULETTE);
        controller.enterRound();
        controller.act(controller.roundView().actions().getFirst());
        travel(Vertex.BLACKJACK);
        navigator().goTo(ScreenId.TABLE);
        navigator().applyPending();
    }

    private void travel(Vertex vertex) {
        controller.move(controller.availableMoves().stream().filter(m -> m.destination() == vertex).findFirst().orElseThrow());
    }

    private void settle() {
        for (int i = 0; i < 100; i++) getScreen().render(1f / 60);
    }

    private CasinoButton find(Group group, String text) {
        for (Actor actor : group.getChildren()) {
            if (actor instanceof CasinoButton b && b.getText().toString().equals(text)) return b;
            if (actor instanceof Group child) {
                var b = find(child, text);
                if (b != null) return b;
            }
        }
        return null;
    }

    private void click(String text) {
        var button = find(((Stage) Gdx.input.getInputProcessor()).getRoot(), text);
        if (button == null || !button.isVisible() || button.isDisabled()) throw new AssertionError(text);
        button.fire(new ChangeEvent());
    }

    @Override public void render() {
        settle();
        capture("-mesa");
        var hit = find(((Stage) Gdx.input.getInputProcessor()).getRoot(), "Pedir");
        if (!Boolean.getBoolean("loss")) {
            hit.fire(new ChangeEvent());
            hit.fire(new ChangeEvent());
        }
        if (controller.roundView().finished()) throw new AssertionError("Duplicate hit");
        settle();
        click("Plantarse");
        settle();
        var before = controller.state();
        if (!controller.roundView().finished()) throw new AssertionError("Unfinished hand");
        capture("-resultado");
        var stage = (Stage) Gdx.input.getInputProcessor();
        if (stage.getRoot().findActor("Escenario de personaje y mascota") == null)
            throw new AssertionError("Missing automatic blackjack cinematic");
        click("Volver a las cartas");
        capture("-mesa-final");
        click("Ver resumen");
        click("Volver a las cartas");
        if (!before.equals(controller.state())) throw new AssertionError("Summary changed the balance");
        var repeat = find(stage.getRoot(), "Volver a jugar · 20 fichas");
        if (repeat == null) throw new AssertionError("Missing repeat control");
        if (before.tokens() >= 20) {
            if (repeat.isDisabled()) throw new AssertionError("Funded replay disabled");
            repeat.fire(new ChangeEvent());
            repeat.fire(new ChangeEvent());
            if (controller.state().tokens() != before.tokens() - 20 || !navigator().hasPending())
                throw new AssertionError("Repeat must pay exactly one entry and schedule admission");
        } else {
            if (!repeat.isDisabled()) throw new AssertionError("Unaffordable replay enabled");
            click("Volver al mapa");
            navigator().applyPending();
            if (navigator().current() != ScreenId.MAP) throw new AssertionError("Map navigation failed");
        }
        Gdx.app.exit();
    }

    private void capture(String suffix) {
        // Render at the requested resolution even when the monitor limits the window size.
        var buffer = new com.badlogic.gdx.graphics.glutils.FrameBuffer(Pixmap.Format.RGBA8888, width, height, false);
        buffer.begin();
        getScreen().resize(width, height);
        settle();
        var pixels = Pixmap.createFromFrameBuffer(0, 0, width, height);
        buffer.end();
        buffer.dispose();
        try {
            var png = new PixmapIO.PNG();
            try {
                png.setFlipY(true);
                png.write(Gdx.files.absolute(System.getProperty("capture").replace(".png", suffix + ".png")), pixels);
            } finally { png.dispose(); }
        } catch (java.io.IOException failure) { throw new IllegalStateException(failure); }
        finally { pixels.dispose(); }
    }

    public static void main(String[] args) {
        var config = new Lwjgl3ApplicationConfiguration();
        config.setWindowedMode(Integer.parseInt(args[0]), Integer.parseInt(args[1]));
        config.setInitialVisible(false);
        config.disableAudio(true);
        new Lwjgl3Application(new BlackjackCapture(Integer.parseInt(args[0]), Integer.parseInt(args[1])), config);
    }
}
