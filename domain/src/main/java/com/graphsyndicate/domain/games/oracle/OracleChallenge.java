package com.graphsyndicate.domain.games.oracle;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** A formula and the exact variables that must be assigned to solve it. */
public record OracleChallenge(BooleanExpression formula) {
    public static final int MAX_VARIABLES = 5;

    public OracleChallenge {
        if (Objects.requireNonNull(formula, "formula").variables().size() > MAX_VARIABLES) {
            throw new IllegalArgumentException("Too many variables for an Oracle challenge");
        }
    }

    public List<String> variables() {
        return List.copyOf(formula.variables());
    }

    public enum Verdict { INVALID_ASSIGNMENT, UNSATISFIED, SATISFIED }

    public Verdict verify(Map<String, Boolean> assignment) {
        if (assignment == null || !assignment.keySet().equals(formula.variables())
                || assignment.values().stream().anyMatch(Objects::isNull)) {
            return Verdict.INVALID_ASSIGNMENT;
        }
        return formula.evaluate(assignment) ? Verdict.SATISFIED : Verdict.UNSATISFIED;
    }

    public record Row(Map<String, Boolean> assignment, boolean value) {
        public Row { assignment = Map.copyOf(assignment); }
    }

    /** Enumerates assignments by bit mask, with the first variable in the least significant bit. */
    public List<Row> truthTable() {
        List<String> names = variables();
        List<Row> rows = new ArrayList<>();
        for (int mask = 0; mask < (1 << names.size()); mask++) {
            Map<String, Boolean> assignment = new LinkedHashMap<>();
            for (int i = 0; i < names.size(); i++) {
                assignment.put(names.get(i), (mask & (1 << i)) != 0);
            }
            rows.add(new Row(assignment, formula.evaluate(assignment)));
        }
        return List.copyOf(rows);
    }
}
