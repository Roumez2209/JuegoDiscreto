package com.graphsyndicate.domain.games.oracle;

import org.junit.jupiter.api.Test;
import java.util.HashSet;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class OraclePuzzleTest {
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
            for (var row : rows) {
                assertEquals(row.value(), puzzle.clues().stream().allMatch(clue -> clue.expression().evaluate(row.assignment())));
            }
            assertTrue(puzzle.clues().stream().filter(clue -> clue.expression().variables().size() == 1).count()
                    < puzzle.questions().size());
        }
        assertEquals(10, scenarios.size());
    }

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
