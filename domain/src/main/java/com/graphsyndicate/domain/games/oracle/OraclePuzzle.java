package com.graphsyndicate.domain.games.oracle;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static com.graphsyndicate.domain.games.oracle.LogicalOperator.*;

public record OraclePuzzle(long seed, String id, String title, String introduction,
                           List<String> questions, List<Statement> clues, String reasoning) {
    public static final String OBJECTIVE = "Descubre qué ocurrió. Todas las pistas deben cumplirse.";

    public record Statement(BooleanExpression expression, String text) {}

    public OraclePuzzle {
        questions = List.copyOf(questions);
        clues = List.copyOf(clues);
    }

    public OracleChallenge challenge() {
        return new OracleChallenge(clues.stream().map(Statement::expression)
                .reduce((left, right) -> new BooleanExpression.Binary(left, AND, right)).orElseThrow());
    }

    public String difficulty() {
        return switch (questions.size()) {
            case 3 -> "Introductorio";
            case 4 -> "Intermedio";
            default -> "Complejo";
        };
    }

    private record Scenario(String title, String intro, List<String> facts) {
        Scenario(String title, String intro, String... facts) { this(title, intro, List.of(facts)); }
    }

    private static final List<Scenario> CASES = List.of(
            new Scenario("La caja fuerte", "El supervisor recibió una denuncia sobre la caja fuerte. Reconstruye lo sucedido.",
                    "el guardia estaba distraído", "el crupier tomó la llave", "la caja fuerte se abrió",
                    "la alarma estaba encendida", "la cámara grabó la puerta"),
            new Scenario("El crupier mentiroso", "El supervisor coteja los testimonios sobre el cambio de turno.",
                    "el crupier mintió", "la gerente revisó el turno", "el relevo llegó a tiempo",
                    "la caja quedó sellada", "el supervisor firmó el acta"),
            new Scenario("La carta desaparecida", "Falta una carta antes de abrir la mesa.",
                    "la reina seguía en la baraja", "el crupier revisó la bandeja", "el rival vio la carta",
                    "la cámara registró el reparto", "la carta cayó al suelo"),
            new Scenario("El robo de fichas", "El recuento de medianoche dejó un faltante.",
                    "la cajera contó las fichas", "el guardia vio la bolsa", "el gerente cerró la caja",
                    "la bolsa salió del salón", "la cámara grabó la salida"),
            new Scenario("La habitación prohibida", "Alguien dejó huellas frente a la puerta privada.",
                    "el pasillo estaba iluminado", "la puerta quedó abierta", "el invitado entró",
                    "el guardia oyó el cerrojo", "la encargada conservó la llave"),
            new Scenario("El guardia sospechoso", "El registro de vigilancia tiene una hora sin firmar.",
                    "el guardia salió del puesto", "la puerta lateral quedó abierta", "la jefa llamó al relevo",
                    "la radio estaba encendida", "el relevo anotó la hora"),
            new Scenario("La última apuesta", "Hay dos versiones sobre el cierre de la mesa.",
                    "la banca aceptó la apuesta", "el jugador entregó las fichas", "el crupier cerró la mesa",
                    "la testigo vio la jugada", "la cajera archivó el recibo"),
            new Scenario("La baraja manipulada", "El supervisor investiga unas marcas en el mazo.",
                    "el mazo tenía marcas", "el crupier cambió la baraja", "el rival vio el corte",
                    "la cámara grabó la mesa", "el supervisor guardó el mazo"),
            new Scenario("El invitado misterioso", "Una visita quedó sin registrar en el salón.",
                    "el invitado trajo un pase", "la portera leyó el nombre", "el anfitrión recibió al invitado",
                    "la puerta lateral estaba abierta", "la cámara captó el rostro"),
            new Scenario("El secreto del casino", "El inventario menciona un plano que nadie recuerda haber visto.",
                    "el plano estaba en el archivo", "la gerente abrió el cajón", "el guardia vio el plano",
                    "el archivador quedó sellado", "la cámara grabó el despacho"));

    public static OraclePuzzle generate(long seed) {
        if (seed == 0) return safe();
        var random = new Random(seed ^ Long.rotateLeft(seed, 31));
        int scenario = random.nextInt(CASES.size());
        var story = CASES.get(scenario);
        int size = 3 + random.nextInt(3);
        var order = new ArrayList<Integer>();
        for (int i = 0; i < size; i++) order.add(i);
        java.util.Collections.shuffle(order, random);
        var facts = order.stream().map(story.facts()::get).toList();
        var literals = new ArrayList<BooleanExpression>();
        var phrases = new ArrayList<String>();
        for (int i = 0; i < size; i++) {
            boolean positive = random.nextBoolean();
            literals.add(literal(i, positive));
            phrases.add(positive ? facts.get(i) : negative(facts.get(i)));
        }
        var clues = new ArrayList<Statement>();
        clues.add(new Statement(literals.getFirst(), sentence(phrases.getFirst())));
        for (int i = 1; i < size; i++) {
            boolean either = random.nextBoolean();
            var previous = literals.get(i - 1);
            var current = literals.get(i);
            String left = phrases.get(i - 1);
            String right = phrases.get(i);
            clues.add(either
                    ? new Statement(new BooleanExpression.Binary(previous, XOR, literal(i, current instanceof BooleanExpression.Not)),
                            sentence(left + " o " + opposite(facts.get(i), current) + ", pero no ambas cosas"))
                    : new Statement(new BooleanExpression.Binary(previous, IMPLIES, current),
                            sentence("si " + left + ", " + right)));
        }
        java.util.Collections.shuffle(clues, random);
        return new OraclePuzzle(seed, scenario + "-" + seed, story.title(), story.intro(),
                facts.stream().map(fact -> "¿" + fact + "?").toList(), clues,
                "Parte del hecho confirmado y aplica cada relación en cadena. " + sentence(String.join(", luego ", phrases)));
    }

    private static OraclePuzzle safe() {
        var story = CASES.getFirst();
        var a = literal(0, true);
        var b = literal(1, true);
        var c = literal(2, true);
        var d = literal(3, true);
        return new OraclePuzzle(0, "caja-fuerte-0", story.title(), story.intro(),
                story.facts().subList(0, 4).stream().map(fact -> "¿" + fact + "?").toList(), List.of(
                new Statement(new BooleanExpression.Binary(a, IMPLIES, b), "Si el guardia estaba distraído, el crupier tomó la llave."),
                new Statement(new BooleanExpression.Binary(b, IMPLIES, c), "Si el crupier tomó la llave, la caja fuerte se abrió."),
                new Statement(c, "La caja fuerte se abrió."),
                new Statement(new BooleanExpression.Binary(a, XOR, d), "El guardia estaba distraído o la alarma estaba encendida, pero no ambas cosas."),
                new Statement(new BooleanExpression.Not(d), "La alarma no estaba encendida.")),
                "Como la alarma estaba apagada, el guardia estaba distraído. Eso implica que el crupier tomó la llave y abrió la caja.");
    }

    private static BooleanExpression literal(int index, boolean positive) {
        var variable = new BooleanExpression.Variable(String.valueOf((char) ('A' + index)));
        return positive ? variable : new BooleanExpression.Not(variable);
    }

    private static String opposite(String fact, BooleanExpression expression) {
        return expression instanceof BooleanExpression.Not ? fact : negative(fact);
    }

    private static String negative(String fact) {
        for (String subject : List.of("el ", "la ")) {
            if (!fact.startsWith(subject)) continue;
            String[] words = fact.split(" ");
            int verb = (words[2].equals("fuerte") || words[2].equals("lateral")) ? 3 : 2;
            var tokens = new ArrayList<>(List.of(words));
            tokens.add(verb, "no");
            return String.join(" ", tokens);
        }
        throw new IllegalArgumentException("Missing subject: " + fact);
    }

    private static String sentence(String text) {
        return Character.toUpperCase(text.charAt(0)) + text.substring(1) + ".";
    }
}
