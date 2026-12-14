package com.graphsyndicate.core.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextTooltip;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.audio.AvSettings.Level;
import com.graphsyndicate.core.ui.DisplayText;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.core.ui.theme.Styles;
import com.graphsyndicate.core.ui.theme.Theme;
import com.graphsyndicate.domain.GameState;
import com.graphsyndicate.domain.MoveOption;
import com.graphsyndicate.domain.MoveStatus;
import com.graphsyndicate.domain.map.Vertex;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** The same board actors survive changes of focus, availability, mode and window size. */
final class MapBoard extends Group {
    private static final Color QUIET = Color.valueOf("87a295");
    private static final Color STRUCTURE = Color.valueOf("cfbea1");
    private static final Color EMERALD = Color.valueOf("64e3af");
    private static final Color BONUS = Color.valueOf("ccb1f5");
    private static final Color LOCKED = Color.valueOf("cd966f");

    private final GraphSyndicateGame game;
    private final TextureRegion pixel;
    private final Color selectionInk;
    private final MapMedallion.Art art;
    private final List<Track> tracks = new ArrayList<>();
    private final Map<Vertex, Place> places = new EnumMap<>(Vertex.class);
    private final Map<Vertex, MoveOption> moves = new EnumMap<>(Vertex.class);
    private final Vector2 scratch = new Vector2();
    private MapViewMode mode = MapViewMode.PLAYER;
    private GameState state;
    private Vertex selected;
    private Vertex hovered;
    private Vertex arriving;
    private float modeBlend;
    private float time;

    MapBoard(GraphSyndicateGame game, MapMedallion.Art art, Consumer<Vertex> select) {
        this.game = game;
        this.art = art;
        Skin skin = game.skin();
        pixel = skin.getRegion(Styles.WHITE);
        selectionInk = game.characterTheme().route();
        setSize(MapLayout.WIDTH, MapLayout.HEIGHT);
        setTouchable(Touchable.childrenOnly);
        RouteLayer layer = new RouteLayer();
        layer.setTouchable(Touchable.disabled);
        addActor(layer);

        for (MapLayout.Edge edge : MapLayout.edges(game.graph())) {
            Table plate = plaque(UiText.small(Integer.toString(edge.weight()), skin), skin);
            plate.setSize(32, 22);
            plate.setPosition(edge.curve().badge().x, edge.curve().badge().y, Align.center);
            plate.setName(edge.from() + "→" + edge.to());
            tracks.add(new Track(edge, plate));
            addActor(plate);
        }
        for (Vertex vertex : MapLayout.vertices()) {
            places.put(vertex, new Place(vertex, select, skin));
        }
        updatePlates();
    }

    void setMode(MapViewMode mode) {
        this.mode = mode;
        if (!game.ambientMotion()) {
            modeBlend = mode == MapViewMode.MATHEMATICAL ? 1 : 0;
        }
        updatePlates();
    }

    void update(GameState state, List<MoveOption> options, Vertex selected, Vertex arriving) {
        this.state = state;
        this.selected = selected;
        this.arriving = arriving;
        hovered = null;
        moves.clear();
        for (MoveOption option : options) {
            moves.put(option.destination(), option);
        }
        for (Place place : places.values()) {
            place.update();
        }
        updatePlates();
    }

    void select(Vertex selected) {
        this.selected = selected;
        for (Place place : places.values()) {
            place.update();
        }
        updatePlates();
    }

    /** Returns null for transitions with no drawn route, such as entering or leaving SLOT. */
    MapCurve curve(Vertex from, Vertex to) {
        for (Track track : tracks) {
            if (!track.edge.bonus() && track.edge.from() == from && track.edge.to() == to) {
                return track.edge.curve();
            }
        }
        return null;
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        if (game.ambientMotion()) {
            time += delta;
        }
        modeBlend = MathUtils.lerp(modeBlend, mode == MapViewMode.MATHEMATICAL ? 1 : 0,
                game.ambientMotion() ? Math.min(1, delta * 12) : 1);
        updatePlates();
    }

    private void updatePlates() {
        for (Track track : tracks) {
            if (track.edge.bonus()) {
                track.plate.setVisible(mode.showsRoute(track.edge));
                track.plate.getColor().a = 1;
                track.label.setColor(BONUS);
                continue;
            }
            boolean focus = track.chosen() || track.hovers();
            boolean visible = MapViewMode.PLAYER.showsWeight(track.option() != null, focus);
            float alpha = visible ? 1 : modeBlend;
            track.plate.setVisible(alpha > .025f);
            track.plate.getColor().a = alpha;
            track.label.setColor(track.ink());
        }
    }

    private static Table plaque(Label caption, Skin skin) {
        Table table = new Table();
        table.setTouchable(Touchable.disabled);
        table.setBackground(skin.getDrawable(Styles.BADGE));
        table.add(caption);
        table.pack();
        return table;
    }

    private final class Place {
        final Vertex vertex;
        final Vector2 center;
        final MapMedallion icon;
        final Label status;
        final Table statusPlate;
        final Actor lock;
        final Table completed;
        final Table available;
        final TextTooltip info;

        Place(Vertex vertex, Consumer<Vertex> select, Skin skin) {
            this.vertex = vertex;
            center = MapLayout.position(vertex);
            icon = new MapMedallion(art, skin, vertex);
            icon.setPosition(center.x, center.y, Align.center);
            icon.addListener(new ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    if (vertex != Vertex.SLOT) select.accept(vertex);
                }

                @Override
                public void enter(InputEvent event, float x, float y, int pointer, Actor from) {
                    if (pointer == -1) {
                        hovered = vertex;
                        icon.highlight(true);
                    }
                }

                @Override
                public void exit(InputEvent event, float x, float y, int pointer, Actor to) {
                    if (pointer == -1) {
                        if (hovered == vertex) hovered = null;
                        icon.highlight(false);
                    }
                }
            });
            info = new TextTooltip("", skin);
            icon.addListener(info);
            addActor(icon);
            String title = vertex == Vertex.SLOT ? "SLOT" : DisplayText.vertex(vertex);
            Table name = plaque(UiText.body(title, skin), skin);
            float nameShift = switch (vertex) {
                case BLACKJACK -> -16;
                case ORACLE -> 10;
                case POKER -> 7;
                default -> 0;
            };
            name.setPosition(center.x + nameShift, center.y - 33, Align.center);
            addActor(name);

            status = UiText.small("", skin);
            statusPlate = plaque(status, skin);
            statusPlate.setVisible(false);
            addActor(statusPlate);

            var lockImage = new Image(skin.getDrawable("lock"));
            lockImage.setSize(21, 21);
            lockImage.setPosition(center.x + 29, center.y + 27, Align.center);
            lockImage.setTouchable(Touchable.disabled);
            lockImage.setVisible(false);
            lock = lockImage;
            addActor(lock);
            Label open = UiText.small("→", skin);
            open.setColor(EMERALD);
            available = plaque(open, skin);
            available.setPosition(center.x + 29, center.y + 27, Align.center);
            available.setVisible(false);
            addActor(available);

            completed = plaque(UiText.small("✓", skin), skin);
            completed.setPosition(center.x - 30, center.y + 27, Align.center);
            completed.setVisible(false);
            addActor(completed);
        }

        void update() {
            boolean current = vertex == state.currentVertex();
            boolean landing = vertex == arriving;
            boolean chosen = vertex == selected;
            MoveOption option = moves.get(vertex);
            boolean enabled = option != null && option.enabled();
            boolean locked = option != null && option.reason() == MoveStatus.ORACLE_LOCKED;
            boolean done = state.playedTables().contains(vertex);
            Color rim = current ? Theme.CREAM : chosen || landing ? selectionInk : enabled ? EMERALD
                    : locked ? LOCKED : Theme.GOLD_DARK;
            icon.appearance(rim, current || landing || enabled || done ? 1 : locked ? .57f : .72f,
                    current || landing || chosen ? .93f : enabled ? .77f : locked ? .58f : .16f,
                    current, game.ambientMotion(), game.settings().get(Level.PARTICLES));
            lock.setVisible(locked);
            available.setVisible(enabled && !current);
            completed.setVisible(done);
            String caption = current ? "ESTÁS AQUÍ" : landing ? "LLEGADA" : vertex == Vertex.SLOT ? "Solo bonus" : "";
            status.setText(caption);
            status.setColor(current || landing ? rim : Theme.MUTED);
            statusPlate.pack();
            float x = switch (vertex) {
                case START, ORACLE -> center.x;
                case ROULETTE -> center.x - 21;
                case POKER, BLACKJACK -> center.x - 23;
                case SLOT -> center.x + 109;
            };
            float y = switch (vertex) {
                case POKER -> center.y + 56;
                case SLOT -> center.y;
                default -> center.y - 65;
            };
            statusPlate.setPosition(x, y, Align.center);
            statusPlate.setVisible(!caption.isEmpty());
            info.getContainer().getActor().setText(tooltip(option));
        }

        private String tooltip(MoveOption option) {
            if (option != null) {
                return DisplayText.moveReason(option.reason()) + " · " + option.cost() + " fichas";
            }
            if (vertex == state.currentVertex()) return "Ubicación actual";
            if (vertex == Vertex.SLOT) return "Solo como bonus";
            return "Sin viaje disponible desde aquí";
        }
    }

    private final class Track {
        final MapLayout.Edge edge;
        final Table plate;
        final Label label;
        final float[] segments;
        final float[] arrow;

        Track(MapLayout.Edge edge, Table plate) {
            this.edge = edge;
            this.plate = plate;
            label = (Label) plate.getChildren().first();
            Vector2[] points = edge.curve().visible();
            segments = new float[(points.length - 1) * 4];
            for (int i = 0; i < points.length - 1; i++) {
                segment(segments, i * 4, points[i], points[i + 1]);
            }
            Vector2 tip = points[points.length - 1];
            Vector2 direction = edge.curve().heading();
            Vector2 tail = tip.cpy().mulAdd(direction, -9);
            Vector2 side = direction.cpy().rotate90(1).scl(4.9f);
            arrow = new float[8];
            segment(arrow, 0, tail.cpy().sub(side), tip);
            segment(arrow, 4, tail.cpy().add(side), tip);
        }

        MoveOption option() {
            return !edge.bonus() && state != null && edge.from() == state.currentVertex() ? moves.get(edge.to()) : null;
        }

        boolean chosen() {
            return !edge.bonus() && state != null && edge.from() == state.currentVertex()
                    && (arriving == edge.to() || edge.to() == selected && option() != null && option().enabled());
        }

        boolean hovers() {
            return !edge.bonus() && state != null && edge.from() == state.currentVertex() && edge.to() == hovered;
        }

        Color ink() {
            MoveOption option = option();
            if (chosen()) return selectionInk;
            if (option == null) return Theme.CREAM;
            return option.enabled() ? EMERALD : LOCKED;
        }
    }

    private static void segment(float[] data, int offset, Vector2 from, Vector2 to) {
        float dx = to.x - from.x;
        float dy = to.y - from.y;
        data[offset] = from.x;
        data[offset + 1] = from.y;
        data[offset + 2] = Vector2.len(dx, dy);
        data[offset + 3] = MathUtils.atan2(dy, dx) * MathUtils.radiansToDegrees;
    }

    private final class RouteLayer extends Actor {
        private final Color neutral = new Color();

        @Override
        public void draw(Batch batch, float parentAlpha) {
            float previous = batch.getPackedColor();
            batch.setColor(.80f, .63f, .33f, .20f * parentAlpha);
            batch.draw(art.glow, 104, -45, 635, 540);
            for (Place place : places.values()) {
                boolean current = state != null && place.vertex == state.currentVertex();
                batch.setColor(.90f, .71f, .39f, parentAlpha * (current ? .37f : .15f));
                batch.draw(art.glow, place.center.x - 75, place.center.y - 75, 150, 150);
            }
            neutral.set(QUIET).lerp(STRUCTURE, modeBlend);
            for (Track track : tracks) {
                if (mode.showsRoute(track.edge)) drawTrack(batch, parentAlpha, track);
            }
            batch.setPackedColor(previous);
        }

        private void drawTrack(Batch batch, float parentAlpha, Track track) {
            MoveOption option = track.option();
            boolean chosen = track.chosen();
            boolean hover = track.hovers();
            boolean bonus = track.edge.bonus();
            Color ink = bonus ? BONUS : option == null && !chosen ? neutral : track.ink();
            boolean blocked = option != null && !option.enabled();
            float alpha = bonus || option != null || chosen ? 1 : MathUtils.lerp(.26f, .87f, modeBlend);
            if (hover) alpha = Math.max(alpha, .76f);
            boolean inspected = blocked && track.edge.to() == selected;
            float width = chosen ? 4.4f : inspected ? 3.9f : hover || option != null ? 3.1f : 2.4f;
            for (int i = 0; i < track.segments.length; i += 4) {
                if (bonus ? i / 4 % 6 >= 3 : blocked && i / 4 % 4 == 2) continue;
                batch.setColor(0, .045f, .03f, alpha * parentAlpha * .73f);
                stroke(batch, track.segments, i, width + 1.8f);
                batch.setColor(ink.r, ink.g, ink.b, alpha * parentAlpha);
                stroke(batch, track.segments, i, width);
            }
            batch.setColor(ink.r, ink.g, ink.b, alpha * parentAlpha);
            stroke(batch, track.arrow, 0, width + .7f);
            stroke(batch, track.arrow, 4, width + .7f);
            if (chosen && arriving == null && game.ambientMotion()) {
                Vector2[] points = track.edge.curve().visible();
                int count = Math.round(3 * game.settings().get(Level.PARTICLES));
                for (int i = 0; i < count; i++) {
                    float progress = ((time * .69f + i / 3f) % 1) * (points.length - 1);
                    int index = (int) progress;
                    scratch.set(points[index]).lerp(points[index + 1], progress - index);
                    batch.draw(pixel, scratch.x - 1.5f, scratch.y - 1.5f, 3, 3);
                }
            }
        }

        private void stroke(Batch batch, float[] data, int i, float width) {
            float half = width / 2;
            batch.draw(pixel, data[i], data[i + 1] - half, 0, half,
                    data[i + 2] + .6f, width, 1, 1, data[i + 3]);
        }
    }
}
