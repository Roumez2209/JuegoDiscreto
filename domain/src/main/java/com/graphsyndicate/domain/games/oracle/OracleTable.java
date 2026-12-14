package com.graphsyndicate.domain.games.oracle;

import com.graphsyndicate.domain.table.InspectableTable;
import com.graphsyndicate.domain.table.PlayerAction;
import com.graphsyndicate.domain.table.RoundOutcome;
import com.graphsyndicate.domain.table.RoundView;
import com.graphsyndicate.domain.table.TableType;
import com.graphsyndicate.domain.table.TurnResult;
import com.graphsyndicate.domain.table.ViewItem;
import com.graphsyndicate.domain.table.ViewKind;

import java.util.ArrayList;
import java.util.List;

public final class OracleTable implements InspectableTable {
    private List<ViewItem> items;
    private OracleChallenge challenge;
    private OraclePuzzle puzzle;
    private RoundOutcome outcome = RoundOutcome.PENDING;

    @Override public TableType type() { return TableType.ORACLE; }

    /**
     * Opens the paid round. {@link com.graphsyndicate.domain.GameSession} reads the route cost
     * from the graph, charges it on entry and passes the amount already paid to this table.
     *
     * @param stake positive entry amount already paid
     * @param seed seed used to generate this round's challenge
     */
    @Override public void start(int stake, long seed) {
        if (stake <= 0) throw new IllegalArgumentException("A paid entry is required");
        if (challenge != null) throw new IllegalStateException("The Oracle round has already started");

        puzzle = OraclePuzzle.generate(seed);
        challenge = puzzle.challenge();
        List<ViewItem> visible = new ArrayList<>();
        visible.add(new ViewItem("story", "Caso", puzzle.title(), ViewKind.TEXT));
        visible.add(new ViewItem("difficulty", "Dificultad", puzzle.difficulty(), ViewKind.TEXT));
        visible.add(new ViewItem("narrative", "Caso", puzzle.introduction(), ViewKind.TEXT));
        for (int i = 0; i < puzzle.questions().size(); i++) {
            String name = challenge.variables().get(i);
            visible.add(new ViewItem("variable-" + name, "Variable", name, ViewKind.TEXT));
            visible.add(new ViewItem("proposition-" + name, name, puzzle.questions().get(i), ViewKind.TEXT));
        }
        for (int i = 0; i < puzzle.clues().size(); i++) {
            var clue = puzzle.clues().get(i);
            visible.add(new ViewItem("clue-" + i, clue.text(), clue.expression().toString(), ViewKind.LOGIC));
        }
        items = List.copyOf(visible);
    }

    @Override public TurnResult act(PlayerAction action) {
        if (challenge == null || isFinished() || !(action instanceof OracleAction submission)) {
            return new TurnResult(false, isFinished(), "La acción no está disponible en esta ronda.");
        }

        var verdict = challenge.verify(submission.assignment());
        if (verdict != OracleChallenge.Verdict.INVALID_ASSIGNMENT) {
            var result = new ArrayList<>(items);
            for (int i = 0; i < puzzle.clues().size(); i++) {
                boolean satisfied = puzzle.clues().get(i).expression().evaluate(submission.assignment());
                result.add(new ViewItem("verdict-" + i, "Pista", satisfied ? "Cumplida" : "Incumplida", ViewKind.TEXT));
            }
            result.add(new ViewItem("reasoning", "Deducción", puzzle.reasoning(), ViewKind.TEXT));
            items = List.copyOf(result);
        }
        return switch (verdict) {
            case INVALID_ASSIGNMENT -> new TurnResult(false, false,
                    "Responde todas las preguntas.");
            case UNSATISFIED -> finish(RoundOutcome.LOST, "Al menos una pista quedó incumplida.");
            case SATISFIED -> finish(RoundOutcome.WON, "Todas las pistas se cumplen.");
        };
    }

    @Override public boolean isFinished() { return outcome != RoundOutcome.PENDING; }

    @Override public int payout() {
        if (!isFinished()) throw new IllegalStateException("The Oracle round is still open");
        return 0;
    }

    /**
     * Publishes the individual clues and questions. Verdicts are published after submission.
     * The action options are empty even in an active round because the frontend composes
     * a single {@link OracleAction} from all chosen values before submitting it.
     */
    @Override public RoundView view() {
        if (challenge == null) throw new IllegalStateException("The Oracle round has not started");
        String message = switch (outcome) {
            case WON -> "Has superado el desafío del Oráculo.";
            case LOST -> "Tu versión deja pistas incumplidas.";
            default -> OraclePuzzle.OBJECTIVE;
        };
        return new RoundView(type(), type().getDisplayName(), message,
                isFinished(), outcome, items, List.of());
    }

    private TurnResult finish(RoundOutcome result, String message) {
        outcome = result;
        return new TurnResult(true, true, message);
    }
}
