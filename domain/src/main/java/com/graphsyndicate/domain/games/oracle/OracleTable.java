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
    private static final int MAX_ATTEMPTS = 3;
    private List<ViewItem> items;
    private int attempts;
    private int contradiction = -1;
    private String feedback = "Has sobrevivido al azar. Veamos si puedes sobrevivir a la verdad.";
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
            visible.add(new ViewItem("links-" + i, "Hechos", String.join("", clue.expression().variables()), ViewKind.TEXT));
        }
        items = List.copyOf(visible);
    }

    @Override public TurnResult act(PlayerAction action) {
        if (challenge == null || isFinished() || !(action instanceof OracleAction submission)) {
            return new TurnResult(false, isFinished(), "La acción no está disponible en esta ronda.");
        }

        var verdict = challenge.verify(submission.assignment());
        if (verdict == OracleChallenge.Verdict.INVALID_ASSIGNMENT) {
            return new TurnResult(false, false, "Determina todos los hechos antes de presentar tu teoría.");
        }

        attempts++;
        contradiction = -1;
        if (verdict == OracleChallenge.Verdict.SATISFIED) {
            return finish(RoundOutcome.WON, "Imposible… Has encontrado la única verdad que no pude ocultar.");
        }
        if (attempts == MAX_ATTEMPTS) {
            return finish(RoundOutcome.LOST, "El casino siempre cobra sus secretos. Has agotado tus oportunidades.");
        }
        if (attempts == 1) {
            feedback = "Una historia convincente no siempre es verdadera. Revisa las evidencias.";
        } else {
            // The challenge is a conjunction, so an unsatisfied theory violates at least one clue.
            for (int i = 0; i < puzzle.clues().size(); i++) {
                if (!puzzle.clues().get(i).expression().evaluate(submission.assignment())) {
                    contradiction = i;
                    break;
                }
            }
            feedback = "Tu teoría contradice la evidencia " + (contradiction + 1) + ".";
        }
        return new TurnResult(true, false, feedback);
    }

    @Override public boolean isFinished() { return outcome != RoundOutcome.PENDING; }

    @Override public int payout() {
        if (!isFinished()) throw new IllegalStateException("The Oracle round is still open");
        return 0;
    }

    /**
     * Publishes evidence, the facts to reconstruct and feedback allowed at the current attempt.
     * The action options are empty even in an active round because the frontend composes
     * a single {@link OracleAction} from all chosen values before submitting it.
     */
    @Override public RoundView view() {
        if (challenge == null) throw new IllegalStateException("The Oracle round has not started");
        var visible = new ArrayList<>(items);
        visible.add(new ViewItem("attempts-remaining", "Oportunidades", String.valueOf(MAX_ATTEMPTS - attempts),
                ViewKind.NUMBER));
        if (contradiction >= 0) {
            var clue = puzzle.clues().get(contradiction);
            visible.add(new ViewItem("contradiction", clue.text(), String.valueOf(contradiction), ViewKind.TEXT));
            visible.add(new ViewItem("contradiction-rule", "Relación", explain(clue.expression()), ViewKind.TEXT));
        }
        return new RoundView(type(), type().getDisplayName(), feedback,
                isFinished(), outcome, visible, List.of());
    }

    /** Describes the violated constraint without publishing the case's satisfying assignment. */
    private static String explain(BooleanExpression expression) {
        return switch (expression) {
            case BooleanExpression.Variable ignored -> "La evidencia exige que ese hecho ocurra.";
            case BooleanExpression.Not ignored -> "La evidencia niega ese hecho.";
            case BooleanExpression.Binary binary -> switch (binary.operator()) {
                case IMPLIES -> "Si se cumple la primera condición, también debe cumplirse la segunda.";
                case XOR -> "Debe cumplirse exactamente una de las dos condiciones.";
                case AND -> "Deben cumplirse ambas condiciones.";
                case OR -> "Debe cumplirse al menos una condición.";
                case IFF -> "Las dos condiciones deben tener el mismo valor.";
                case NOT -> throw new IllegalStateException("NOT is not a binary operator");
            };
        };
    }

    private TurnResult finish(RoundOutcome result, String message) {
        outcome = result;
        feedback = message;
        return new TurnResult(true, true, message);
    }
}
