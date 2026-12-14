package com.graphsyndicate.core.screens;

import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.actions.TemporalAction;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton.TextButtonStyle;
import com.badlogic.gdx.utils.Align;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.audio.AudioManager.Cue;
import com.graphsyndicate.core.navigation.ScreenId;
import com.graphsyndicate.core.session.SessionController;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.DisplayText;
import com.graphsyndicate.core.ui.FeltPanel;
import com.graphsyndicate.core.ui.Hud;
import com.graphsyndicate.core.ui.MessageBanner;
import com.graphsyndicate.core.ui.NavigationBar;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.core.ui.theme.Styles;
import com.graphsyndicate.core.ui.theme.Theme;
import com.graphsyndicate.domain.GameState;
import com.graphsyndicate.domain.GameStatus;
import com.graphsyndicate.domain.MoveOption;
import com.graphsyndicate.domain.MoveStatus;
import com.graphsyndicate.domain.map.Vertex;

import java.util.List;

/** Layout, session reads and handoff between the board and the dealer. */
public final class MapScreen extends BaseScreen {
    private final SessionController session;
    private final Hud hud;
    private final MessageBanner banner;
    private final MapMedallion.Art art;
    private final MapBoard board;
    private final MapDestinationPanel destination;
    private final Label legend;
    private final Cell<Stack> footerCell;
    private final CasinoButton player;
    private final CasinoButton mathematical;
    private final TextButtonStyle modeActive;
    private final TextButtonStyle modeInactive;
    private final MapTravel travel = new MapTravel();

    private GameState state;
    private List<MoveOption> moves = List.of();
    private Vertex selected;

    public MapScreen(GraphSyndicateGame game) {
        super(game);
        session = game.session();
        root.padBottom(20);
        if (!game.hasSession()) background.frontPalette("153e33", "ae7843");
        art = new MapMedallion.Art();

        NavigationBar nav = new NavigationBar("Mapa del casino", skin);
        player = nav.addButton("Jugador", CasinoButton.Variant.SECONDARY, () -> showMode(MapViewMode.PLAYER));
        mathematical = nav.addButton("Matemático", CasinoButton.Variant.SECONDARY,
                () -> showMode(MapViewMode.MATHEMATICAL));
        modeInactive = new TextButtonStyle(player.getStyle());
        modeInactive.up = skin.getDrawable(Styles.PANEL_DARK);
        modeInactive.over = skin.getDrawable(Styles.PANEL);
        modeInactive.down = skin.getDrawable(Styles.PANEL_HIGHLIGHT);
        modeActive = new TextButtonStyle(modeInactive);
        modeActive.up = skin.getDrawable(Styles.PANEL_HIGHLIGHT);
        modeActive.fontColor = Theme.GOLD;

        nav.addButton("Menú", CasinoButton.Variant.SECONDARY, () -> {
            if (!travel.locked()) goTo(ScreenId.MAIN_MENU);
        });
        nav.addButton("Abandonar partida", CasinoButton.Variant.DANGER, () -> {
            if (!travel.locked()) confirmAbandon();
        });

        hud = new Hud(game, true);
        trackCharacterActivity(session == null ? null : session.presentation());
        banner = new MessageBanner(skin);
        legend = UiText.small("", skin);
        legend.setAlignment(Align.center);
        Stack footer = new Stack(legend, banner) {
            private float allocated = 42;

            @Override public void act(float delta) {
                super.act(delta);
                boolean showing = banner.getColor().a > 0;
                legend.setVisible(!showing);
                float required = showing && banner.getActor().getWidth() > 0
                        ? Math.max(42, banner.getActor().getPrefHeight() + banner.getPadTop() + banner.getPadBottom())
                        : 42;
                if (required != allocated) {
                    allocated = required;
                    footerCell.height(required);
                    footerCell.getTable().invalidateHierarchy();
                }
            }
        };
        footer.setTouchable(Touchable.disabled);
        board = new MapBoard(game, art, this::select);
        FeltPanel felt = new FeltPanel(skin);
        felt.pad(9, 16, 9, 16);
        felt.add(board).size(MapLayout.WIDTH, MapLayout.HEIGHT).expandY().row();
        footerCell = felt.add(footer).growX().height(42);
        destination = new MapDestinationPanel(skin, art, hud, session != null && session.presentation() != null,
                this::onRoute, () -> goTo(ScreenId.TABLE));

        Table body = new Table();
        body.add(felt).grow();
        body.add(destination).width(MapDestinationPanel.WIDTH).growY().padLeft(Theme.PAD_S);

        root.add(nav).growX().row();
        root.add(hud).growX().padTop(Theme.PAD_S).row();
        root.add(body).grow().padTop(Theme.PAD_M);
        showMode(MapViewMode.PLAYER);
    }

    private void showMode(MapViewMode mode) {
        board.setMode(mode);
        player.setStyle(mode == MapViewMode.PLAYER ? modeActive : modeInactive);
        mathematical.setStyle(mode == MapViewMode.MATHEMATICAL ? modeActive : modeInactive);
        legend.setText(mode == MapViewMode.PLAYER
                ? "Elige una mesa para consultar el viaje · ✓ Mesa completada"
                : "Grafo dirigido · Pesos en fichas · Discontinuas violetas: transiciones del bonus SLOT");
    }

    @Override
    protected void layout(boolean tall) {
        destination.tall(tall);
    }

    @Override
    protected void disposeOwnedResources() {
        art.dispose();
    }

    @Override
    protected void onShow() {
        if (session == null) {
            goTo(ScreenId.MAIN_MENU);
            return;
        }
        if (session.slotBonusReady()) {
            goTo(ScreenId.TABLE);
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
        state = session.state();
        moves = session.availableMoves();
        if (selected == null) {
            selected = moves.stream().filter(MoveOption::enabled).map(MoveOption::destination)
                    .findFirst().orElse(state.currentVertex());
        }
        updateHud(state, option(Vertex.ORACLE));
        board.update(state, moves, selected, null);
        destination.update(state, selected, option(selected), session.hasPendingRound());
    }

    private void updateHud(GameState confirmed, MoveOption oracle) {
        hud.update(confirmed, session.roundPhase(), false);
        hud.updateStatus(session.gameStatus());
        hud.updateOracleRoute(oracle);
    }

    private MoveOption option(Vertex vertex) {
        for (MoveOption option : moves) {
            if (option.destination() == vertex) return option;
        }
        return null;
    }

    private void select(Vertex vertex) {
        if (travel.locked() || game.navigator().hasPending()) return;
        selected = vertex;
        banner.clearMessage();
        game.audio().play(Cue.SELECT);
        board.select(vertex);
        destination.update(state, vertex, option(vertex), session.hasPendingRound());
    }

    private void onRoute(MoveOption option) {
        if (game.navigator().hasPending()) return;
        MoveStatus status = travel.request(session, option);
        if (status == null) return;
        if (status != MoveStatus.SUCCESS) {
            boolean technical = status == MoveStatus.TABLE_ERROR || status == MoveStatus.TABLE_UNAVAILABLE;
            game.audio().play(Cue.ERROR);
            banner.show(DisplayText.moveReason(status),
                    technical ? MessageBanner.Tone.ERROR : MessageBanner.Tone.WARNING);
            refresh();
            return;
        }

        MapTravel.Arrival arrival = travel.arrival();
        Vertex target = arrival.confirmed().currentVertex();
        banner.show("Entrada confirmada · " + arrival.charged() + " fichas", MessageBanner.Tone.SUCCESS);
        updateHud(arrival.confirmed(), null);
        board.update(arrival.before(), List.of(), target, target);
        destination.travelling(arrival, false);
        MapCurve curve = board.curve(arrival.before().currentVertex(), target);
        if (game.ambientMotion() && curve != null) {
            animateRoute(curve);
        } else {
            completeRoute();
        }
    }

    private void animateRoute(MapCurve curve) {
        Image chip = new Image(skin.getDrawable(Styles.CHIP));
        chip.setSize(32, 32);
        chip.setTouchable(Touchable.disabled);
        Vector2 position = curve.at(new Vector2(), 0);
        chip.setPosition(position.x, position.y, Align.center);
        board.addActor(chip);
        chip.addAction(Actions.sequence(new TemporalAction(.8f, Interpolation.smooth) {
            @Override
            protected void update(float progress) {
                curve.at(position, progress);
                chip.setPosition(position.x, position.y, Align.center);
            }
        }, Actions.run(() -> {
            chip.remove();
            completeRoute();
        })));
    }

    private void completeRoute() {
        MapTravel.Arrival arrival = travel.finish();
        if (arrival == null) return;
        GameState confirmed = arrival.confirmed();
        board.update(confirmed, List.of(), null, null);
        destination.travelling(arrival, true);
        board.addAction(Actions.sequence(Actions.delay(.42f), Actions.run(() ->
                game.openAcceptedTable(new TicketScreen.Admission(confirmed.currentVertex(),
                        arrival.charged(), arrival.before().tokens(), confirmed.tokens())))));
    }
}
