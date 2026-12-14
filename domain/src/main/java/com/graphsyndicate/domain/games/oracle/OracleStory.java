package com.graphsyndicate.domain.games.oracle;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Random;

record OracleStory(String title, List<String> propositions) {
    private static final List<OracleStory> CASES = List.of(
            new OracleStory("La caja fuerte", List.of("la caja fuerte está abierta", "el guardia vigila el pasillo",
                    "la alarma está encendida", "el crupier tiene la llave", "la cámara está funcionando")),
            new OracleStory("El intercambio", List.of("el mensajero lleva las fichas", "la mesa está reservada",
                    "el camarero conoce la contraseña", "el contacto está en el salón", "el maletín está sellado")),
            new OracleStory("La puerta oculta", List.of("el ascensor está detenido", "el pasadizo está iluminado",
                    "la biblioteca está cerrada", "el vigilante oye la campana", "el mapa indica la salida")),
            new OracleStory("Una mano marcada", List.of("el mazo lleva una marca", "la cámara graba la mesa",
                    "el rival vio el corte", "el crupier cambió el mazo", "el supervisor conserva el registro")),
            new OracleStory("La apuesta clandestina", List.of("el salón privado está abierto", "el invitado trae el pase",
                    "la banca admite la apuesta", "el anfitrión conoce al invitado", "la puerta tiene vigilancia")),
            new OracleStory("La ficha perdida", List.of("la ficha está en la bandeja", "la caja conserva el recibo",
                    "el reloj marca medianoche", "el encargado revisó el registro", "el jugador entregó el comprobante")));

    static OracleStory forSeed(long seed) {
        return CASES.get(new Random(seed ^ 0x51A517EEL).nextInt(CASES.size()));
    }

    String proposition(String name) { return propositions.get(name.charAt(0) - 'A'); }

    String difficulty(OracleChallenge challenge) {
        var operators = EnumSet.noneOf(LogicalOperator.class);
        Shape shape = shape(challenge.formula(), operators);
        var rows = challenge.truthTable();
        long solutions = rows.stream().filter(OracleChallenge.Row::value).count();
        int complexity = shape.depth() + shape.operators() + operators.size() + (solutions * 4 <= rows.size() ? 2 : 0);
        return complexity >= 14 ? "Complejo" : complexity >= 9 ? "Intermedio" : "Introductorio";
    }

    private record Shape(int depth, int operators) {}

    private Shape shape(BooleanExpression expression, EnumSet<LogicalOperator> operators) {
        return switch (expression) {
            case BooleanExpression.Variable ignored -> new Shape(0, 0);
            case BooleanExpression.Not not -> {
                operators.add(LogicalOperator.NOT);
                Shape inner = shape(not.operand(), operators);
                yield new Shape(inner.depth() + 1, inner.operators() + 1);
            }
            case BooleanExpression.Binary binary -> {
                operators.add(binary.operator());
                Shape left = shape(binary.left(), operators);
                Shape right = shape(binary.right(), operators);
                yield new Shape(1 + Math.max(left.depth(), right.depth()), 1 + left.operators() + right.operators());
            }
        };
    }

    String describe(BooleanExpression expression) {
        return switch (expression) {
            case BooleanExpression.Variable variable -> proposition(variable.name());
            case BooleanExpression.Not not -> "no ocurre que " + clause(not.operand());
            case BooleanExpression.Binary binary -> {
                String left = clause(binary.left()), right = clause(binary.right());
                yield switch (binary.operator()) {
                    case AND -> left + " y " + right;
                    case OR -> "al menos una de estas condiciones se cumple: " + left + " / " + right;
                    case XOR -> "exactamente una de estas dos se cumple: " + left + " / " + right;
                    case IMPLIES -> "si " + left + ", entonces " + right;
                    case IFF -> left + " si y solo si " + right;
                    case NOT -> throw new IllegalStateException("Unary operator in binary expression");
                };
            }
        };
    }

    private String clause(BooleanExpression expression) {
        String text = describe(expression);
        return expression instanceof BooleanExpression.Variable ? text : "(" + text + ")";
    }

    String explain(BooleanExpression expression, Map<String, Boolean> assignment) {
        return switch (expression) {
            case BooleanExpression.Variable variable -> proposition(variable.name()) + ": "
                    + truth(expression.evaluate(assignment)) + ".";
            case BooleanExpression.Not not -> "La condición negada es " + truth(not.operand().evaluate(assignment))
                    + "; al invertirla, queda " + truth(expression.evaluate(assignment)) + ".";
            case BooleanExpression.Binary binary -> "La primera condición es " + truth(binary.left().evaluate(assignment))
                    + " y la segunda es " + truth(binary.right().evaluate(assignment)) + "; "
                    + binary.operator().getSymbol() + " da " + truth(expression.evaluate(assignment)) + ".";
        };
    }

    private String truth(boolean value) { return value ? "verdadera" : "falsa"; }
}
