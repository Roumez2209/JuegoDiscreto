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
            {1024, 768}, {1280, 720}, {1366, 768}, {1536, 864}, {1920, 1080}, {1920, 1000}, {2048, 1152}, {2560, 1600}
    };
    private SessionController controller;
    private String phase;
    private int nativeCaptures;
    private static final String MODE = System.getProperty("capture.mode", "poker");

    @Override public SessionController session() { return controller; }

    @Override public void create() {
        super.create();
        if (MODE.equals("intro")) return;
        var character = CharacterCatalog.ALL.get(Integer.getInteger("capture.character", 1));
        if (MODE.equals("oracle")) {
            var session = new GameSession(new Graph(), type -> type == TableType.ORACLE
                    ? new com.graphsyndicate.domain.games.oracle.OracleTable()
                    : new ScriptedTable(type, 1, 45, RoundOutcome.WON), () -> Long.getLong("poker.seed", 0L));
            for (Vertex vertex : new Vertex[]{Vertex.ROULETTE, Vertex.POKER, Vertex.ROULETTE, Vertex.BLACKJACK}) {
                if (!session.moveTo(vertex).success() || !session.startRound().success()
                        || !session.playAction(ScriptedTable.Action.ADVANCE).finished()) throw new AssertionError(vertex);
            }
            controller = new SessionController(session, character);
            travel(Vertex.ORACLE);
            navigator().goTo(ScreenId.TABLE);
            navigator().applyPending();
            return;
        }
        PokerSceneChecks.run(skin());
        verifyCardAudioLevels();
        var casino = GameApiFactories.casinoTables();
        controller = new SessionController(
                new GameSession(new Graph(), type -> type == TableType.POKER
                        ? new RejectFirstAction(casino.create(type)) : casino.create(type), () -> Long.getLong("poker.seed", 3L)),
                character);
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
        if (Boolean.getBoolean("capture.native")) {
            nativeCaptures++;
            if (nativeCaptures == 2) Gdx.graphics.setWindowedMode(1280, 720);
            getScreen().resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
            for (int i = 0; i < 65; i++) getScreen().render(1f / 30f);
            phase = "native";
            int width = Gdx.graphics.getWidth(), height = Gdx.graphics.getHeight();
            System.out.println("Native client: " + width + "x" + height + ", fullscreen: " + Gdx.graphics.isFullscreen());
            capture(width, height);
            if (!Boolean.getBoolean("capture.resize") || nativeCaptures == 3) {
                if (nativeCaptures == 3 && (width != 1280 || height != 720))
                    throw new AssertionError("The window did not resize to the requested client area");
                Gdx.app.exit();
            }
            return;
        }
        if (MODE.equals("intro")) {
            var intro = getScreen();
            if (navigator().current() != ScreenId.INTRO || controller != null) throw new AssertionError("Intro startup");
            int[] gaps = {75, 180, 180, 180, 180, 180};
            for (int i = 0; i < gaps.length; i++) capture(1280, 720, "intro-" + (i + 1) + ".png", gaps[i]);
            click("Omitir");
            navigator().applyPending();
            if (navigator().current() != ScreenId.MAIN_MENU) throw new AssertionError("Intro skip");
            click("Ver historia");
            navigator().applyPending();
            if (navigator().current() != ScreenId.INTRO || intro == getScreen()) throw new AssertionError("Intro replay");
            for (int key : new int[]{com.badlogic.gdx.Input.Keys.ESCAPE, com.badlogic.gdx.Input.Keys.ENTER,
                    com.badlogic.gdx.Input.Keys.SPACE}) {
                if (!Gdx.input.getInputProcessor().keyDown(key)) throw new AssertionError("Intro skip key " + key);
                navigator().applyPending();
                if (navigator().current() != ScreenId.MAIN_MENU) throw new AssertionError("Intro skip key " + key);
                click("Ver historia");
                navigator().applyPending();
            }
        } else if (MODE.equals("oracle")) {
            phase = "oraculo";
            for (int i = 0; i < 30; i++) getScreen().render(1f / 30f);
            for (int[] size : SIZES) capture(size[0], size[1]);
            click("Ver lógica");
            capture(1280, 720, "oraculo-logica.png", 6);
            var stage = (Stage) Gdx.input.getInputProcessor();
            var answers = new ArrayList<CasinoButton>();
            collect(stage.getRoot(), answers);
            var solution = com.graphsyndicate.domain.games.oracle.OraclePuzzle.generate(Long.getLong("poker.seed", 0L))
                    .challenge().truthTable().stream().filter(row -> row.value()).findFirst().orElseThrow().assignment();
            int index = 0;
            for (boolean value : solution.entrySet().stream().sorted(java.util.Map.Entry.comparingByKey())
                    .map(java.util.Map.Entry::getValue).toList()) {
                boolean answer = index == 0 && Boolean.getBoolean("oracle.wrong") ? !value : value;
                answers.get(index + (answer ? 0 : 1)).fire(new ChangeEvent());
                index += 2;
            }
            click("Confirmar decisión");
            phase = "oraculo-resuelto";
            for (int i = 0; i < 45; i++) getScreen().render(1f / 30f);
            for (int[] size : SIZES) capture(size[0], size[1]);
            if (Boolean.getBoolean("oracle.wrong")) {
                if (controller.roundView().outcome() != RoundOutcome.LOST || controller.gameStatus() == GameStatus.WON)
                    throw new AssertionError("Incorrect Oracle assignment was accepted");
            } else if (controller.gameStatus() != GameStatus.WON) {
                throw new AssertionError("Oracle did not award victory");
            }
        } else {
            var view = controller.roundView();
            var first = passive(view);
            for (int i = 0; i < 75; i++) getScreen().render(1f / 30f);
            var before = controller.state();
            click(first);
            if (!before.equals(controller.state()) || !controller.roundView().equals(view))
                throw new AssertionError("Rejected action changed the round");
            for (int action = 0; action < 20; action++) {
                view = controller.roundView();
                phase = view.items().stream().filter(item -> item.id().equals("holdem.street"))
                        .findFirst().orElseThrow().value().replace(" ", "-").toLowerCase(java.util.Locale.ROOT);
                for (int[] size : SIZES) capture(size[0], size[1]);
                if (view.finished()) break;
                String style = System.getProperty("poker.style", "passive");
                String label = switch (style) {
                    case "fold" -> "Retirarse";
                    case "all-in" -> view.actions().stream().map(option -> option.label())
                            .filter(text -> text.startsWith("Todo dentro")).findFirst().orElse(passive(view));
                    case "bet" -> view.actions().stream().map(option -> option.label())
                            .filter(text -> text.startsWith("Apostar") || text.startsWith("Subir"))
                            .findFirst().orElse(passive(view));
                    default -> passive(view);
                };
                System.out.println(phase + " · " + label);
                click(label);
                for (int i = 0; i < 75; i++) getScreen().render(1f / 30f);
            }
            if (!controller.roundView().finished()) throw new AssertionError("Hold'em round did not finish");
            String expected = System.getProperty("poker.outcome");
            if (expected != null && !controller.roundView().outcome().name().equals(expected))
                throw new AssertionError("Expected " + expected + ", received " + controller.roundView().outcome());
            System.out.println("Hold'em: " + controller.roundView().outcome());
        }
        Gdx.app.exit();
    }

    private static String passive(RoundView view) {
        return view.actions().stream().map(option -> option.label())
                .filter(label -> label.equals("Pasar") || label.startsWith("Igualar")).findFirst().orElseThrow();
    }

    private static void collect(Group group, ArrayList<CasinoButton> choices) {
        for (Actor actor : group.getChildren()) {
            if (actor instanceof CasinoButton button && (button.getText().toString().equals("Sí")
                    || button.getText().toString().equals("No"))) choices.add(button);
            if (actor instanceof Group child) collect(child, choices);
        }
    }

    private static void checkBounds(Group group, Stage stage) {
        for (Actor actor : group.getChildren()) {
            if (!actor.isVisible()) continue;
            if (actor instanceof CasinoButton || actor.getClass().getSimpleName().equals("PokerCardActor")) {
                var a = actor.localToStageCoordinates(new com.badlogic.gdx.math.Vector2());
                var b = actor.localToStageCoordinates(new com.badlogic.gdx.math.Vector2(actor.getWidth(), actor.getHeight()));
                if (a.x < -1 || a.y < -1 || b.x > stage.getViewport().getWorldWidth() + 1
                        || b.y > stage.getViewport().getWorldHeight() + 1)
                    throw new AssertionError(actor + " is outside the viewport at " + a + " / " + b);
            }
            if (actor instanceof Group child) checkBounds(child, stage);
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
        capture(width, height, phase + "-" + width + "x" + height + ".png", 3);
    }

    private void capture(int width, int height, String filename, int frames) {
        FrameBuffer buffer = new FrameBuffer(Pixmap.Format.RGBA8888, width, height, false);
        buffer.begin();
        try {
            getScreen().resize(width, height);
            for (int frame = 0; frame < frames; frame++) getScreen().render(1f / 30);
            if (phase != null && Gdx.input.getInputProcessor() instanceof Stage stage)
                checkBounds(stage.getRoot(), stage);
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
        if (Boolean.getBoolean("capture.fullscreen"))
            config.setFullscreenMode(Lwjgl3ApplicationConfiguration.getDisplayMode());
        if (Boolean.getBoolean("capture.maximized")) config.setMaximized(true);
        config.disableAudio(true);
        config.setInitialVisible(Boolean.getBoolean("capture.native"));
        new Lwjgl3Application(new PokerCapture(), config);
    }
}
