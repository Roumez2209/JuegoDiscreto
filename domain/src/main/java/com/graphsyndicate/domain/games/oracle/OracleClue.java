package com.graphsyndicate.domain.games.oracle;

import java.util.Objects;

public final class OracleClue {

    private final LogicalOperator operator;
    private final int[] operands;

    public OracleClue(LogicalOperator operator, int... operands) {
        this.operator = Objects.requireNonNull(operator, "operator");

        Objects.requireNonNull(operands, "operands");

        if (operands.length != operator.getArity()) {
            throw new IllegalArgumentException(
                    "Invalid number of operands"
            );
        }

        for (int operand : operands) {
            if (operand < 0) {
                throw new IllegalArgumentException(
                        "Card index cannot be negative"
                );
            }
        }

        this.operands = operands.clone();
    }

    public LogicalOperator getOperator() {
        return operator;
    }

    public int[] getOperands() {
        return operands.clone();
    }

    public boolean evaluate(boolean[] cards) {
        Objects.requireNonNull(cards, "cards");

        boolean[] values = new boolean[operands.length];

        for (int i = 0; i < operands.length; i++) {
            int index = operands[i];

            if (index >= cards.length) {
                throw new IllegalArgumentException(
                        "Card index out of bounds"
                );
            }

            values[i] = cards[index];
        }

        return operator.evaluate(values);
    }

    public String toExpression() {
        if (operator.getArity() == 1) {
            return operator.getSymbol() + getCardName(operands[0]);
        }

        return getCardName(operands[0])
                + " " + operator.getSymbol() + " "
                + getCardName(operands[1]);
    }

    private String getCardName(int index) {
        return String.valueOf((char) ('A' + index));
    }
}