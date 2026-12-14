package com.graphsyndicate.domain;

import com.graphsyndicate.domain.games.poker.PokerCard;
import com.graphsyndicate.domain.table.InspectableTable;
import com.graphsyndicate.domain.games.slot.SlotRules;
import com.graphsyndicate.domain.table.PlayerAction;
import com.graphsyndicate.domain.table.RoundOutcome;
import com.graphsyndicate.domain.table.RoundView;
import com.graphsyndicate.domain.table.TableFactory;
import com.graphsyndicate.domain.table.TableType;
import com.graphsyndicate.domain.table.TurnResult;

import com.graphsyndicate.domain.map.Graph;
import com.graphsyndicate.domain.map.Vertex;

import java.util.*;
import java.util.function.LongSupplier;
import java.util.function.Predicate;

/**
 * Coordinates the map, the player balance and the current table through {@link GameApi}.
 * Entry charges advance the round to READY, starting advances it to ACTIVE, and
 * settlement records the gross payout and final view in FINISHED. A technical
 * failure restores the location, balance and view saved before entry.
 */
public class GameSession implements GameApi {

    private static final System.Logger LOGGER = System.getLogger(GameSession.class.getName());
    private static final String TABLE_ERROR_MESSAGE = "The table failed. The entry was refunded.";

    // The player must finish a round at each of these tables before entering Oracle.
    private static final Set<Vertex> ORACLE_REQUIREMENTS = Set.of(Vertex.ROULETTE, Vertex.POKER, Vertex.BLACKJACK);
    private static final TableFactory NO_TABLES = type -> null; // The factory we use when there are no tables installed.

    private final Graph graph; // We use the graph to find the routes and the cost of each move.
    private final Player player; // The player keeps track of the token balance.
    private final TableFactory tableFactory; // We ask the factory to create a table when the player enters a vertex.
    private final Predicate<Vertex> slotBonusPolicy;
    private final LongSupplier seedSource; // The session gets the table's seed from here when the round starts.
    private Vertex currentVertex; // The player's current location on the map.
    private final EnumSet<Vertex> playedTables; // Unique vertices at which the player completed a round.
    private Vertex bonusOrigin; // Vertex restored after the free bonus settles or fails.
    private int winStreak; // How many rounds the player has won in a row.
    private int paidEntry; // The entry fee we already paid. We pass it to the table when the round starts.
    private GameStatus gameStatus = GameStatus.IN_PROGRESS;
    private RoundPhase roundPhase = RoundPhase.NONE; // There is no round yet at START.
    private InspectableTable preparedTable; // The table has been created and paid for. It is waiting to start.
    private InspectableTable activeTable; // The table that receives the player's actions once the round starts.
    private RoundView roundView; // The data the frontend can show, even after the round finishes.
    private EntryCheckpoint entryCheckpoint; // The last stable location, phase and view before paying.

    // These are the three things we replace when we enter a table. paidEntry already holds the refund amount.
    // The streak and played tables are only updated on a successful finish, so we do not need copies of them.
    private record EntryCheckpoint(Vertex vertex, RoundPhase phase, RoundView view) {
    }

    /** Creates a session with no table implementations installed. */
    public GameSession(Graph graph) {
        this(graph, NO_TABLES);
    }

    // Use this constructor to install the tables for a normal game or a demo.
    public GameSession(Graph graph, TableFactory tableFactory) {
        // Keep one Random for the whole session and call nextLong each time we need a seed.
        this(graph, tableFactory, new Random()::nextLong);
    }

    /** Creates a production session with a chance to unlock a free spin after a main table. */
    public static GameSession withSlotBonus(Graph graph, TableFactory tables) {
        return withSlotBonus(graph, tables, new Random());
    }

    static GameSession withSlotBonus(Graph graph, TableFactory tables, Random random) {
        return new GameSession(graph, tables, random::nextLong, new Predicate<>() {
            private boolean cooldown;

            @Override public boolean test(Vertex origin) {
                if (cooldown) {
                    cooldown = false;
                    return false;
                }
                cooldown = random.nextInt(100) < SlotRules.BONUS_CHANCE_PERCENT;
                return cooldown;
            }
        });
    }

    // Tests use this constructor to control the seeds. Both constructors use the same starting state.
    GameSession(Graph graph, TableFactory tableFactory, LongSupplier seedSource) {
        this(graph, tableFactory, seedSource, origin -> false);
    }

    /** Internal policy evaluated once after successfully settling a main-table round. */
    GameSession(Graph graph, TableFactory tableFactory, LongSupplier seedSource, Predicate<Vertex> slotBonusPolicy) {
        this(graph, tableFactory, seedSource, slotBonusPolicy, new Player(), Vertex.START, Set.of());
    }

    GameSession(Graph graph, TableFactory tableFactory, LongSupplier seedSource, Predicate<Vertex> slotBonusPolicy,
                Player player, Vertex currentVertex, Set<Vertex> playedTables) {
        this.slotBonusPolicy = Objects.requireNonNull(slotBonusPolicy, "Slot bonus policy cannot be null");
        this.graph = Objects.requireNonNull(graph, "Graph cannot be null");
        this.tableFactory = Objects.requireNonNull(tableFactory, "Table factory cannot be null");
        this.seedSource = Objects.requireNonNull(seedSource, "Seed source cannot be null");
        this.player = Objects.requireNonNull(player, "Player cannot be null");
        this.currentVertex = Objects.requireNonNull(currentVertex, "Current vertex cannot be null");
        this.playedTables = EnumSet.noneOf(Vertex.class);
        this.playedTables.addAll(playedTables);
        this.bonusOrigin = null;
        this.winStreak = 0; // A new session starts before the player has won any rounds.
        updateGameOver();
    }

        // Synchronized getters use the same lock as moveTo and playAction so they read the state between operations.
    // The map uses this vertex to show where the player is after a move or a refund.
    public synchronized Vertex getCurrentVertex() {
        return currentVertex;
    }

    // Read the actual balance from Player after an entry, a payout or a refund.
    public synchronized int getTokens() {
        return player.getTokens();
    }

    // The name belongs to Player and can be shown on any screen.
    public String getPlayerName() {
        return player.getName();
    }

    public synchronized EnumSet<Vertex> getPlayedTables() {
        // Keep callers from modifying the session's completion records.
        return EnumSet.copyOf(playedTables);
    }

    // This is where the player would return from the bonus. It is null when no origin has been saved.
    public synchronized Vertex getBonusOrigin() {
        return bonusOrigin;
    }

    // This count comes from completed rounds. Starting a new round leaves it as it was.
    public synchronized int getWinStreak() {
        return winStreak;
    }

    // This is the state of the whole game. The round has its own phase below.
    @Override
    public synchronized GameStatus getGameStatus() {
        return gameStatus;
    }

    // The frontend can use the phase to show the actions for the current step.
    @Override
    public synchronized RoundPhase getRoundPhase() {
        return roundPhase;
    }

    // Return the last view we accepted from a table. Reading it never asks the table to do more work.
    // It can be null before a start or contain the finished view from the previous table after a refund.
    @Override
    public synchronized RoundView getRoundView() {
        return roundView;
    }

    // Keep the movement rules in one place so the map and moveTo give the same reason for a blocked route.
    // This only checks the request. Creating a table and charging the entry happen later in moveTo.
    private MoveResult checkMovement(Vertex destination) {
        if (gameStatus == GameStatus.WON) {
            return new MoveResult(MoveStatus.TABLE_UNAVAILABLE, "The game has already finished");
        }
        if (destination == null || destination == Vertex.SLOT) {
            return checkRoute(destination);
        }
        // READY and ACTIVE both block movement. The reason depends on whether the round has started.
        if (roundPhase == RoundPhase.READY) {
            return new MoveResult(MoveStatus.ROUND_NOT_STARTED, "Start and finish the pending round first");
        }
        if (roundPhase == RoundPhase.ACTIVE) {
            return new MoveResult(MoveStatus.ROUND_IN_PROGRESS, "Finish the active round first");
        }

        MoveResult route = checkRoute(destination);
        // Keep the specific route rejection available to callers after a loss.
        if (!route.success()) return route;
        if (gameStatus != GameStatus.IN_PROGRESS) {
            return new MoveResult(MoveStatus.TABLE_UNAVAILABLE, "The game has already finished");
        }
        // We already know this factory has no tables. For other factories, moveTo checks if a table can be created.
        if (tableFactory == NO_TABLES) {
            return new MoveResult(MoveStatus.TABLE_UNAVAILABLE, "This table is unavailable");
        }

        return new MoveResult(
                MoveStatus.SUCCESS,
                "Movement completed successfully"
        );
    }

    /** Checks only route rules, independently of phase, game status and table preparation. */
    private MoveResult checkRoute(Vertex destination) {
        if (destination == null) {
            return new MoveResult(MoveStatus.INVALID_DESTINATION, "A destination is required");
        }
        if (destination == Vertex.SLOT) {
            return new MoveResult(
                    MoveStatus.BONUS_NOT_ALLOWED,
                    "You cannot move to SLOT voluntarily"
            );
        }
        // We first check that there is an edge from the current vertex to the destination.
        if (destination == Vertex.START || !graph.existsEdge(currentVertex, destination)) {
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
        return new MoveResult(MoveStatus.SUCCESS, "Movement completed successfully");
    }

    private void updateGameOver() {
        if (gameStatus != GameStatus.IN_PROGRESS || bonusOrigin != null
                || roundPhase == RoundPhase.READY || roundPhase == RoundPhase.ACTIVE) {
            return;
        }
        for (Vertex destination : Vertex.values()) {
            if (checkRoute(destination).success()) return;
        }
        gameStatus = GameStatus.LOST;
    }

    // Use this when we only need a yes or no. The move itself still has to check if the table can be created.
    public synchronized boolean canMoveTo(Vertex destination) {
        return checkMovement(destination).success();
    }

    // Give the map each route's cost and status so the frontend can display the options from here.
    @Override
    public synchronized List<MoveOption> getAvailableMoves() {
        if (gameStatus == GameStatus.WON) return List.of();
        List<MoveOption> options = new ArrayList<>();
        for (Vertex destination : Vertex.values()) {
            // The map shows connected routes the player can choose. We leave SLOT out because it is a bonus.
            if (destination == Vertex.SLOT || !graph.existsEdge(currentVertex, destination)) {
                continue;
            }
            // We include blocked routes so the frontend can show why the player cannot take them.
            MoveResult result = checkMovement(destination);
            options.add(new MoveOption(destination, graph.getEdgeWeight(currentVertex, destination),
                    result.success(), result.status()));
        }
        return List.copyOf(options); // The frontend gets a list it cannot change.
    }

    // This is the step that actually enters a table. We check the route, prepare the table, then pay the entry.
    // For example, entering Roulette from START costs 15 tokens and leaves its table in READY.
    @Override
    public synchronized MoveResult moveTo(Vertex destination) {
        MoveResult result = checkMovement(destination);
        if (!result.success()) {
            return result;
        }

        // We create and check the table before spending tokens. If this fails, the player stays where they were.
        InspectableTable table;
        try {
            table = prepareTable(tableTypeFor(destination));
            if (table == null) {
                return new MoveResult(MoveStatus.TABLE_UNAVAILABLE, "This table is unavailable");
            }
        } catch (RuntimeException failure) {
            // We have not charged the player yet, so there is nothing to refund here.
            LOGGER.log(System.Logger.Level.WARNING, "Table preparation failed at " + destination, failure);
            return new MoveResult(MoveStatus.TABLE_ERROR, "The table could not be prepared.");
        }

        // Once the table is valid, we charge the entry once and save the table so we can start it later.
        int cost = graph.getEdgeWeight(currentVertex, destination);
        // Save the old view before clearing it. A failed start or turn may need to show it again.
        player.spendTokens(cost);
        prepareRound(destination, table, cost);
        return result;
    }

    private InspectableTable prepareTable(TableType type) {
        InspectableTable table = tableFactory.create(type);
        if (table != null && table.type() != type) {
            throw new IllegalStateException("Table factory returned the wrong type");
        }
        return table;
    }

    private void prepareRound(Vertex destination, InspectableTable table, int cost) {
        entryCheckpoint = new EntryCheckpoint(currentVertex, roundPhase, roundView);
        currentVertex = destination;
        paidEntry = cost;
        preparedTable = table;
        roundView = null;
        roundPhase = RoundPhase.READY;
    }

    private void prepareSlotBonus() {
        if (!ORACLE_REQUIREMENTS.contains(currentVertex)) return;
        try {
            if (!slotBonusPolicy.test(currentVertex)) return;
            InspectableTable table = prepareTable(TableType.SLOT);
            if (table == null) return;
            bonusOrigin = currentVertex;
            prepareRound(Vertex.SLOT, table, 0);
        } catch (RuntimeException failure) {
            LOGGER.log(System.Logger.Level.WARNING, "Could not prepare the Slot bonus", failure);
        }
    }

    // The frontend asks to start the table we already paid for. The phase decides if that is allowed.
    @Override
    public synchronized StartResult startRound() {
        // We check the phase before asking for a seed, so a second click does not use the next round's seed.
        return switch (roundPhase) {
            case NONE -> new StartResult(StartStatus.NOT_AT_TABLE, "Move to a table first", null);
            case READY -> startPreparedRound();
            case ACTIVE -> new StartResult(StartStatus.ROUND_ALREADY_ACTIVE, "Round already active", roundView);
            case FINISHED -> new StartResult(StartStatus.ROUND_ALREADY_FINISHED,
                    "Pay a new entry by moving to a table", roundView);
        };
    }

    // Convert the chosen place on the map to the kind of game the factory must build.
    // START is a location only. It has no table to start.
    private static TableType tableTypeFor(Vertex destination) {
        return switch (destination) {
            case ROULETTE -> TableType.ROULETTE;
            case POKER -> TableType.POKER;
            case BLACKJACK -> TableType.BLACKJACK;
            case ORACLE -> TableType.ORACLE;
            case SLOT -> TableType.SLOT;
            case START -> throw new IllegalStateException("No table at START");
        };
    }

    // Start the prepared table and publish its first view only after both operations succeed.
    // If the seed, the start or the view fails, return to the point before the entry.
    private StartResult startPreparedRound() {
        // We use the same object saved by moveTo. paidEntry tells the table how much the player already paid.
        InspectableTable table = preparedTable;
        RoundView initialView;
        try {
            // The seed is requested inside this try so a broken seed source also returns the entry fee.
            long seed = seedSource.getAsLong();
            table.start(paidEntry, seed);
            if (table.isFinished()) {
                throw new IllegalStateException("Table started with a finished round");
            }
            initialView = readView(table, false);
        } catch (RuntimeException failure) {
            // A manual retry will ask for another seed, even if the failed table already got one.
            String recoveryMessage = restoreEntry("startRound", failure);
            return new StartResult(StartStatus.TABLE_ERROR, recoveryMessage, roundView);
        }
        // Once the table starts and its view is valid, we keep that same object as the active table.
        activeTable = table;
        preparedTable = null;
        roundView = initialView;
        roundPhase = RoundPhase.ACTIVE;
        return new StartResult(StartStatus.STARTED, "Round started", roundView);
    }

    // Send an action to the current table. The table plays the turn, and we decide when to update the session.
    // An open round gets a new view. A finished round also gets its gross payout recorded once.
    @Override
    public synchronized ActionResult playAction(PlayerAction action) {
        if (roundPhase != RoundPhase.ACTIVE) {
            return new ActionResult(ActionStatus.NO_ACTIVE_ROUND, "There is no active round", false, 0, roundView);
        }
        if (action == null) {
            return new ActionResult(ActionStatus.INVALID_ACTION, "An action is required", false, 0, roundView);
        }

        ActionResult result;
        try {
            // The table decides if the action is allowed and how it changes the round.
            TurnResult turn = Objects.requireNonNull(activeTable.act(action), "Table turn result");
            String message = Objects.requireNonNull(turn.message(), "Table action message");
            boolean finished = turn.finished();
            // Check both ways the table reports the end of a round before trusting the result.
            if (finished != activeTable.isFinished()) {
                throw new IllegalStateException("Table and turn result disagree about round completion");
            }
            if (!turn.accepted()) {
                // A normal rejection keeps the previous view and the paid entry so the player can try again.
                if (finished) {
                    throw new IllegalStateException("Table finished after a rejected action");
                }
                return new ActionResult(ActionStatus.REJECTED_BY_TABLE, message, false, 0, roundView);
            }

            RoundView nextView = readView(activeTable, finished);
            // We only ask for the gross payout after the table finishes.
            int paidOut = finished ? activeTable.payout() : 0;
            // Zero is a valid payout. The second check makes sure the current balance plus the payout fits in an int.
            if (paidOut < 0 || paidOut > Integer.MAX_VALUE - player.getTokens()) {
                throw new IllegalStateException("Table payout is outside the supported balance range");
            }
            result = new ActionResult(ActionStatus.ACCEPTED, message, finished, paidOut, nextView);
        } catch (RuntimeException failure) {
            // The table might have changed during act. Discard it and undo the entry instead of replaying the turn.
            String recoveryMessage = restoreEntry("playAction", failure);
            return new ActionResult(ActionStatus.TABLE_ERROR, recoveryMessage, false, 0, roundView);
        }

        roundView = result.round();
        if (result.finished()) {
            settleRound(result);
        }
        return result;
    }

    /** Applies a validated gross payout once, then resolves bonus and terminal transitions. */
    private void settleRound(ActionResult result) {
        player.addTokens(result.paidOut());
        playedTables.add(currentVertex);
        boolean won = result.round().outcome() == RoundOutcome.WON;
        if (bonusOrigin == null) {
            winStreak = won ? winStreak + 1 : 0;
        }
        if (currentVertex == Vertex.ORACLE && won) {
            gameStatus = GameStatus.WON;
        }

        entryCheckpoint = null;
        paidEntry = 0;
        activeTable = null;
        roundPhase = RoundPhase.FINISHED;
        if (bonusOrigin != null) {
            currentVertex = bonusOrigin;
            bonusOrigin = null;
        } else {
            prepareSlotBonus();
        }
        updateGameOver();
    }

    // Restore only the entry being processed. The main round is already settled when SLOT starts.
    private String restoreEntry(String operation, RuntimeException failure) {
        EntryCheckpoint checkpoint = entryCheckpoint;
        Vertex failedVertex = currentVertex;
        boolean bonus = bonusOrigin != null;
        entryCheckpoint = null;
        player.addTokens(paidEntry);
        paidEntry = 0;
        currentVertex = checkpoint.vertex();
        roundPhase = checkpoint.phase();
        roundView = checkpoint.view();
        preparedTable = null;
        activeTable = null;
        bonusOrigin = null;
        LOGGER.log(System.Logger.Level.WARNING, "Table failed in " + operation + " at " + failedVertex, failure);
        updateGameOver();
        return bonus ? "The Slot bonus failed. You were returned to the original table." : TABLE_ERROR_MESSAGE;
    }

    // Check the table's snapshot before giving it to the frontend. Both starting and playing use this check.
    // A finished view must include an outcome and leave the frontend with no more action buttons.
    private static RoundView readView(InspectableTable table, boolean finished) {
        RoundView view = Objects.requireNonNull(table.view(), "Table round view");
        if (view.table() != table.type() || view.finished() != finished) {
            throw new IllegalStateException("Round view does not match the table state");
        }
        boolean hasFinalOutcome = view.outcome() != RoundOutcome.PENDING;
        if (hasFinalOutcome != finished || (finished && !view.actions().isEmpty())) {
            throw new IllegalStateException("Round view has an invalid outcome or action list for its phase");
        }
        return view;
    }

    @Override
    public synchronized GameState getState() {
        // We return a snapshot of the current state. GameState copies the set of completed tables.
        return new GameState(
                currentVertex,
                player.getTokens(),
                playedTables,
                bonusOrigin,
                winStreak
        );
    }
}
