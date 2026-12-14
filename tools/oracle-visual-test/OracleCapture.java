import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.*;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.audio.AvSettings.Option;
import com.graphsyndicate.core.character.CharacterCatalog;
import com.graphsyndicate.core.session.GameApiFactories;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.graphsyndicate.domain.DevelopmentSession;
import com.graphsyndicate.domain.GameStatus;
import com.graphsyndicate.domain.table.RoundOutcome;
import com.graphsyndicate.domain.table.TableType;

public final class OracleCapture extends GraphSyndicateGame {
    private final String output;
    private final boolean reduced;
    private final int width, height;
    private boolean checked;

    private OracleCapture(String output, boolean reduced, int width, int height) {
        this.output = output;
        this.reduced = reduced;
        this.width = width;
        this.height = height;
    }

    @Override protected void openInitialScreen() {
        settings().set(Option.REDUCED, reduced);
        settings().set(Option.SKIP, false);
        openTableSession(DevelopmentSession.prepare(graph(), GameApiFactories.casinoTables(), TableType.ORACLE,
                0, CharacterCatalog.ALL.get(reduced ? 1 : 0)));
    }

    @Override public void render() {
        if (checked) return;
        checked = true;
        super.render();
        tick();
        check(Gdx.graphics.getBackBufferWidth() == width && Gdx.graphics.getBackBufferHeight() == height,
                "Requested framebuffer dimensions");
        int paid = session().state().tokens();
        boolean victory = width >= 1366;
        snap("guia");
        click("Continuar");
        click("A: apagada");
        click("B: apagada");
        click("Continuar");
        click("Abrir el caso");
        check(button("Presentar teoría").isDisabled(), "Incomplete theory must remain disabled");
        snap("entrada");
        click("Abrir evidencia 1");
        tick();
        snap("evidencia");
        click("Volver al tablero");
        tick();
        check(button("A:Verdadero").getParent().getColor().a > button("C:Verdadero").getParent().getColor().a,
                "Selected evidence highlights the related facts");
        click("A:Pistas");
        click("Cerrar");
        tick();
        click("Guía");
        click("Cerrar guía");
        tick();
        click("A:Verdadero");
        click("A:Falso");
        click("A:Desconocido");
        check(button("Presentar teoría").isDisabled(), "Unknown facts keep submission disabled");
        for (String key : new String[]{"A", "B", "C", "D"}) click(key + ":Verdadero");
        click("Presentar teoría");
        check(remaining() == (reduced ? 2 : 3), "Reduced motion dispatches immediately, animated motion waits");
        if (!reduced) {
            clickWhenDisabled("Presentar teoría");
            clock(12);
            snap("evaluacion");
            if (width == 1280) {
                click("Omitir animación");
                check(remaining() == 2, "Skipping dispatches exactly one theory");
            }
        }
        // En 1280 se deja correr el segundo plazo mientras el primero aún estaba pendiente.
        if (width != 1280) tick();
        check(remaining() == 2, "Exactly one attempt was used");
        check(!button("Presentar teoría").isDisabled(), "The theory remains on the board");
        snap("primer-error");
        click("Presentar teoría");
        if (width == 1280) {
            clock(42);
            check(remaining() == 2, "A skipped timer must not dispatch a later theory");
        }
        tick();
        check(remaining() == 1 && !item("contradiction").isEmpty(), "Second error has a real evidence reference");
        snap("contradiccion");
        if (victory) click("D:Falso");
        click("Presentar teoría");
        if (width == 1366 || width == 1024) {
            for (int i = 0; i < 15; i++) {
                clock(8);
                snap("secuencia-" + String.format("%02d", i));
            }
        } else {
            tick();
        }
        check(session().roundView().outcome() == (victory ? RoundOutcome.WON : RoundOutcome.LOST), "Round settled");
        check(session().gameStatus() == (victory ? GameStatus.WON : GameStatus.IN_PROGRESS), "Game status");
        check(session().state().tokens() == paid, "Attempts share the original entry");
        tick();
        snap("desenlace");
        if (victory) {
            click("Ver desenlace");
            navigator().applyPending();
            tick();
            check(navigator().current() == com.graphsyndicate.core.navigation.ScreenId.RESULT, "Victory ends at the finale");
            snap("victoria-global");
        } else {
            click("Volver al mapa");
            navigator().applyPending();
            tick();
            check(navigator().current() == com.graphsyndicate.core.navigation.ScreenId.MAP, "Loss returns to map");
            snap("mapa");
            var replay = session().availableMoves().stream()
                    .filter(move -> move.destination() == com.graphsyndicate.domain.map.Vertex.ORACLE)
                    .findFirst().orElseThrow();
            check(session().move(replay).kind() == com.graphsyndicate.core.session.UiStep.Kind.OPEN_TABLE, "Replay is available");
            openTableSession(session());
            tick();
            check(remaining() == 3 && session().state().tokens() == paid - replay.cost(), "Replay pays once and resets attempts");
            snap("reentrada");
        }
        Gdx.app.exit();
    }

    private void tick() {
        clock(65);
        getScreen().render(0);
    }

    private void clock(int frames) {
        var stage = (Stage) Gdx.input.getInputProcessor();
        for (int i = 0; i < frames; i++) stage.act(1f / 60);
    }

    private String item(String id) {
        return session().roundView().items().stream().filter(i -> i.id().equals(id))
                .map(i -> i.value()).findFirst().orElse("");
    }
    private int remaining() { return Integer.parseInt(item("attempts-remaining")); }
    private void click(String prefix) {
        var button = button(prefix);
        check(!button.isDisabled(), "Button available: " + prefix);
        var stage = (Stage) Gdx.input.getInputProcessor();
        var point = button.localToStageCoordinates(new Vector2(button.getWidth() / 2, button.getHeight() / 2));
        Actor hit = stage.hit(point.x, point.y, true);
        if (hit == null || !hit.isDescendantOf(button)) {
            for (Group parent = button.getParent(); parent != null; parent = parent.getParent()) {
                if (parent instanceof ScrollPane scroll) {
                    var corner = button.localToActorCoordinates(scroll.getActor(), new Vector2());
                    scroll.scrollTo(corner.x, corner.y, button.getWidth(), button.getHeight());
                    scroll.updateVisualScroll();
                    getScreen().render(0);
                    break;
                }
            }
            point = button.localToStageCoordinates(new Vector2(button.getWidth() / 2, button.getHeight() / 2));
            hit = stage.hit(point.x, point.y, true);
        }
        check(hit != null && hit.isDescendantOf(button), "Button reachable: " + prefix);
        button.fire(new ChangeListener.ChangeEvent());
        getScreen().render(0);
    }
    private void clickWhenDisabled(String prefix) {
        var button = button(prefix);
        check(button.isDisabled(), "Evaluation locks the submit button");
        button.fire(new ChangeListener.ChangeEvent());
    }
    private TextButton button(String prefix) {
        var found = find(((Stage) Gdx.input.getInputProcessor()).getRoot(), prefix);
        if (found == null) throw new AssertionError("Missing button: " + prefix);
        return found;
    }
    private static TextButton find(Actor actor, String prefix) {
        if (actor instanceof TextButton button && (prefix.equals(button.getName())
                || button.getText().toString().startsWith(prefix))) return button;
        if (actor instanceof Group group) for (Actor child : group.getChildren()) {
            var found = find(child, prefix);
            if (found != null) return found;
        }
        return null;
    }
    private void snap(String name) {
        getScreen().render(0);
        try (var image = new CapturedPixmap(Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight())) {
            PixmapIO.writePNG(Gdx.files.absolute(output + "/" + width + "x" + height + "-" + name + ".png"),
                    image.pixels, 3, true);
        }
    }
    private record CapturedPixmap(Pixmap pixels) implements AutoCloseable {
        CapturedPixmap(int width, int height) { this(Pixmap.createFromFrameBuffer(0, 0, width, height)); }
        @Override public void close() { pixels.dispose(); }
    }
    private static void check(boolean test, String message) {
        if (!test) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        int width = Integer.parseInt(args[0]), height = Integer.parseInt(args[1]);
        var configuration = new Lwjgl3ApplicationConfiguration();
        configuration.setWindowedMode(width, height);
        configuration.setDecorated(false);
        configuration.setPreferencesConfig(args[3] + "/prefs", Files.FileType.Absolute);
        configuration.disableAudio(true);
        new Lwjgl3Application(new OracleCapture(args[3], Boolean.parseBoolean(args[2]), width, height), configuration);
    }
}
