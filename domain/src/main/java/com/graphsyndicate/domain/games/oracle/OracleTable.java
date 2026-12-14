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
    private OracleStory story;
    private String explanation;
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

        challenge = new OracleChallengeGenerator().generate(seed);
        story = OracleStory.forSeed(seed);
        List<ViewItem> visible = new ArrayList<>();
        visible.add(new ViewItem("formula", "Fórmula", challenge.formula().toString(), ViewKind.LOGIC));
        for (String name : challenge.variables()) {
            visible.add(new ViewItem("variable-" + name, "Variable", name, ViewKind.TEXT));
        }
        visible.add(new ViewItem("story", "Caso", story.title(), ViewKind.TEXT));
        visible.add(new ViewItem("difficulty", "Complejidad", story.difficulty(challenge), ViewKind.TEXT));
        visible.add(new ViewItem("narrative", "Condición", story.describe(challenge.formula()), ViewKind.TEXT));
        for (String name : challenge.variables()) {
            visible.add(new ViewItem("proposition-" + name, name, story.proposition(name), ViewKind.TEXT));
        }
        items = List.copyOf(visible);
    }

    @Override public TurnResult act(PlayerAction action) {
        if (challenge == null || isFinished() || !(action instanceof OracleAction submission)) {
            return new TurnResult(false, isFinished(), "La acción no está disponible en esta ronda.");
        }

        var verdict = challenge.verify(submission.assignment());
        if (verdict != OracleChallenge.Verdict.INVALID_ASSIGNMENT) {
            explanation = story.explain(challenge.formula(), submission.assignment());
        }
        return switch (verdict) {
            case INVALID_ASSIGNMENT -> new TurnResult(false, false,
                    "Asigna un valor booleano a cada variable de la fórmula.");
            case UNSATISFIED -> finish(RoundOutcome.LOST, "La asignación hace falsa la fórmula.");
            case SATISFIED -> finish(RoundOutcome.WON, "La asignación hace verdadera la fórmula.");
        };
    }

    @Override public boolean isFinished() { return outcome != RoundOutcome.PENDING; }

    @Override public int payout() {
        if (!isFinished()) throw new IllegalStateException("The Oracle round is still open");
        return 0;
    }

    /**
     * Publishes the expression as the value of the {@code formula} item. Each
     * {@code variable-<name>} item has the variable name as its value.
     * The action options are empty even in an active round because the frontend composes
     * a single {@link OracleAction} from all chosen values before submitting it.
     */
    @Override public RoundView view() {
        if (challenge == null) throw new IllegalStateException("The Oracle round has not started");
        String message = switch (outcome) {
            case WON -> "Has superado el desafío del Oráculo.";
            case LOST -> "La asignación no satisface la fórmula.";
            default -> "Asigna valores para que la fórmula sea verdadera.";
        };
        return new RoundView(type(), type().getDisplayName(), explanation == null ? message : message + " " + explanation,
                isFinished(), outcome, items, List.of());
    }

    private TurnResult finish(RoundOutcome result, String message) {
        outcome = result;
        return new TurnResult(true, true, message);
    }
}
