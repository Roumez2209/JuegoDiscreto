package com.graphsyndicate.domain.games.oracle;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

import static com.graphsyndicate.domain.games.oracle.LogicalOperator.*;
import static org.junit.jupiter.api.Assertions.*;

class OracleLogicTest {
    private final BooleanExpression a = new BooleanExpression.Variable("A");
    private final BooleanExpression b = new BooleanExpression.Variable("B");

    @Test
    void evaluatesAllConnectives() {
        assertTrue(new BooleanExpression.Not(a).evaluate(Map.of("A", false)));
        assertFalse(new BooleanExpression.Not(a).evaluate(Map.of("A", true)));
        var expected = Map.of(AND, "0001", OR, "0111", XOR, "0110", IMPLIES, "1101", IFF, "1001");
        expected.forEach((operator, column) -> {
            var expression = new BooleanExpression.Binary(a, operator, b);
            for (int i = 0; i < 4; i++) {
                assertEquals(column.charAt(i) == '1', expression.evaluate(Map.of("A", i >= 2, "B", i % 2 != 0)),
                        operator + " row " + i);
            }
        });
        assertThrows(IllegalArgumentException.class, () -> new BooleanExpression.Binary(a, NOT, b));
        assertThrows(NullPointerException.class, () -> new BooleanExpression.Not(null));
        assertThrows(NullPointerException.class, () -> new BooleanExpression.Binary(a, null, b));
    }

    @Test
    void checksNestedFormulaAndDistinguishesInvalidInput() {
        var expression = new BooleanExpression.Binary(new BooleanExpression.Binary(a, AND, b), OR,
                new BooleanExpression.Not(new BooleanExpression.Variable("C")));
        var challenge = new OracleChallenge(expression);
        assertEquals("((A ∧ B) ∨ ¬C)", expression.toString());
        assertEquals(OracleChallenge.Verdict.UNSATISFIED,
                challenge.verify(Map.of("A", true, "B", false, "C", true)));
        assertEquals(OracleChallenge.Verdict.INVALID_ASSIGNMENT, challenge.verify(Map.of("A", true, "C", false)));
        assertEquals(OracleChallenge.Verdict.INVALID_ASSIGNMENT, challenge.verify(null));
        var input = new HashMap<>(Map.of("A", true, "B", true, "C", false));
        input.put("B", null);
        assertEquals(OracleChallenge.Verdict.INVALID_ASSIGNMENT, challenge.verify(input));
        assertThrows(IllegalArgumentException.class, () -> expression.evaluate(input));
        input.put("B", true);
        input.put("D", true);
        assertEquals(OracleChallenge.Verdict.INVALID_ASSIGNMENT, challenge.verify(input));
        var rows = challenge.truthTable();
        assertEquals(8, rows.size());
        assertEquals(5, rows.stream().filter(OracleChallenge.Row::value).count());
        rows.stream().filter(OracleChallenge.Row::value).forEach(row ->
                assertEquals(OracleChallenge.Verdict.SATISFIED, challenge.verify(row.assignment())));
        assertThrows(UnsupportedOperationException.class, rows::clear);
        assertThrows(UnsupportedOperationException.class, () -> rows.getFirst().assignment().clear());
        assertThrows(UnsupportedOperationException.class, () -> expression.variables().clear());
        var action = new OracleAction(input);
        input.clear();
        assertTrue(action.assignment().containsKey("B"));
        assertThrows(UnsupportedOperationException.class, () -> action.assignment().clear());
    }

    @Test
    void verifiesEveryAssignmentAcross1000Seeds() {
        var generator = new OracleChallengeGenerator();
        var distinct = new HashSet<OracleChallenge>();
        for (int seed = 0; seed < 1000; seed++) {
            var challenge = generator.generate(seed);
            assertEquals(challenge, generator.generate(seed));
            distinct.add(challenge);
            inspect(challenge);
        }
        assertTrue(distinct.size() > 500, "Distinct seeds should produce diverse formulas");
    }

    @Test
    void zeroAttemptsUsesAValidDeterministicFallback() {
        var generator = new OracleChallengeGenerator();
        var fallback = generator.generate(74, 0);
        assertEquals(fallback, generator.generate(74, 0));
        inspect(fallback);
        assertEquals(1, fallback.truthTable().stream().filter(OracleChallenge.Row::value).count());
    }

    private void inspect(OracleChallenge challenge) {
        assertTrue(challenge.variables().size() >= OracleChallengeGenerator.MIN_VARIABLES);
        assertTrue(challenge.variables().size() <= OracleChallenge.MAX_VARIABLES);
        assertTrue(depth(challenge.formula()) <= OracleChallengeGenerator.MAX_DEPTH);
        assertTrue(operators(challenge.formula()) <= OracleChallengeGenerator.MAX_OPERATORS);
        var rows = challenge.truthTable();
        assertEquals(1 << challenge.variables().size(), rows.size());
        assertEquals(rows.size(), rows.stream().map(OracleChallenge.Row::assignment).distinct().count());
        assertTrue(rows.stream().anyMatch(OracleChallenge.Row::value));
        assertTrue(rows.stream().anyMatch(row -> !row.value()));
        for (String variable : challenge.variables()) {
            // Pair actual assignments by equality on every other variable, independently of row order.
            assertTrue(rows.stream().anyMatch(row -> rows.stream().anyMatch(other ->
                    row.value() != other.value() && challenge.variables().stream()
                            .allMatch(name -> name.equals(variable)
                                    != row.assignment().get(name).equals(other.assignment().get(name))))), variable);
        }
    }

    private int depth(BooleanExpression expression) {
        return switch (expression) {
            case BooleanExpression.Variable ignored -> 0;
            case BooleanExpression.Not not -> 1 + depth(not.operand());
            case BooleanExpression.Binary binary -> 1 + Math.max(depth(binary.left()), depth(binary.right()));
        };
    }

    private int operators(BooleanExpression expression) {
        return switch (expression) {
            case BooleanExpression.Variable ignored -> 0;
            case BooleanExpression.Not not -> 1 + operators(not.operand());
            case BooleanExpression.Binary binary -> 1 + operators(binary.left()) + operators(binary.right());
        };
    }
}
