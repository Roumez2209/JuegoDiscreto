package com.graphsyndicate.domain;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.audio.AvSettings.Option;
import com.graphsyndicate.core.character.CharacterCatalog;
import com.graphsyndicate.core.navigation.ScreenId;
import com.graphsyndicate.core.session.SessionController;
import com.graphsyndicate.domain.map.Graph;
import com.graphsyndicate.domain.map.Vertex;
import com.graphsyndicate.domain.table.CasinoTableFactory;

public final class CinematicCapture extends GraphSyndicateGame {
    private final int width, height, characterIndex;
    private final String directory;
    private boolean captured;

    private CinematicCapture(int width, int height, int characterIndex, String directory) {
        this.width = width;
        this.height = height;
        this.characterIndex = characterIndex;
        this.directory = directory;
    }

    @Override protected void openInitialScreen() {
        settings().set(Option.SKIP, false);
        settings().set(Option.CRT, false);
        settings().set(Option.REDUCED, false);
        super.openInitialScreen();
    }

    @Override public void render() {
        if (captured) return;
        captured = true;
        super.render();
        check(Gdx.graphics.getBackBufferWidth() == width && Gdx.graphics.getBackBufferHeight() == height,
                "El framebuffer debe tener las dimensiones solicitadas");
        check(navigator().current() == ScreenId.BRAND_SPLASH, "La marca debe abrir con el juego");
        tick(.37f);
        if (width == 1280) {
            for (int i = 0; i < 26; i++) {
                getScreen().render(.16f);
                snap("marca-%02d".formatted(i));
            }
        } else getScreen().render(3.4f);
        snap("marca-terminada");
        getScreen().render(1.2f);
        check(navigator().hasPending(), "La presentación debe terminar automáticamente");
        navigator().applyPending();
        check(navigator().current() == ScreenId.INTRO, "La introducción debe abrir con el juego");
        tick(.4f);
        getScreen().render(1.1f);
        snap("01-fachada");
        getScreen().render(2.9f);
        snap("02-salon");
        getScreen().render(4.3f);
        snap("03-titulo");
        getScreen().render(4f);
        check(navigator().hasPending(), "La introducción debe acabar sola");
        navigator().applyPending();
        tick(.4f);
        check(navigator().current() == ScreenId.MAIN_MENU, "La introducción debe terminar en el menú");
        click("Ver historia");
        navigator().applyPending();
        tick(.4f);
        click("Omitir");
        navigator().applyPending();
        check(navigator().current() == ScreenId.MAIN_MENU, "La introducción reabierta debe poder omitirse");

        super.openInitialScreen();
        navigator().applyPending();
        tick(.4f);
        check(((Stage) Gdx.input.getInputProcessor()).keyDown(com.badlogic.gdx.Input.Keys.ESCAPE),
                "Escape debe omitir la presentación");
        navigator().applyPending();
        check(navigator().current() == ScreenId.INTRO, "Escape debe conservar la introducción");
        super.openInitialScreen();
        navigator().applyPending();
        tick(.4f);
        var stage = (Stage) Gdx.input.getInputProcessor();
        var point = stage.stageToScreenCoordinates(new com.badlogic.gdx.math.Vector2(stage.getWidth() / 2, stage.getHeight() / 2));
        stage.touchDown(Math.round(point.x), Math.round(point.y), 0, com.badlogic.gdx.Input.Buttons.LEFT);
        stage.touchUp(Math.round(point.x), Math.round(point.y), 0, com.badlogic.gdx.Input.Buttons.LEFT);
        navigator().applyPending();
        check(navigator().current() == ScreenId.INTRO, "Un clic en el emblema debe pasar a la introducción");
        navigator().goTo(ScreenId.MAIN_MENU);
        navigator().applyPending();
        tick(.4f);
        snap("menu-oficial");
        click("Créditos");
        tick(.4f);
        snap("creditos-oficiales");
        click("Cerrar");
        tick(.4f);

        var terminal = loseSession();
        openTableSession(terminal);
        showResults();
        check(!hasButton("Nueva partida"), "El resumen debe esperar a la expulsión");
        tick(.75f);
        snap("04-agarre");
        tick(.92f);
        snap("05-levantamiento");
        tick(1.62f);
        snap("06-puertas");
        if (width == 1280) {
            for (int frame = 0; frame < 6; frame++) {
                tick(.10f);
                snap("vuelo-%02d".formatted(frame));
            }
        } else tick(.61f);
        snap("07-lanzamiento");
        if (width == 1280) {
            for (int frame = 6; frame < 11; frame++) {
                tick(.10f);
                snap("vuelo-%02d".formatted(frame));
            }
        } else tick(.48f);
        snap("08-caida");
        tick(2.10f);
        snap("09-afuera");
        tick(.7f);
        check(hasButton("Nueva partida"), "Debe mostrarse el resumen completo");
        snap("10-resumen");
        showResults();
        tick(.40f);
        check(!hasButton("Omitir escena"), "La expulsión no debe repetirse en la misma sesión");
        click("Nueva partida");
        navigator().applyPending();
        check(navigator().current() == ScreenId.CHARACTER_SELECTION, "Debe poder comenzar otra partida");

        openTableSession(loseSession());
        showResults();
        tick(.4f);
        click("Omitir escena");
        check(hasButton("Nueva partida"), "Omitir debe mostrar el resumen sin espera");
        openTableSession(winSession());
        showResults();
        check(hasButton("Omitir escena") && !hasButton("Nueva partida"), "La victoria espera al cierre de la escena");
        if (width == 1280) {
            for (int frame = 0; frame < 25; frame++) {
                tick(.16f);
                snap("victoria-%02d".formatted(frame));
            }
        } else tick(4f);
        snap("victoria-celebracion");
        tick(3.5f);
        check(hasButton("Nueva partida"), "La victoria abre el resumen");
        showResults();
        tick(.40f);
        check(!hasButton("Omitir escena"), "La victoria no debe repetirse");
        settings().set(Option.REDUCED, true);
        openTableSession(loseSession());
        showResults();
        check(!hasButton("Omitir escena") && hasButton("Nueva partida"), "El movimiento reducido omite la expulsión");
        settings().set(Option.SKIP, true);
        super.openInitialScreen();
        navigator().applyPending();
        check(navigator().current() == ScreenId.MAIN_MENU, "La preferencia de omisión abre el menú");
        Gdx.app.exit();
    }

    private SessionController winSession() {
        var backend = new GameSession(new Graph(), new CasinoTableFactory(), () -> 42L);
        var frontend = new SessionController(backend, CharacterCatalog.ALL.get(characterIndex));
        settle(frontend, backend, Vertex.ROULETTE, "Number 14");
        settle(frontend, backend, Vertex.POKER, "Continuar");
        settle(frontend, backend, Vertex.ROULETTE, "Number 0");
        check(backend.moveTo(Vertex.BLACKJACK).success(), "Blackjack debe estar disponible");
        frontend.enterRound();
        frontend.act(new com.graphsyndicate.domain.table.ActionOption(
                com.graphsyndicate.domain.games.blackjack.BlackjackAction.STAND, "Plantarse"));
        check(backend.moveTo(Vertex.ORACLE).success(), "El Oráculo debe estar desbloqueado");
        frontend.enterRound();
        var solution = com.graphsyndicate.domain.games.oracle.OraclePuzzle.generate(42).challenge().truthTable()
                .stream().filter(row -> row.value()).findFirst().orElseThrow().assignment();
        frontend.act(new com.graphsyndicate.domain.table.ActionOption(
                new com.graphsyndicate.domain.games.oracle.OracleAction(solution), "Presentar teoría"));
        check(frontend.gameStatus() == GameStatus.WON, "La sesión debe ganar al resolver el Oráculo");
        return frontend;
    }

    private void settle(SessionController view, GameSession backend, Vertex destination, String label) {
        check(backend.moveTo(destination).success(), "El destino debe estar disponible: " + destination);
        var action = view.enterRound().round().actions().stream().filter(option -> option.label().equals(label))
                .findFirst().orElseThrow();
        view.act(action);
    }

    private SessionController loseSession() {
        var backend = new GameSession(new Graph(), new CasinoTableFactory(), () -> 42L);
        var frontend = new SessionController(backend, CharacterCatalog.ALL.get(characterIndex));
        for (int i = 0; i < 3; i++) {
            check(backend.moveTo(Vertex.ROULETTE).success(), "La entrada de Ruleta debe ser pagable");
            var round = frontend.enterRound().round();
            var losingBet = round.actions().stream().filter(action -> action.label().equals("Number 0"))
                    .findFirst().orElseThrow();
            frontend.act(losingBet);
        }
        check(frontend.gameStatus() == GameStatus.LOST, "La derrota debe venir de una sesión real");
        return frontend;
    }

    private void showResults() {
        navigator().goTo(ScreenId.RESULT);
        navigator().applyPending();
    }

    private void tick(float seconds) {
        var stage = (Stage) Gdx.input.getInputProcessor();
        for (int i = 0; i < Math.round(seconds * 60); i++) stage.act(1f / 60f);
        getScreen().render(0f);
    }

    private void snap(String name) {
        getScreen().render(0f);
        var pixels = Pixmap.createFromFrameBuffer(0, 0, width, height);
        try {
            PixmapIO.writePNG(Gdx.files.absolute(directory).child(width + "x" + height + "-" + name + ".png"),
                    pixels, 2, true);
        } finally {
            pixels.dispose();
        }
    }

    private boolean hasButton(String label) {
        return button(((Stage) Gdx.input.getInputProcessor()).getRoot(), label) != null;
    }

    private void click(String label) {
        var stage = (Stage) Gdx.input.getInputProcessor();
        var button = button(stage.getRoot(), label);
        check(button != null && !button.isDisabled(), "Debe poder pulsarse " + label);
        var point = button.localToStageCoordinates(new com.badlogic.gdx.math.Vector2(button.getWidth() / 2, button.getHeight() / 2));
        var target = stage.hit(point.x, point.y, true);
        check(target != null && target.isDescendantOf(button), "El botón debe ser alcanzable: " + label);
        button.fire(new ChangeListener.ChangeEvent());
    }

    private static TextButton button(Actor actor, String label) {
        if (actor instanceof TextButton text && text.getText().toString().equals(label)) return text;
        if (actor instanceof Group group) for (Actor child : group.getChildren()) {
            var match = button(child, label);
            if (match != null) return match;
        }
        return null;
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        int width = Integer.parseInt(args[0]), height = Integer.parseInt(args[1]);
        var configuration = new Lwjgl3ApplicationConfiguration();
        configuration.setWindowedMode(width, height);
        configuration.setDecorated(false);
        configuration.setPreferencesConfig(args[3] + "/prefs", Files.FileType.Absolute);
        configuration.disableAudio(true);
        new Lwjgl3Application(new CinematicCapture(width, height, Integer.parseInt(args[2]), args[3]), configuration);
    }
}
