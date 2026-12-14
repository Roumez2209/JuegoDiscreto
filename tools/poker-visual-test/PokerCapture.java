package com.graphsyndicate.domain;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent;
import com.graphsyndicate.core.audio.AudioManager.Cue;
import com.graphsyndicate.core.character.CharacterCatalog;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.navigation.ScreenId;
import com.graphsyndicate.core.screens.table.PokerSceneChecks;
import com.graphsyndicate.core.session.GameApiFactories;
import com.graphsyndicate.core.session.SessionController;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.domain.map.Graph;
import com.graphsyndicate.domain.map.Vertex;
import com.graphsyndicate.domain.table.InspectableTable;
import com.graphsyndicate.domain.table.PlayerAction;
import com.graphsyndicate.domain.table.RoundView;
import com.graphsyndicate.domain.table.TableType;
import com.graphsyndicate.domain.table.TurnResult;
import java.util.ArrayList;
import java.lang.reflect.Proxy;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.Audio;
import com.graphsyndicate.core.audio.AudioManager;
import com.graphsyndicate.domain.table.RoundOutcome;
import java.io.IOException;


/** Standalone test launcher. Capture the real TableScreen with the production casino factory. */
public final class PokerCapture extends GraphSyndicateGame {
    private static final int[][] SIZES = {
            {1024, 768}, {1280, 720}, {1366, 768}, {1920, 1080}, {1920, 1200}, {2560, 1440}
    };
    private SessionController controller;
    private boolean finished;
    private int balanceAfterEntry;

    @Override public SessionController session() { return controller; }

    @Override public void create() {
        super.create();
        PokerSceneChecks.run(skin());
        verifyCardAudioLevels();
        var casino = GameApiFactories.casinoTables();
        controller = new SessionController(
                new GameSession(new Graph(), type -> type == TableType.POKER
                        ? new RejectFirstAction(casino.create(type)) : casino.create(type), () -> Long.getLong("poker.seed", 3L)),
                CharacterCatalog.ALL.get(1));
        travel(Vertex.ROULETTE);
        navigator().goTo(ScreenId.TABLE);
        navigator().applyPending();
        capture(1280, 720, "ruleta-activa.png", 90);
        var rouletteStage = (Stage) Gdx.input.getInputProcessor();
        Group bets = rouletteStage.getRoot().findActor("Tapete de apuestas");
        bets.getChildren().first().fire(new ChangeEvent());
        click("Girar ruleta");
        capture(1280, 720, "ruleta-resultado.png", 360);
        if (!present("Ver mesa")) throw new AssertionError("Missing roulette result overlay");
        click("Ver mesa");
        travel(Vertex.POKER);
        navigator().goTo(com.graphsyndicate.core.navigation.ScreenId.TABLE);
        navigator().applyPending();
    }

    // Record calls at the audio backend so this check also works with sound disabled in CI.
    private static void verifyCardAudioLevels() {
        var original = Gdx.audio;
        var volumes = new ArrayList<Float>();
        int[] plays = {0};
        var sound = (Sound) Proxy.newProxyInstance(
                PokerCapture.class.getClassLoader(), new Class<?>[]{Sound.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("play")) return (long) ++plays[0];
                    if (method.getName().equals("setVolume")) volumes.add((float) args[1]);
                    return null;
                });
        Gdx.audio = (Audio) Proxy.newProxyInstance(
                PokerCapture.class.getClassLoader(), new Class<?>[]{Audio.class},
                (proxy, method, args) -> method.getName().equals("newSound") ? sound : method.invoke(original, args));
        try {
            var mixer = new AudioManager();
            try {
                mixer.levels(1, 0, 1, false, true);
                mixer.play(Cue.CARD_SLIDE);
                mixer.levels(0, 0, 1, false, false);
                mixer.play(Cue.CARD_FLIP);
                if (plays[0] != 0) throw new AssertionError("Muted card audio played");
                mixer.levels(1, 0, 1, false, false);
                mixer.play(Cue.CARD_SLIDE);
                float full = volumes.getLast();
                mixer.levels(.5f, 0, .5f, false, false);
                mixer.play(Cue.CARD_FLIP);
                if (plays[0] != 2 || full <= 0 || Math.abs(volumes.getLast() - full / 4) > .001f)
                    throw new AssertionError("Card audio ignored master or effects volume");
            } finally {
                mixer.dispose();
            }
        } finally {
            Gdx.audio = original;
        }
    }

    // Exercise a real rejection through the screen, then resume the production table.
    private static final class RejectFirstAction implements InspectableTable {
        private final InspectableTable table;
        private boolean reject = true;

        RejectFirstAction(InspectableTable table) { this.table = table; }
        public TableType type() { return table.type(); }
        public void start(int stake, long seed) { table.start(stake, seed); }
        public boolean isFinished() { return table.isFinished(); }
        public int payout() { return table.payout(); }
        public RoundView view() { return table.view(); }
        public TurnResult act(PlayerAction action) {
            if (reject) {
                reject = false;
                return new TurnResult(false, false, "Acción rechazada para la prueba");
            }
            return table.act(action);
        }
    }

    private void travel(Vertex destination) {
        controller.move(controller.availableMoves().stream()
                .filter(move -> move.destination() == destination).findFirst().orElseThrow());
    }

    @Override public void render() {
        for (int[] size : SIZES) capture(size[0], size[1]);
        if (finished) {
            var before = controller.state();
            var view = controller.roundView();
            RoundOutcome expected = Boolean.getBoolean("poker.fold") ? RoundOutcome.FOLD
                    : switch (Integer.getInteger("poker.seed", 3)) {
                        case 0, 34 -> RoundOutcome.LOST;
                        case 3, 13 -> RoundOutcome.WON;
                        case 33 -> RoundOutcome.DRAW;
                        default -> throw new AssertionError("Unsupported verification seed");
                    };
            int gross = switch (expected) {
                // La semilla 13 gana con trío y suma el bono.
                case WON -> Integer.getInteger("poker.seed", 3) == 13 ? 75 : 50;
                case DRAW -> 25;
                case LOST -> 0;
                case FOLD -> 10;
                default -> throw new AssertionError(expected);
            };
            if (view.outcome() != expected || before.tokens() != balanceAfterEntry + gross)
                throw new AssertionError("Unexpected result or settlement for the fixed deal");
            if (view.outcome() == RoundOutcome.WON
                    || view.outcome() == RoundOutcome.LOST) {
                var stage = (Stage) Gdx.input.getInputProcessor();
                if (stage.getRoot().findActor("Escenario de personaje y mascota") == null)
                    throw new AssertionError("Missing poker result performance");
                var overlay = (Group) stage.getRoot().findActor("Presentación de resultado");
                Actor reason = overlay.findActor("Explicación de la mano");
                if (reason.getColor().a != 1f) throw new AssertionError("Automatic result did not settle");
                click("Volver a las cartas");
                if (overlay.getStage() != null) throw new AssertionError("Early dismissal failed");
                click("Ver resumen");
                overlay = stage.getRoot().findActor("Presentación de resultado");
                reason = overlay.findActor("Explicación de la mano");
                if (reason.getColor().a != (ambientMotion() ? 0f : 1f))
                    throw new AssertionError("Incorrect initial comparison timing");
                capture(1280, 720, "resumen-entrada.png", 7);
                capture(1280, 720, "resumen.png", 90);
                if (reason.getColor().a != 1f) throw new AssertionError("Explanation never appeared");
            } else {
                if (present("Volver a las cartas")) throw new AssertionError("Unexpected automatic receipt");
                click("Ver resumen");
            }
            click("Volver a las cartas");
            for (int i = 0; i < 40; i++) getScreen().render(1f / 30);
            capture(1280, 720, "enfrentamiento.png", 1);
            if (present("Volver a las cartas") || !present("Ver resumen")) throw new AssertionError("Showdown lost");
            if (!before.equals(controller.state()) || !view.equals(controller.roundView()))
                throw new AssertionError("Presentation changed the session");
            click("Volver al mapa");
            navigator().applyPending();
            if (navigator().current() != ScreenId.MAP) throw new AssertionError("Map navigation failed");
            Gdx.app.exit();
        } else {
            var before = controller.state();
            balanceAfterEntry = before.tokens();
            var initial = controller.roundView();
            click("Continuar");
            var stage = (Stage) Gdx.input.getInputProcessor();
            if (find(stage.getRoot(), "Continuar").isDisabled() || find(stage.getRoot(), "Retirarse").isDisabled())
                throw new AssertionError("A rejected action locked the poker screen");
            if (!before.equals(controller.state()) || !initial.equals(controller.roundView()))
                throw new AssertionError("A rejected action mutated the session");
            click(Boolean.getBoolean("poker.fold") ? "Retirarse" : "Continuar");
            if (!controller.roundView().finished()) throw new AssertionError("Poker action was not accepted");
            // Foto del instante en que la mesa celebra el trío o el "casi".
            if (!Boolean.getBoolean("poker.fold")) capture(1280, 720, "momento.png", 108);
            finished = true;
        }
    }

    private boolean present(String label) {
        var stage = (Stage) Gdx.input.getInputProcessor();
        return find(stage.getRoot(), label) != null;
    }

    private void click(String label) {
        var stage = (Stage) Gdx.input.getInputProcessor();
        CasinoButton button = find(stage.getRoot(), label);
        if (button == null || button.isDisabled()) throw new AssertionError("Unavailable button: " + label);
        button.fire(new ChangeEvent());
    }

    private CasinoButton find(Group group, String label) {
        for (Actor actor : group.getChildren()) {
            if (actor instanceof CasinoButton button && button.getText().toString().equals(label)) return button;
            if (actor instanceof Group child) {
                var result = find(child, label);
                if (result != null) return result;
            }
        }
        return null;
    }

    private void capture(int width, int height) {
        capture(width, height, (finished ? "final-" : "") + width + "x" + height + ".png", 90);
    }

    private void capture(int width, int height, String filename, int frames) {
        FrameBuffer buffer = new FrameBuffer(Pixmap.Format.RGBA8888, width, height, false);
        buffer.begin();
        try {
            getScreen().resize(width, height);
            for (int frame = 0; frame < frames; frame++) getScreen().render(1f / 30);
            Pixmap pixels = Pixmap.createFromFrameBuffer(0, 0, width, height);
            PixmapIO.PNG png = new PixmapIO.PNG();
            try {
                png.setFlipY(true);
                png.write(Gdx.files.absolute(System.getProperty("captures")).child(filename), pixels);
            } catch (IOException failure) {
                throw new IllegalStateException("Could not save poker capture", failure);
            } finally {
                png.dispose();
                pixels.dispose();
            }
        } finally {
            buffer.end();
            buffer.dispose();
        }
    }

    public static void main(String[] args) {
        var config = new Lwjgl3ApplicationConfiguration();
        config.setWindowedMode(960, 600);
        config.disableAudio(true);
        config.setInitialVisible(false);
        new Lwjgl3Application(new PokerCapture(), config);
    }
}
