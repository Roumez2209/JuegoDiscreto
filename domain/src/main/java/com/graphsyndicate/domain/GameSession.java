package com.graphsyndicate.domain;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class GameSession implements GameApi {

    private static final Set<Vertex> ORACLE_REQUIREMENTS = Set.of(Vertex.ROULETTE, Vertex.POKER, Vertex.BLACKJACK);

    private final Graph graph;
    private final Player player;
    private final TableFactory tableFactory;
    private Vertex currentVertex;
    private final EnumSet<Vertex> playedTables; //Like an ArrayList of enums duo=plicates are not allowes
    private Vertex bonusOrigin; //Before going to the bonus we need to keep the vertex where we have to return
    private int winStreak;
    private int paidEntry;
    private RoundPhase roundPhase = RoundPhase.NONE;
    private InspectableTable activeTable;
    private RoundView roundView;

    /** Creates a session with no table implementations installed. */
    public GameSession(Graph graph) {
        this(graph, type -> null);
    }

    public GameSession(Graph graph, TableFactory tableFactory) {
        this.graph = Objects.requireNonNull(graph, "Graph cannot be null");
        this.tableFactory = Objects.requireNonNull(tableFactory, "Table factory cannot be null");
        this.player = new Player();
        this.currentVertex = Vertex.START;
        this.playedTables = EnumSet.noneOf(Vertex.class);
        this.bonusOrigin = null;
        this.winStreak = 0; //New round = streak 0
    }

    //GETTERS
    public synchronized Vertex getCurrentVertex() {
        return currentVertex;
    }

    public synchronized int getTokens() {
        return player.getTokens();
    }

    public String getPlayerName() {
        return player.getName();
    }

    public synchronized EnumSet<Vertex> getPlayedTables() {
        //Returns a Copy because an EnumSet is mutable so in that way we avoid that other class edit it
        return EnumSet.copyOf(playedTables);
    }

    public synchronized Vertex getBonusOrigin() {
        return bonusOrigin;
    }

    public synchronized int getWinStreak() {
        return winStreak;
    }

    @Override
    public GameStatus getGameStatus() {
        return GameStatus.IN_PROGRESS;
    }

    @Override
    public synchronized RoundPhase getRoundPhase() {
        return roundPhase;
    }

    @Override
    public synchronized RoundView getRoundView() {
        return roundView;
    }

    private MoveResult checkMovement(Vertex destination) {
        if (destination == null) {
            return new MoveResult(MoveStatus.INVALID_DESTINATION, "A destination is required");
        }
        if (destination == Vertex.SLOT) {
            return new MoveResult(
                    MoveStatus.BONUS_NOT_ALLOWED,
                    "You cannot move to SLOT voluntarily"
            );
        }
        if (roundPhase == RoundPhase.READY) {
            return new MoveResult(MoveStatus.ROUND_NOT_STARTED, "Start and finish the pending round first");
        }
        if (roundPhase == RoundPhase.ACTIVE) {
            return new MoveResult(MoveStatus.ROUND_IN_PROGRESS, "Finish the active round first");
        }

        if (!graph.existsEdge(currentVertex, destination)) {
            return new MoveResult(
                    MoveStatus.NO_EDGE,
                    "There is no edge to that destination"
            );
        }

        int cost = graph.getEdgeWeight(currentVertex, destination);

        if (!player.canAfford(cost)) {
            return new MoveResult(
                    MoveStatus.INSUFFICIENT_TOKENS,
                    "You don't have enough tokens"
            );
        }
        if (destination == Vertex.ORACLE && !playedTables.containsAll(ORACLE_REQUIREMENTS)) {
            return new MoveResult(MoveStatus.ORACLE_LOCKED, "Complete Roulette, Poker and Blackjack first");
        }

        return new MoveResult(
                MoveStatus.SUCCESS,
                "Movement completed successfully"
        );
    }

    public synchronized boolean canMoveTo(Vertex destination) {
        return checkMovement(destination).success();
    }

    @Override
    public synchronized List<MoveOption> getAvailableMoves() {
        List<MoveOption> options = new ArrayList<>();
        for (Vertex destination : Vertex.values()) {
            if (destination == Vertex.SLOT || !graph.existsEdge(currentVertex, destination)) {
                continue;
            }
            MoveResult result = checkMovement(destination);
            options.add(new MoveOption(destination, graph.getEdgeWeight(currentVertex, destination),
                    result.success(), result.status()));
        }
        return List.copyOf(options);
    }

    @Override
    public synchronized MoveResult moveTo(Vertex destination) {
        MoveResult result = checkMovement(destination);
        if (!result.success()) {
            return result;
        }

        int cost = graph.getEdgeWeight(currentVertex, destination);
        player.spendTokens(cost);
        currentVertex = destination;
        paidEntry = cost;
        roundView = null;
        roundPhase = RoundPhase.READY;
        return result;
    }

    @Override
    public synchronized StartResult startRound(long seed) {
        return switch (roundPhase) {
            case NONE -> new StartResult(StartStatus.NOT_AT_TABLE, "Move to a table first", null);
            case READY -> startPreparedRound(seed);
            case ACTIVE -> new StartResult(StartStatus.ROUND_ALREADY_ACTIVE, "Round already active", roundView);
            case FINISHED -> new StartResult(StartStatus.ROUND_ALREADY_FINISHED,
                    "Pay a new entry by moving to a table", roundView);
        };
    }

    private StartResult startPreparedRound(long seed) {
        TableType type = switch (currentVertex) {
            case ROULETTE -> TableType.ROULETTE;
            case POKER -> TableType.POKER;
            case BLACKJACK -> TableType.BLACKJACK;
            case ORACLE -> TableType.ORACLE;
            case SLOT -> TableType.SLOT;
            case START -> throw new IllegalStateException("No table at START");
        };
        InspectableTable table = tableFactory.create(type);
        if (table == null) {
            return new StartResult(StartStatus.TABLE_UNAVAILABLE, "This table is unavailable", null);
        }
        if (table.type() != type) {
            throw new IllegalStateException("Table factory returned the wrong type");
        }

        table.start(paidEntry, seed);
        if (table.isFinished()) {
            throw new IllegalStateException("Table started with a finished round");
        }
        RoundView initialView = readView(table, false);
        activeTable = table;
        roundView = initialView;
        roundPhase = RoundPhase.ACTIVE;
        return new StartResult(StartStatus.STARTED, "Round started", roundView);
    }

    @Override
    public synchronized ActionResult playAction(PlayerAction action) {
        if (roundPhase != RoundPhase.ACTIVE) {
            return new ActionResult(ActionStatus.NO_ACTIVE_ROUND, "There is no active round", false, 0, roundView);
        }
        if (action == null) {
            return new ActionResult(ActionStatus.INVALID_ACTION, "An action is required", false, 0, roundView);
        }

        TurnResult turn = activeTable.act(action);
        String message = Objects.requireNonNull(turn.message(), "Table action message");
        if (!turn.accepted()) {
            return new ActionResult(ActionStatus.REJECTED_BY_TABLE, message, false, 0, roundView);
        }
        if (turn.finished() != activeTable.isFinished()) {
            throw new IllegalStateException("Table and turn result disagree about round completion");
        }

        RoundView nextView = readView(activeTable, turn.finished());
        int paidOut = 0;
        if (turn.finished()) {
            paidOut = activeTable.payout();
            if (paidOut < 0 || paidOut > Integer.MAX_VALUE - player.getTokens()) {
                throw new IllegalStateException("Table payout is outside the supported balance range");
            }
            player.addTokens(paidOut);
            playedTables.add(currentVertex);
            winStreak = nextView.outcome() == RoundOutcome.WON ? winStreak + 1 : 0;
            activeTable = null;
            roundPhase = RoundPhase.FINISHED;
        }
        roundView = nextView;
        return new ActionResult(ActionStatus.ACCEPTED, message, turn.finished(), paidOut, roundView);
    }

    private static RoundView readView(InspectableTable table, boolean finished) {
        RoundView view = Objects.requireNonNull(table.view(), "Table round view");
        if (view.table() != table.type() || view.finished() != finished) {
            throw new IllegalStateException("Round view does not match the table state");
        }
        return view;
    }

    @Override
    public synchronized GameState getState() {
        return new GameState(
                currentVertex,
                player.getTokens(),
                playedTables,
                bonusOrigin,
                winStreak
        );
    }
}
