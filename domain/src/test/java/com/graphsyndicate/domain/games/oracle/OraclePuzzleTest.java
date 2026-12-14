package com.graphsyndicate.domain.games.oracle;

import org.junit.jupiter.api.Test;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Checks seeded narratives and their logical constraints against the full truth table. */
class OraclePuzzleTest {
    /** Verifies reproducibility, unique solutions and agreement between clues and formulas. */
    @Test
    void validatesOneThousandSeededPuzzlesExhaustively() {
        var scenarios = new HashSet<String>();
        for (long seed = 0; seed < 1000; seed++) {
            var puzzle = OraclePuzzle.generate(seed);
            var challenge = puzzle.challenge();
            scenarios.add(puzzle.title());
            assertEquals(puzzle, OraclePuzzle.generate(seed));
            assertTrue(puzzle.clues().size() >= 3 && puzzle.clues().size() <= 6);
            assertTrue(puzzle.questions().size() >= 3 && puzzle.questions().size() <= 5);
            assertEquals(puzzle.questions().size(), challenge.variables().size());
            assertTrue(puzzle.clues().stream().allMatch(clue -> clue.expression().variables().size() <= 2
                    && clue.text().length() < 145 && !clue.text().contains("(")));
            var rows = challenge.truthTable();
            var solutions = rows.stream().filter(OracleChallenge.Row::value).toList();
            assertEquals(1, solutions.size(), "Seed " + seed);
            for (String variable : challenge.variables()) {
                var changed = new HashMap<>(solutions.getFirst().assignment());
                changed.compute(variable, (key, value) -> !value);
                assertEquals(OracleChallenge.Verdict.UNSATISFIED, challenge.verify(changed));
            }
            for (var row : rows) {
                if (seed != 0) {
                    for (var clue : puzzle.clues()) {
                        assertEquals(clue.expression().evaluate(row.assignment()),
                                readNarrative(puzzle, clue.text(), row.assignment()), clue.text());
                    }
                }
                assertEquals(row.value(), puzzle.clues().stream().allMatch(clue -> clue.expression().evaluate(row.assignment())));
            }
            assertTrue(puzzle.clues().stream().filter(clue -> clue.expression().variables().size() == 1).count()
                    < puzzle.questions().size());
        }
        assertEquals(10, scenarios.size());
    }

    /** Interprets clue wording independently of the expression stored by the generator. */
    private boolean readNarrative(OraclePuzzle puzzle, String text, Map<String, Boolean> assignment) {
        String sentence = text.substring(0, text.length() - 1).toLowerCase(Locale.ROOT);
        if (sentence.startsWith("si ")) {
            var clauses = sentence.substring(3).split(", ", 2);
            return !readFact(puzzle, clauses[0], assignment) || readFact(puzzle, clauses[1], assignment);
        }
        if (sentence.endsWith(", pero no ambas cosas")) {
            var clauses = sentence.substring(0, sentence.indexOf(", pero no ambas cosas")).split(" o ", 2);
            return readFact(puzzle, clauses[0], assignment) != readFact(puzzle, clauses[1], assignment);
        }
        return readFact(puzzle, sentence, assignment);
    }

    /** Resolves a positive or negated phrase against the matching question's variable. */
    private boolean readFact(OraclePuzzle puzzle, String text, Map<String, Boolean> assignment) {
        boolean negated = text.contains(" no ");
        String affirmative = text.replace(" no ", " ");
        int index = puzzle.questions().indexOf("¿" + affirmative + "?");
        assertTrue(index >= 0, "Unknown fact: " + text);
        return assignment.get(String.valueOf((char) ('A' + index))) != negated;
    }

    /** Pins the authored safe scenario and its intended solution. */
    @Test
    void safeUsesTheSpecifiedEvidenceAndSolution() {
        var puzzle = OraclePuzzle.generate(0);
        assertEquals("La caja fuerte", puzzle.title());
        assertEquals(java.util.List.of("(A → B)", "(B → C)", "C", "(A ⊕ D)", "¬D"),
                puzzle.clues().stream().map(clue -> clue.expression().toString()).toList());
        assertEquals(OracleChallenge.Verdict.SATISFIED,
                puzzle.challenge().verify(Map.of("A", true, "B", true, "C", true, "D", false)));
    }
}
