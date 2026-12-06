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
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.navigation.ScreenId;
import com.graphsyndicate.core.session.SessionController;
import com.graphsyndicate.core.session.UiStep;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.DisplayText;
import com.graphsyndicate.core.ui.Hud;
import com.graphsyndicate.core.ui.MessageBanner;
import com.graphsyndicate.core.ui.NavigationBar;
import com.graphsyndicate.core.ui.Panel;
import com.graphsyndicate.core.ui.RouteLine;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.core.ui.theme.Styles;
import com.graphsyndicate.core.ui.theme.Theme;
import com.graphsyndicate.domain.GameState;
import com.graphsyndicate.domain.GameStatus;
import com.graphsyndicate.domain.MoveOption;
import com.graphsyndicate.domain.RoundPhase;
import com.graphsyndicate.domain.Vertex;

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
    private final MessageBanner banner;
    private final Group map = new Group();
    private final Table routes = new Table();

    public MapScreen(GraphSyndicateGame game) {
        super(game);
        session = game.session();

        NavigationBar nav = new NavigationBar("Mapa del casino", skin);
        nav.addButton("Menú", CasinoButton.Variant.SECONDARY, () -> goTo(ScreenId.MAIN_MENU));
        nav.addButton("Abandonar partida", CasinoButton.Variant.DANGER, this::confirmAbandon);
        hud = new Hud(skin);
        banner = new MessageBanner(skin);

        Panel mapPanel = new Panel(skin);
        map.setSize(MapLayout.WIDTH, MapLayout.HEIGHT);
        mapPanel.add(map).size(MapLayout.WIDTH, MapLayout.HEIGHT);

        Panel routesPanel = new Panel(skin);
        routesPanel.top();
        routesPanel.add(UiText.heading("Rutas", skin)).left().row();
        routesPanel.add(UiText.muted("Desde tu posición actual", skin)).left().padBottom(Theme.PAD_S).row();
        routesPanel.add(routes).growX().top();

        Table body = new Table();
        body.add(mapPanel).top();
        body.add(routesPanel).grow().padLeft(Theme.PAD_M);

        root.add(nav).growX().row();
        root.add(hud).growX().padTop(Theme.PAD_S).row();
        root.add(banner).growX().minHeight(40).padTop(Theme.PAD_S).row();
        root.add(body).grow().padTop(Theme.PAD_S);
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
        hud.update(state, phase);
        rebuildMap(state, moves);
        rebuildRoutes(state, moves);
    }

    private void onRoute(MoveOption option) {
        UiStep step = session.move(option);
        if (step.kind() == UiStep.Kind.OPEN_TABLE) {
            goTo(ScreenId.TABLE);
            return;
        }
        banner.show(step.message(), MessageBanner.Tone.WARNING);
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
            }
        }
        for (Vertex vertex : Vertex.values()) {
            addNode(vertex, state, byDestination.get(vertex));
        }
        MoveOption loop = byDestination.get(current);
        if (loop != null) {
            Vector2 at = MapLayout.position(current).add(0, NODE_SIZE / 2f + 26);
            addBadge("Repetir · " + loop.cost(), at, loop.enabled());
        }
    }

    private void addRoute(Vertex from, MoveOption move) {
        Vector2 a = MapLayout.position(from);
        Vector2 b = MapLayout.position(move.destination());
        Color color = move.enabled() ? Theme.GOLD : withAlpha(Theme.MUTED, 0.45f);
        map.addActor(new RouteLine(skin.getRegion(Styles.WHITE), a, b, NODE_SIZE / 2f + 4, 6f, color));
        addBadge(Integer.toString(move.cost()), a.add(b).scl(0.5f), move.enabled());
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
        boolean reachable = move != null && move.enabled() && !isCurrent;

        Image node = new Image(skin.getDrawable(Styles.NODE));
        node.setSize(NODE_SIZE, NODE_SIZE);
        node.setOrigin(Align.center);
        node.setPosition(center.x, center.y, Align.center);
        node.setColor(nodeColor(vertex, state, isCurrent, reachable));
        if (reachable) {
            node.addListener(new ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    onRoute(move);
                }

                @Override
                public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                    node.addAction(Actions.scaleTo(1.1f, 1.1f, 0.1f));
                }

                @Override
                public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
                    node.addAction(Actions.scaleTo(1f, 1f, 0.1f));
                }
            });
        } else {
            node.setTouchable(Touchable.disabled);
        }
        map.addActor(node);

        Label name = UiText.body(DisplayText.vertex(vertex), skin);
        name.pack();
        name.setPosition(center.x, center.y - NODE_SIZE / 2f - 14, Align.center);
        name.setTouchable(Touchable.disabled);
        map.addActor(name);

        String caption = caption(vertex, state, isCurrent);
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

    private static Color nodeColor(Vertex vertex, GameState state, boolean isCurrent, boolean reachable) {
        if (isCurrent) {
            return Theme.GOLD;
        }
        if (reachable) {
            return Theme.BLUE_LIGHT;
        }
        if (state.playedTables().contains(vertex)) {
            return Theme.SUCCESS;
        }
        if (vertex == Vertex.SLOT) {
            return withAlpha(Theme.MUTED, 0.5f);
        }
        return Theme.MUTED;
    }

    private static String caption(Vertex vertex, GameState state, boolean isCurrent) {
        if (isCurrent) {
            return "Estás aquí";
        }
        if (vertex == Vertex.SLOT) {
            return "Bonus";
        }
        if (state.playedTables().contains(vertex)) {
            return "Completada";
        }
        return null;
    }

    private static Color withAlpha(Color color, float alpha) {
        return new Color(color.r, color.g, color.b, alpha);
    }

    // Route list.

    private void rebuildRoutes(GameState state, List<MoveOption> moves) {
        routes.clearChildren();
        if (session.hasPendingRound()) {
            routes.add(new CasinoButton("Volver a la mesa", CasinoButton.Variant.PRIMARY, skin,
                    () -> goTo(ScreenId.TABLE))).growX().height(Theme.BUTTON_HEIGHT).padBottom(Theme.PAD_XS).row();
            routes.add(UiText.wrap(UiText.muted("Termina la ronda pagada antes de moverte.", skin)))
                    .growX().padBottom(Theme.PAD_M).row();
        }
        for (MoveOption move : moves) {
            String name = DisplayText.vertex(move.destination());
            String text = (move.destination() == state.currentVertex() ? "Repetir " + name : name)
                    + "  ·  " + move.cost() + " fichas";
            CasinoButton button = new CasinoButton(text, CasinoButton.Variant.SECONDARY, skin, () -> onRoute(move))
                    .enabled(move.enabled());
            routes.add(button).growX().height(Theme.BUTTON_HEIGHT).padTop(Theme.PAD_S).row();
            if (!move.enabled()) {
                routes.add(UiText.muted(DisplayText.moveReason(move.reason()), skin))
                        .left().padLeft(Theme.PAD_S).row();
            }
        }
        if (moves.isEmpty()) {
            routes.add(UiText.muted("No hay rutas voluntarias desde aquí.", skin)).left().row();
        }
    }
}
