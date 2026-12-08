package com.graphsyndicate.core.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Container;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.TextTooltip;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.audio.AudioManager.Cue;
import com.graphsyndicate.core.navigation.ScreenId;
import com.graphsyndicate.core.session.SessionController;
import com.graphsyndicate.core.session.UiStep;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.DisplayText;
import com.graphsyndicate.core.ui.Hud;
import com.graphsyndicate.core.ui.FeltPanel;
import com.graphsyndicate.core.ui.MessageBanner;
import com.graphsyndicate.core.ui.NavigationBar;
import com.graphsyndicate.core.ui.Panel;
import com.graphsyndicate.core.ui.RouteLine;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.core.ui.TableIcon;
import com.graphsyndicate.core.ui.theme.Styles;
import com.graphsyndicate.core.ui.theme.Theme;
import com.graphsyndicate.domain.GameState;
import com.graphsyndicate.domain.GameStatus;
import com.graphsyndicate.domain.MoveOption;
import com.graphsyndicate.domain.MoveStatus;
import com.graphsyndicate.domain.RoundPhase;
import com.graphsyndicate.domain.map.Vertex;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Casino map. Draws the six vertices, the routes leaving the current vertex as returned by
 * {@code getAvailableMoves()} (cost, enabled flag and typed reason), and sends the chosen route to
 * the session. GameApi does not expose the whole graph, so only outgoing routes are drawn.
 */
public final class MapScreen extends BaseScreen {

    private static final float NODE_SIZE = 84f;

    private final SessionController session;
    private final Hud hud;
    private final Cell<?> medallionCell;
    private final MessageBanner banner;
    private final Group map = new Group();
    private final Table routes = new Table();
    private final Table routeControls = new Table();
    private MoveOption selected;
    private boolean entering;

    public MapScreen(GraphSyndicateGame game) {
        super(game);
        session = game.session();

        NavigationBar nav = new NavigationBar("Mapa del casino", skin);
        nav.addButton("Menú", CasinoButton.Variant.SECONDARY, () -> goTo(ScreenId.MAIN_MENU));
        nav.addButton("Abandonar partida", CasinoButton.Variant.DANGER, this::confirmAbandon);
        hud = new Hud(game);
        trackCharacterActivity(session == null ? null : session.presentation());
        banner = new MessageBanner(skin);

        Panel mapPanel = new FeltPanel(skin);
        map.setSize(MapLayout.WIDTH, MapLayout.HEIGHT);
        mapPanel.add(map).size(MapLayout.WIDTH, MapLayout.HEIGHT);

        Panel routesPanel = new Panel(skin);
        routesPanel.top();
        routesPanel.add(UiText.heading("Rutas", skin)).left().row();

        ScrollPane actions = new ScrollPane(routes);
        actions.setScrollingDisabled(true, false);
        actions.setOverscroll(false, false);
        routesPanel.add(actions).grow().minHeight(0).top().row();
        routesPanel.add(routeControls).growX().row();
        medallionCell = session != null && session.presentation() != null
                ? routesPanel.add(hud.medallion()).size(Theme.MEDALLION_WIDTH, Theme.MEDALLION_HEIGHT)
                        .padTop(Theme.PAD_S).bottom() : null;

        Table body = new Table();
        body.add(mapPanel).growY();
        body.add(routesPanel).grow().minWidth(Theme.MEDALLION_WIDTH + 32).padLeft(Theme.PAD_M);

        root.add(nav).growX().row();
        root.add(hud).growX().padTop(Theme.PAD_S).row();
        root.add(banner).growX().minHeight(40).padTop(Theme.PAD_S).row();
        root.add(body).grow().padTop(Theme.PAD_S);
    }

    @Override
    protected void layout(boolean tall) {
        if (medallionCell != null) {
            medallionCell.height(tall ? Theme.MEDALLION_TALL_HEIGHT : Theme.MEDALLION_HEIGHT);
            medallionCell.getTable().invalidateHierarchy();
        }
    }

    @Override
    protected void onShow() {
        if (session == null) {
            goTo(ScreenId.MAIN_MENU);
            return;
        }
        if (session.gameStatus() != GameStatus.IN_PROGRESS) {
            goTo(ScreenId.RESULT);
            return;
        }
        banner.show(game.consumeNotice(), MessageBanner.Tone.ERROR);
        refresh();
    }

    private void refresh() {
        GameState state = session.state();
        RoundPhase phase = session.roundPhase();
        List<MoveOption> moves = session.availableMoves();
        Vertex previous = selected == null ? null : selected.destination();
        selected = moves.stream().filter(move -> move.destination() == previous).findFirst()
                .orElseGet(() -> moves.stream().filter(MoveOption::enabled).findFirst().orElse(null));
        hud.update(state, phase);
        hud.updateOracleRoute(moves.stream().filter(move -> move.destination() == Vertex.ORACLE)
                .findFirst().orElse(null));
        rebuildMap(state, moves);
        rebuildRoutes(state, moves);
    }

    private void onRoute(MoveOption option) {
        if (entering) {
            return;
        }
        int before = session.state().tokens();
        UiStep step = session.move(option);
        if (step.kind() == UiStep.Kind.OPEN_TABLE) {
            entering = true;
            GameState confirmed = session.state();
            game.openAcceptedTable(new TicketScreen.Admission(confirmed.currentVertex(), option.cost(),
                    before, confirmed.tokens()));
            return;
        }
        MoveStatus failure = session.lastMoveStatus();
        boolean technical = failure == MoveStatus.TABLE_ERROR || failure == MoveStatus.TABLE_UNAVAILABLE;
        game.audio().play(Cue.ERROR);
        banner.show(step.message(), technical ? MessageBanner.Tone.ERROR : MessageBanner.Tone.WARNING);
        refresh();
    }

    // Map drawing.

    private void rebuildMap(GameState state, List<MoveOption> moves) {
        map.clearChildren();
        Vertex current = state.currentVertex();
        Map<Vertex, MoveOption> byDestination = new EnumMap<>(Vertex.class);
        for (MoveOption move : moves) {
            byDestination.put(move.destination(), move);
        }

        for (MoveOption move : moves) {
            if (move.destination() != current) {
                addRoute(current, move);
            } else {
                addLoop(current, move);
            }
        }
        for (Vertex vertex : Vertex.values()) {
            addNode(vertex, state, byDestination.get(vertex));
        }
    }

    private void addLoop(Vertex current, MoveOption move) {
        Vector2 at = MapLayout.position(current);
        Vector2 left = at.cpy().add(-35, 69);
        Vector2 right = at.cpy().add(35, 69);
        Color color = routeColor(move);
        segment(at.cpy().add(-35, 28), left, 0, color, false);
        segment(left, right, 0, color, false);
        segment(right, at.cpy().add(35, 31), 0, color, true);
        addBadge(Integer.toString(move.cost()), at.cpy().add(0, 69), move.enabled());
    }

    private void addRoute(Vertex from, MoveOption move) {
        Vector2 a = MapLayout.position(from);
        Vector2 b = MapLayout.position(move.destination());
        segment(a, b, NODE_SIZE / 2f, routeColor(move), true);
        addBadge(Integer.toString(move.cost()), a.add(b).scl(0.5f), move.enabled());
    }

    private void segment(Vector2 a, Vector2 b, float inset, Color color, boolean arrow) {
        map.addActor(new RouteLine(skin.getRegion(Styles.WHITE), a, b, inset, 4f, color, arrow));
    }

    private Color routeColor(MoveOption move) {
        if (!move.enabled()) {
            return withAlpha(Theme.MUTED, 0.5f);
        }
        return move.equals(selected) ? Theme.GOLD : Theme.GOLD_DARK;
    }

    private void addBadge(String text, Vector2 center, boolean enabled) {
        Label label = new Label(text, skin, Styles.LABEL_SMALL);
        label.setColor(enabled ? Theme.GOLD : Theme.MUTED);
        Container<Label> badge = new Container<>(label);
        badge.setBackground(skin.getDrawable(Styles.BADGE));
        badge.pack();
        badge.setPosition(center.x, center.y, Align.center);
        badge.setTouchable(Touchable.disabled);
        map.addActor(badge);
    }

    private void addNode(Vertex vertex, GameState state, MoveOption move) {
        Vector2 center = MapLayout.position(vertex);
        boolean isCurrent = vertex == state.currentVertex();
        boolean activeSelection = selected != null && selected.destination() == vertex;
        if (isCurrent || activeSelection) {
            Image marker = new Image(skin.getDrawable("selection"));
            marker.setSize(NODE_SIZE + 28, NODE_SIZE + 28);
            marker.setPosition(center.x, center.y, Align.center);
            marker.setColor(isCurrent ? Theme.CREAM : Theme.GOLD);
            marker.setTouchable(Touchable.disabled);
            map.addActor(marker);
            if (game.ambientMotion()) {
                marker.addAction(Actions.forever(Actions.sequence(Actions.alpha(0.55f, 0.85f), Actions.alpha(1f, 0.85f))));
            }
        }
        Image node = new TableIcon(vertex, skin);
        node.setSize(NODE_SIZE, NODE_SIZE);
        node.setOrigin(Align.center);
        node.setPosition(center.x, center.y, Align.center);
        if (!isCurrent && !state.playedTables().contains(vertex) && (move == null || !move.enabled())) {
            node.setColor(1f, 1f, 1f, move == null ? 0.65f : 0.48f);
        }
        if (move != null) {
            node.addListener(new ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    game.audio().play(Cue.SELECT);
                    selected = move;
                    refresh();
                }

                @Override
                public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                    node.clearActions();
                    node.addAction(Actions.scaleTo(1.09f, 1.09f, 0.11f));
                }

                @Override
                public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
                    node.clearActions();
                    node.addAction(Actions.scaleTo(1f, 1f, 0.11f));
                }
            });
            String description = move.cost() + " fichas · " + DisplayText.moveReason(move.reason());
            node.addListener(new TextTooltip(description, skin));
        } else {
            node.setTouchable(Touchable.disabled);
        }
        map.addActor(node);

        Label name = UiText.body(DisplayText.vertex(vertex), skin);
        name.pack();
        name.setPosition(center.x, center.y - NODE_SIZE / 2f - 14, Align.center);
        name.setTouchable(Touchable.disabled);
        map.addActor(name);

        String caption = caption(vertex, state, isCurrent, move);
        if (caption != null) {
            Label label = UiText.muted(caption, skin);
            if (isCurrent) {
                label.setColor(Theme.GOLD);
            }
            label.pack();
            label.setPosition(center.x, center.y - NODE_SIZE / 2f - 36, Align.center);
            label.setTouchable(Touchable.disabled);
            map.addActor(label);
        }
    }

    private static String caption(Vertex vertex, GameState state, boolean isCurrent, MoveOption move) {
        boolean completed = state.playedTables().contains(vertex);
        if (isCurrent) {
            return completed ? "Estás aquí · ✓" : "Estás aquí";
        }
        if (move != null && !move.enabled()) {
            return completed ? "✓ · Bloqueada" : "Bloqueada";
        }
        if (completed) {
            return "✓ Completada";
        }
        return vertex == Vertex.SLOT ? "Bonus" : null;
    }

    private static Color withAlpha(Color color, float alpha) {
        return new Color(color.r, color.g, color.b, alpha);
    }

    // Route list.

    private void rebuildRoutes(GameState state, List<MoveOption> moves) {
        routes.clearChildren();
        routeControls.clearChildren();
        if (session.hasPendingRound()) {
            routeControls.add(new CasinoButton("Volver a la mesa", CasinoButton.Variant.PRIMARY, skin,
                    () -> goTo(ScreenId.TABLE))).growX().height(Theme.BUTTON_HEIGHT).padBottom(Theme.PAD_XS).row();
            routes.add(UiText.wrap(UiText.muted("Termina la ronda pagada antes de moverte.", skin)))
                    .growX().padBottom(Theme.PAD_M).row();
        }
        if (selected != null) {
            MoveOption destination = selected;
            String name = DisplayText.vertex(destination.destination());
            if (destination.reason() == MoveStatus.ORACLE_LOCKED) {
                routes.add(new Image(skin.getDrawable("lock"))).size(28).padTop(12).row();
            }
            routes.add(new TableIcon(destination.destination(), skin)).size(80).padTop(7).row();
            routes.add(UiText.heading(name, skin)).padTop(4).row();
            String cost = (destination.destination() == state.currentVertex() ? "Repetir · " : "Entrada · ")
                    + destination.cost() + " fichas";
            routes.add(UiText.accent(cost, skin)).padTop(7).row();
            if (!destination.enabled()) {
                routes.add(UiText.wrap(UiText.muted(DisplayText.moveReason(destination.reason()), skin)))
                        .width(240).padTop(5).row();
            }
            routeControls.add(new CasinoButton("Entrar", CasinoButton.Variant.PRIMARY, skin, () -> onRoute(destination))
                            .enabled(destination.enabled()))
                    .width(230).height(Theme.BUTTON_HEIGHT).padTop(6).row();
        } else if (!session.hasPendingRound()) {
            String guidance = moves.isEmpty() ? "No hay rutas voluntarias." : "Selecciona un destino.";
            routes.add(UiText.muted(guidance, skin)).padTop(18);
        }
    }
}
