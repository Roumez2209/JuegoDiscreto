package com.graphsyndicate.domain.games.oracle;

import com.graphsyndicate.domain.games.oracle.BooleanExpression.Binary;
import com.graphsyndicate.domain.games.oracle.BooleanExpression.Not;
import com.graphsyndicate.domain.games.oracle.BooleanExpression.Variable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public final class OracleChallengeGenerator {
    public static final int MIN_VARIABLES = 3;
    public static final int MAX_DEPTH = 4;
    // A tree of depth four and arity at most two has at most 1 + 2 + 4 + 8 operator nodes.
    public static final int MAX_OPERATORS = (1 << MAX_DEPTH) - 1;
    public static final int MAX_ATTEMPTS = 100;
    private static final List<LogicalOperator> BINARY = List.of(LogicalOperator.AND, LogicalOperator.OR,
            LogicalOperator.XOR, LogicalOperator.IMPLIES, LogicalOperator.IFF);

    public OracleChallenge generate(long seed) {
        return generate(seed, MAX_ATTEMPTS);
    }

    OracleChallenge generate(long seed, int attempts) {
        Random random = new Random(seed);
        int count = MIN_VARIABLES + random.nextInt(OracleChallenge.MAX_VARIABLES - MIN_VARIABLES + 1);
        List<Variable> variables = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            variables.add(new Variable(String.valueOf((char) ('A' + i))));
        }
        for (int i = 0; i < attempts; i++) {
            Collections.shuffle(variables, random);
            OracleChallenge candidate = new OracleChallenge(build(variables, MAX_DEPTH, random));
            var rows = candidate.truthTable();
            long solutions = rows.stream().filter(OracleChallenge.Row::value).count();
            if (!rows.getFirst().value() && !rows.getLast().value() && solutions <= rows.size() / 2
                    && isSensitive(rows)) return candidate;
        }
        BooleanExpression fallback = variables.getFirst();
        for (Variable variable : variables.subList(1, count)) {
            fallback = new Binary(fallback, LogicalOperator.AND,
                    variable.equals(variables.getLast()) ? new Not(variable) : variable);
        }
        return new OracleChallenge(fallback);
    }

    private BooleanExpression build(List<Variable> variables, int depth, Random random) {
        if (depth == 0) return variables.getFirst();

        int capacity = 1 << (depth - 1);
        if (variables.size() <= capacity && random.nextBoolean()) {
            return new Not(build(variables, depth - 1, random));
        }
        if (variables.size() == 1) return variables.getFirst();

        int first = Math.max(1, variables.size() - capacity);
        int last = Math.min(capacity, variables.size() - 1);
        int split = first + random.nextInt(last - first + 1);
        return new Binary(build(variables.subList(0, split), depth - 1, random),
                BINARY.get(random.nextInt(BINARY.size())),
                build(variables.subList(split, variables.size()), depth - 1, random));
    }

    private boolean isSensitive(List<OracleChallenge.Row> rows) {
        for (int bit = 1; bit < rows.size(); bit <<= 1) {
            boolean influences = false;
            for (int mask = 0; mask < rows.size(); mask++) {
                if (rows.get(mask).value() != rows.get(mask ^ bit).value()) {
                    influences = true;
                    break;
                }
            }
            // A change also witnesses one true row and one false row.
            if (!influences) return false;
        }
        return true;
    }
}
