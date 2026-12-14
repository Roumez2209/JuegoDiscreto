package com.graphsyndicate.domain;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.audio.AvSettings.Option;
import com.graphsyndicate.core.character.CharacterCatalog;
import com.graphsyndicate.core.navigation.ScreenId;
import com.graphsyndicate.core.session.GameApiFactories;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.Hud;
import com.graphsyndicate.core.ui.TableCharacterPose;
import com.graphsyndicate.domain.map.Vertex;
import com.graphsyndicate.domain.table.RoundOutcome;
import com.graphsyndicate.domain.table.TableType;

/** Captures the actual Scene2D screen with the same bonus path as the development launcher. */
public final class SlotCapture extends GraphSyndicateGame {
    private final String directory;
    private final int width;
    private final int height;
    private final boolean details;

    private SlotCapture(String directory, int width, int height) {
        this.directory = directory;
        this.width = width;
        this.height = height;
        details = width == 1366 && height == 768;
    }

    @Override
    protected Preferences rouletteHistoryStorage() {
        return null;
    }

    @Override
    protected void openInitialScreen() {
        settings().set(Option.REDUCED, false);
        settings().set(Option.CRT, false);
        openBonus(0, 0);
    }

    private void openBonus(long seed, int character) {
        openTableSession(DevelopmentSession.prepare(graph(), GameApiFactories.casinoTables(), TableType.SLOT, seed,
                CharacterCatalog.ALL.get(character)));
        check(session().slotBonusReady() || session().roundPhase() == RoundPhase.ACTIVE, "Bonus was not opened");
        check(session().state().bonusOrigin() == Vertex.ROULETTE, "Invalid bonus origin");
        check(session().availableMoves().stream().noneMatch(move -> move.destination() == Vertex.SLOT),
                "Slot appeared as a map connection");
    }

    @Override
    public void render() {
        check(Gdx.graphics.getBackBufferWidth() == width && Gdx.graphics.getBackBufferHeight() == height,
                "Framebuffer is " + Gdx.graphics.getBackBufferWidth() + "x" + Gdx.graphics.getBackBufferHeight()
                        + " instead of " + width + "x" + height);
        var folder = width + "x" + height + "/";
        capture(folder + "reposo", .6f);

        click("Premios");
        capture(folder + "tabla-de-premios", .15f);
        check(button(stage().getRoot(), "Girar").isDisabled(), "Spin available under paytable");
        click("Cerrar");

        spin(0, RoundOutcome.LOST, true);
        if (details) capture(folder + "palanca", .28f);
        capture(folder + "girando", details ? .97f : 1.25f);
        capture(folder + "ultimo-rodillo", 2.60f);
        capture(folder + "sin-premio", 2.10f);
        if (details) {
            symbol("siete", 0);
            symbol("estrella", 1);
            symbol("campana", 2);
        }
        advance(4.15f);
        navigator().applyPending();
        check(navigator().current() == ScreenId.MAP, "Slot did not depart for the map automatically");
        check(session().state().currentVertex() == Vertex.ROULETTE && session().state().bonusOrigin() == null,
                "Slot did not return to Roulette");

        openBonus(5, 1);
        getScreen().resize(width, height);
        advance(.55f);
        spin(15, RoundOutcome.WON, false);
        capture(folder + "premio", 6.43f);
        if (details) symbol("cerezas", 0);

        openBonus(6, 0);
        getScreen().resize(width, height);
        advance(.55f);
        spin(60, RoundOutcome.WON, false);
        capture(folder + "jackpot", 6.95f);
        capture(folder + "fiesta-jackpot", 1.25f);
        if (details) symbol("bar", 0);
        Gdx.app.exit();
    }

    private void spin(int payout, RoundOutcome outcome, boolean viaLever) {
        int balance = session().state().tokens();
        CasinoButton spin = button(stage().getRoot(), "Girar");
        check(spin != null && spin.isVisible() && !spin.isDisabled(), "Missing spin control");
        if (viaLever) pullLever();
        else spin.fire(new ChangeEvent());
        spin.fire(new ChangeEvent());
        check(session().state().tokens() == balance + payout && session().roundView().outcome() == outcome,
                "Wrong settlement or duplicated payout");
        check(session().state().currentVertex() == Vertex.ROULETTE, "Incorrect settled origin");
    }

    private void pullLever() {
        var stage = stage();
        Actor lever = stage.getRoot().findActor("Palanca");
        check(lever != null, "Missing lever");
        var point = lever.localToStageCoordinates(new Vector2(34, 120));
        for (InputEvent.Type type : new InputEvent.Type[]{InputEvent.Type.touchDown, InputEvent.Type.touchUp}) {
            var event = new InputEvent();
            event.setType(type);
            event.setStageX(point.x);
            event.setStageY(point.y);
            event.setPointer(0);
            event.setButton(0);
            lever.fire(event);
        }
    }

    private void click(String text) {
        CasinoButton button = button(stage().getRoot(), text);
        check(button != null && button.isVisible() && !button.isDisabled(), "Unavailable control " + text);
        button.fire(new ChangeEvent());
    }

    private CasinoButton button(Group group, String text) {
        for (Actor actor : group.getChildren()) {
            if (actor instanceof CasinoButton button && button.getText().toString().equals(text)) return button;
            if (actor instanceof Group child) {
                CasinoButton match = button(child, text);
                if (match != null) return match;
            }
        }
        return null;
    }

    private Stage stage() {
        return (Stage) Gdx.input.getInputProcessor();
    }

    private void advance(float seconds) {
        for (int i = 0; i < Math.round(seconds * 60); i++) stage().act(1f / 60);
    }

    private void capture(String name, float wait) {
        advance(wait);
        getScreen().render(0f);
        verifyBounds(stage().getRoot());
        capture(name, 0, 0, width, height);
    }

    private void symbol(String name, int reel) {
        Actor cabinet = stage().getRoot().findActor("Gabinete SLOT");
        var start = project(cabinet, 157 + reel * 228, 198);
        var end = project(cabinet, 315 + reel * 228, 354);
        capture("simbolos/" + name, Math.round(start.x), Math.round(start.y),
                Math.round(end.x - start.x), Math.round(end.y - start.y));
    }

    private void capture(String name, int x, int y, int w, int h) {
        var file = Gdx.files.absolute(directory + "/" + name + ".png");
        file.parent().mkdirs();
        Pixmap pixmap = Pixmap.createFromFrameBuffer(x, y, w, h);
        try {
            PixmapIO.writePNG(file, pixmap, 3, true);
        } finally {
            pixmap.dispose();
        }
    }

    private void verifyBounds(Actor actor) {
        if (!actor.isVisible()) return;
        if (actor instanceof CasinoButton || actor instanceof Hud || actor instanceof TableCharacterPose
                || "Gabinete SLOT".equals(actor.getName()) || "Tabla de premios SLOT".equals(actor.getName())
                || "Medallón emocional".equals(actor.getName())) {
            var start = project(actor, 0, 0);
            var end = project(actor, actor.getWidth(), actor.getHeight());
            check(start.x >= -1 && start.y >= -1 && end.x <= width + 1 && end.y <= height + 1,
                    "Off-screen actor: " + actor + " " + start + " " + end);
        }
        if (actor instanceof Group group) for (Actor child : group.getChildren()) verifyBounds(child);
    }

    private Vector2 project(Actor actor, float x, float y) {
        return stage().getViewport().project(actor.localToStageCoordinates(new Vector2(x, y)));
    }

    private static void check(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        int width = Integer.parseInt(args[0]);
        int height = Integer.parseInt(args[1]);
        var config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Graph Syndicate · SLOT");
        config.setWindowedMode(width, height);
        config.setDecorated(false);
        config.setWindowPosition(0, 0);
        config.setPreferencesConfig(args[2] + "/prefs", Files.FileType.Absolute);
        config.disableAudio(true);
        new Lwjgl3Application(new SlotCapture(args[2], width, height), config);
    }
}
