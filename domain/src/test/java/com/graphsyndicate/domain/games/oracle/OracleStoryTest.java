package com.graphsyndicate.domain.games.oracle;

import org.junit.jupiter.api.Test;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class OracleStoryTest {
    @Test
    void translatesEveryOperatorWithoutDiscardingParentheses() {
        var story = OracleStory.forSeed(40);
        var a = new BooleanExpression.Variable("A");
        var b = new BooleanExpression.Variable("B");
        var templates = Map.of(LogicalOperator.AND, "%s y %s", LogicalOperator.OR,
                "al menos una de estas condiciones se cumple: %s / %s", LogicalOperator.XOR,
                "exactamente una de estas dos se cumple: %s / %s", LogicalOperator.IMPLIES,
                "si %s, entonces %s", LogicalOperator.IFF, "%s si y solo si %s");
        templates.forEach((operator, template) -> assertEquals(
                template.formatted(story.proposition("A"), story.proposition("B")),
                story.describe(new BooleanExpression.Binary(a, operator, b))));
        var nested = new BooleanExpression.Not(new BooleanExpression.Binary(a, LogicalOperator.OR, b));
        assertEquals("no ocurre que (al menos una de estas condiciones se cumple: %s / %s)"
                .formatted(story.proposition("A"), story.proposition("B")), story.describe(nested));
    }

    @Test
    void publishesTheCaseAndKeepsTheSolutionOutOfTheRoundView() {
        long seed = 40;
        var table = new OracleTable();
        table.start(40, seed);
        var before = table.view();
        assertTrue(before.items().stream().anyMatch(item -> item.id().equals("narrative")));
        assertFalse(table.act(new OracleAction(Map.of())).accepted());
        assertEquals(before, table.view());
        var challenge = OraclePuzzle.generate(seed).challenge();
        var truth = challenge.truthTable();
        var solution = truth.stream().filter(OracleChallenge.Row::value).findFirst().orElseThrow();
        assertTrue(table.act(new OracleAction(solution.assignment())).finished());
        assertEquals(com.graphsyndicate.domain.table.RoundOutcome.WON, table.view().outcome());
        assertTrue(table.view().items().stream().noneMatch(item -> item.id().equals("reasoning")
                || item.id().startsWith("verdict-")));
    }
}
