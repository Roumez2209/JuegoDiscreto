package com.graphsyndicate.domain.games.oracle;

public enum LogicalOperator {

    NOT("¬", 1),
    AND("∧", 2),
    OR("∨", 2),
    XOR("⊕", 2),
    IMPLIES("→", 2),
    IFF("↔", 2);

    private final String symbol;
    private final int arity;

    LogicalOperator(String symbol, int arity) {
        this.symbol = symbol;
        this.arity = arity;
    }

    public String getSymbol() {
        return symbol;
    }

    public int getArity() {
        return arity;
    }

    public boolean evaluate(boolean... values) {
        if (values == null || values.length != arity) {
            throw new IllegalArgumentException(
                    name() + " requires " + arity + " operands"
            );
        }

        switch (this) {
            case NOT:
                return !values[0];

            case AND:
                return values[0] && values[1];

            case OR:
                return values[0] || values[1];

            case XOR:
                return values[0] ^ values[1];

            case IMPLIES:
                return !values[0] || values[1];

            case IFF:
                return values[0] == values[1];

            default:
                throw new IllegalStateException(
                        "Unknown logical operator: " + this
                );
        }
    }
}
