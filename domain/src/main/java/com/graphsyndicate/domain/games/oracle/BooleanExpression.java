package com.graphsyndicate.domain.games.oracle;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/** Immutable syntax tree. Variables are reported in alphabetical order. */
public sealed interface BooleanExpression {
    Set<String> variables();

    boolean evaluate(Map<String, Boolean> assignment);

    record Variable(String name) implements BooleanExpression {
        public Variable {
            Objects.requireNonNull(name, "name");
            if (!name.matches("[A-Za-z][A-Za-z0-9_]*")) {
                throw new IllegalArgumentException("Invalid variable name: " + name);
            }
        }

        @Override public Set<String> variables() { return Set.of(name); }

        @Override public boolean evaluate(Map<String, Boolean> assignment) {
            Boolean value = Objects.requireNonNull(assignment, "assignment").get(name);
            if (value == null) throw new IllegalArgumentException("Missing boolean value for " + name);
            return value;
        }

        @Override public String toString() { return name; }
    }

    record Not(BooleanExpression operand) implements BooleanExpression {
        public Not { Objects.requireNonNull(operand, "operand"); }

        @Override public Set<String> variables() { return operand.variables(); }

        @Override public boolean evaluate(Map<String, Boolean> assignment) {
            return LogicalOperator.NOT.evaluate(operand.evaluate(assignment));
        }

        @Override public String toString() { return "¬" + operand; }
    }

    record Binary(BooleanExpression left, LogicalOperator operator, BooleanExpression right)
            implements BooleanExpression {
        public Binary {
            Objects.requireNonNull(left, "left");
            Objects.requireNonNull(right, "right");
            if (Objects.requireNonNull(operator, "operator").getArity() != 2) {
                throw new IllegalArgumentException("A binary operator is required");
            }
        }

        @Override public Set<String> variables() {
            Set<String> names = new TreeSet<>(left.variables());
            names.addAll(right.variables());
            return Collections.unmodifiableSet(names);
        }

        @Override public boolean evaluate(Map<String, Boolean> assignment) {
            return operator.evaluate(left.evaluate(assignment), right.evaluate(assignment));
        }

        @Override public String toString() { return "(" + left + " " + operator.getSymbol() + " " + right + ")"; }
    }
}
