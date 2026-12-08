package com.graphsyndicate.core.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.actions.SequenceAction;
import com.badlogic.gdx.scenes.scene2d.ui.Container;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.TextTooltip;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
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

/** Casino topology from Graph and voluntary movement from the current session. */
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
    private final MapTravel travel = new MapTravel();
    private final List<MapLayout.Path> paths;

    public MapScreen(GraphSyndicateGame game) {
        super(game);
        session = game.session();
        paths = MapLayout.paths(game.graph());

        NavigationBar nav = new NavigationBar("Mapa del casino", skin);
        nav.addButton("Menú", CasinoButton.Variant.SECONDARY, () -> {
            if (!travel.locked()) {
                goTo(ScreenId.MAIN_MENU);
            }
        });
        nav.addButton("Abandonar partida", CasinoButton.Variant.DANGER, () -> {
            if (!travel.locked()) {
                confirmAbandon();
            }
        });
        hud = new Hud(game);
        trackCharacterActivity(session == null ? null : session.presentation());
        banner = new MessageBanner(skin);

        Panel mapPanel = new FeltPanel(skin);
        map.setSize(MapLayout.WIDTH, MapLayout.HEIGHT);
        mapPanel.add(map).size(MapLayout.WIDTH, MapLayout.HEIGHT).row();
        mapPanel.add(UiText.muted("Pesos en fichas · Cada flecha indica un sentido", skin)).padBottom(8).row();
        mapPanel.add(UiText.muted("Verde: disponible   ·   Oro: selección   ·   Marfil: ubicación", skin));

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
        rebuildRoutes(moves);
    }

    private void onRoute(MoveOption option) {
        if (game.navigator().hasPending()) {
            return;
        }
        MoveStatus status = travel.request(session, option);
        if (status == null) {
            return;
        }
        if (status != MoveStatus.SUCCESS) {
            boolean technical = status == MoveStatus.TABLE_ERROR || status == MoveStatus.TABLE_UNAVAILABLE;
            game.audio().play(Cue.ERROR);
            banner.show(DisplayText.moveReason(status),
                    technical ? MessageBanner.Tone.ERROR : MessageBanner.Tone.WARNING);
            refresh();
            return;
        }
        MapTravel.Arrival arrival = travel.arrival();
        String destination = DisplayText.vertex(arrival.confirmed().currentVertex());
        banner.show("Entrada confirmada a " + destination + " · " + arrival.charged() + " fichas",
                MessageBanner.Tone.SUCCESS);
        hud.update(arrival.confirmed(), session.roundPhase());
        hud.updateOracleRoute(null);
        rebuildMap(arrival.before(), List.of());
        showTravelStatus("En camino", arrival.confirmed().currentVertex());
        routeControls.clearChildren();

        if (game.ambientMotion()) {
            animateRoute(arrival);
        } else {
            completeRoute();
        }
    }

    private void showTravelStatus(String title, Vertex destination) {
        routes.clearChildren();
        routes.add(UiText.heading(title, skin)).padTop(18).row();
        routes.add(UiText.accent(DisplayText.vertex(destination), skin)).padTop(8);
    }

    private void animateRoute(MapTravel.Arrival arrival) {
        List<Vector2> points = MapLayout.trail(arrival.before().currentVertex(),
                arrival.confirmed().currentVertex());
        Image chip = new Image(skin.getDrawable(Styles.CHIP));
        chip.setSize(36, 36);
        chip.setTouchable(Touchable.disabled);
        chip.setPosition(points.get(0).x, points.get(0).y, Align.center);
        map.addActor(chip);
        SequenceAction sequence = Actions.sequence();
        for (Vector2 point : points.subList(1, points.size())) {
            sequence.addAction(Actions.moveToAligned(point.x, point.y, Align.center,
                    0.65f / (points.size() - 1), Interpolation.smooth));
        }
        sequence.addAction(Actions.run(this::completeRoute));
        chip.addAction(sequence);
    }

    private void completeRoute() {
        MapTravel.Arrival arrival = travel.finish();
        if (arrival == null) {
            return;
        }
        selected = null;
        GameState confirmed = arrival.confirmed();
        rebuildMap(confirmed, List.of());
        showTravelStatus("Llegaste", confirmed.currentVertex());
        // Leave the confirmed location and charge visible before handing off to the dealer.
        map.addAction(Actions.sequence(Actions.delay(0.4f), Actions.run(() ->
                game.openAcceptedTable(new TicketScreen.Admission(confirmed.currentVertex(),
                        arrival.charged(), arrival.before().tokens(), confirmed.tokens())))));
    }

    private void rebuildMap(GameState state, List<MoveOption> moves) {
        map.clearChildren();
        Map<Vertex, MoveOption> byDestination = new EnumMap<>(Vertex.class);
        for (MoveOption move : moves) {
            byDestination.put(move.destination(), move);
        }

        for (MapLayout.Path path : paths) {
            addPath(path, state.currentVertex(), byDestination);
        }
        for (Vertex vertex : MapLayout.vertices()) {
            addNode(vertex, state, byDestination.get(vertex));
        }
    }

    private void addPath(MapLayout.Path path, Vertex current, Map<Vertex, MoveOption> moves) {
        MoveOption outgoing = null;
        if (path.a() == current && path.forward() != null) {
            outgoing = moves.get(path.b());
        } else if (path.b() == current && path.reverse() != null) {
            outgoing = moves.get(path.a());
        }
        boolean enabled = outgoing != null && outgoing.enabled();
        boolean chosen = outgoing != null && outgoing.equals(selected);
        Color color = chosen ? Theme.GOLD : enabled ? Theme.SUCCESS : withAlpha(Theme.MUTED, 0.57f);
        List<Vector2> points = MapLayout.trail(path.a(), path.b());

        if (path.loop()) {
            for (int i = 1; i < points.size() - 2; i++) {
                segment(points.get(i), points.get(i + 1), 0, color, i == points.size() - 3, false);
            }
            addBadge(path.forward().toString(), points.get(2).cpy().lerp(points.get(3), 0.5f), enabled);
            return;
        }

        Vector2 a = points.get(0);
        Vector2 b = points.get(1);
        segment(a, b, NODE_SIZE / 2f + 8, color, path.forward() != null, path.reverse() != null);
        if (path.forward() == null || path.reverse() == null || path.forward().equals(path.reverse())) {
            Integer weight = path.forward() == null ? path.reverse() : path.forward();
            addBadge(weight.toString(), a.cpy().lerp(b, 0.5f), enabled);
            return;
        }
        // When the two costs differ, each is closest to its arrowhead.
        addBadge(path.forward().toString(), a.cpy().lerp(b, 0.64f), enabled && path.a() == current);
        addBadge(path.reverse().toString(), a.cpy().lerp(b, 0.36f), enabled && path.b() == current);
    }

    private void segment(Vector2 a, Vector2 b, float inset, Color color, boolean forward, boolean reverse) {
        map.addActor(new RouteLine(skin.getRegion(Styles.WHITE), a, b, inset, 4f, color, forward, reverse));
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
        boolean available = move != null && move.enabled();
        boolean inTransit = travel.arrival() != null && travel.arrival().confirmed().currentVertex() == vertex;
        if (isCurrent || activeSelection || available || inTransit) {
            Image marker = new Image(skin.getDrawable("selection"));
            marker.setSize(NODE_SIZE + 28, NODE_SIZE + 28);
            marker.setPosition(center.x, center.y, Align.center);
            marker.setColor(isCurrent ? Theme.CREAM : activeSelection || inTransit ? Theme.GOLD : Theme.SUCCESS);
            marker.setTouchable(Touchable.disabled);
            map.addActor(marker);
            if (game.ambientMotion() && (inTransit || activeSelection)) {
                marker.addAction(Actions.forever(Actions.sequence(Actions.alpha(0.55f, 0.85f), Actions.alpha(1f, 0.85f))));
            }
        }
        Image node = new TableIcon(vertex, skin);
        node.setScaling(Scaling.fit);
        node.setSize(NODE_SIZE, NODE_SIZE);
        node.setOrigin(Align.center);
        node.setPosition(center.x, center.y, Align.center);
        if (!isCurrent && !available && !inTransit) {
            node.setColor(1f, 1f, 1f, activeSelection ? 0.84f : 0.58f);
        }
        node.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (move == null || travel.locked()) {
                    return;
                }
                game.audio().play(Cue.SELECT);
                banner.clearMessage();
                selected = move;
                refresh();
            }

            @Override
            public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                hover(1.09f);
            }

            @Override
            public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
                hover(1f);
            }

            private void hover(float scale) {
                if (travel.locked()) {
                    return;
                }
                node.clearActions();
                if (game.ambientMotion()) {
                    node.addAction(Actions.scaleTo(scale, scale, 0.11f));
                } else {
                    node.setScale(scale);
                }
            }
        });
        if (move != null) {
            node.addListener(new TextTooltip(move.cost() + " fichas de entrada · "
                    + DisplayText.moveReason(move.reason()), skin));
        } else if (vertex == Vertex.SLOT) {
            node.addListener(new TextTooltip("Solo como bonus", skin));
        }
        map.addActor(node);

        Label name = UiText.body(vertex == Vertex.SLOT ? "SLOT" : DisplayText.vertex(vertex), skin);
        name.pack();
        boolean sideLabel = vertex == Vertex.SLOT;
        float labelX = sideLabel ? center.x + NODE_SIZE / 2f + 18 : center.x;
        float labelY = sideLabel ? center.y + 26 : center.y - NODE_SIZE / 2f - 14;
        int alignment = sideLabel ? Align.left : Align.center;
        name.setPosition(labelX, labelY, alignment);
        name.setTouchable(Touchable.disabled);
        map.addActor(name);

        String caption = inTransit ? "En camino" : caption(vertex, state, isCurrent, move);
        if (caption != null) {
            Label label = UiText.muted(caption, skin);
            if (isCurrent) {
                label.setColor(Theme.CREAM);
            } else if (inTransit || activeSelection) {
                label.setColor(Theme.GOLD);
            } else if (available) {
                label.setColor(Theme.SUCCESS);
            }
            label.pack();
            label.setPosition(labelX, labelY - 22, alignment);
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
        return vertex == Vertex.SLOT ? "Solo bonus" : move != null ? "Disponible" : null;
    }

    private static Color withAlpha(Color color, float alpha) {
        return new Color(color.r, color.g, color.b, alpha);
    }

    // Route list.

    private void rebuildRoutes(List<MoveOption> moves) {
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
            TableIcon icon = new TableIcon(destination.destination(), skin);
            icon.setScaling(Scaling.fit);
            routes.add(icon).size(80).padTop(7).row();
            routes.add(UiText.heading(name, skin)).padTop(4).row();
            String cost = "Entrada a la mesa · " + destination.cost() + " fichas";
            routes.add(UiText.accent(cost, skin)).padTop(7).row();
            routes.add(UiText.muted("Cargo único por la ruta", skin)).padTop(3).row();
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
