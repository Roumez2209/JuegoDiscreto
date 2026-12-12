package com.graphsyndicate.domain;

import com.graphsyndicate.domain.demo.DemoAction;
import com.graphsyndicate.domain.demo.DemoTableFactory;
import com.graphsyndicate.domain.games.blackjack.*;
import com.graphsyndicate.domain.games.poker.*;
import com.graphsyndicate.domain.map.Graph;
import com.graphsyndicate.domain.map.Vertex;
import com.graphsyndicate.domain.table.*;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import static org.junit.jupiter.api.Assertions.*;

class BlackjackTableTest {
    private int score(Rank... ranks) {
        return BlackjackRules.score(Arrays.stream(ranks).map(rank -> new PokerCard(rank, Suit.CLUBS)).toList());
    }

    @Test void adjustsOnlyAsManyAcesAsNecessary() {
        for (Rank rank : Rank.values()) {
            assertEquals(rank == Rank.ACE ? 11 : Math.min(rank.getValue(), 10), score(rank));
        }
        assertEquals(21, score(Rank.ACE, Rank.KING));
        assertEquals(13, score(Rank.ACE, Rank.ACE, Rank.ACE, Rank.TEN));
        assertEquals(21, score(Rank.ACE, Rank.ACE, Rank.NINE));
        assertEquals(22, score(Rank.TEN, Rank.QUEEN, Rank.TWO));
    }

    @Test void hittingUpdatesThePlayerWithoutExposingTheHoleCard() {
        var first = new BlackjackTable();
        var copy = new BlackjackTable();
        first.start(20, 1);
        copy.start(20, 1);
        assertEquals(copy.view(), first.view());
        assertEquals("HIDDEN", value(first.view(), "dealer.card.1"));
        assertEquals("10", value(first.view(), "dealer.score"));
        var before = first.view();
        assertFalse(first.act(PokerAction.FOLD).accepted());
        assertEquals(before, first.view());
        assertTrue(first.act(BlackjackAction.HIT).accepted());
        assertEquals("21", value(first.view(), "player.score"));
        assertEquals(List.of(BlackjackAction.STAND), first.view().actions().stream().map(ActionOption::action).toList());
        assertFalse(first.act(BlackjackAction.HIT).accepted());
        assertEquals("HIDDEN", value(first.view(), "dealer.card.1"));
    }

    @Test void naturalPaysAnOrdinaryWinAfterStanding() {
        var table = new BlackjackTable();
        table.start(20, 22);
        assertFalse(table.isFinished());
        assertEquals("21", value(table.view(), "player.score"));
        assertFalse(table.act(BlackjackAction.HIT).accepted());
        assertTrue(table.act(BlackjackAction.STAND).finished());
        assertEquals(RoundOutcome.WON, table.view().outcome());
        assertEquals(40, table.payout());
    }

    @Test void dealerStandsOnSoftSeventeen() {
        var table = new BlackjackTable();
        table.start(20, 5);
        table.act(BlackjackAction.STAND);
        assertEquals("17", value(table.view(), "dealer.score"));
        assertTrue(table.view().items().stream().noneMatch(i -> i.id().equals("dealer.card.2")));
    }

    @ParameterizedTest
    @CsvSource({"15,STAND,WON,40,22", "29,STAND,DRAW,20,18", "0,STAND,LOST,0,19", "11,HIT,LOST,0,17"})
    void sessionSettlesTheKnownDealOnce(long seed, BlackjackAction action, RoundOutcome outcome, int payout, int house) {
        var demo = new DemoTableFactory();
        var session = new GameSession(new Graph(), type -> type == TableType.BLACKJACK
                ? new BlackjackTable() : demo.create(type), () -> seed);
        assertNotEquals(MoveStatus.SUCCESS, session.moveTo(Vertex.BLACKJACK).status());
        session.moveTo(Vertex.ROULETTE);
        session.startRound();
        session.playAction(DemoAction.BET_RED);
        int balance = session.getState().tokens();
        assertEquals(MoveStatus.SUCCESS, session.moveTo(Vertex.BLACKJACK).status());
        session.startRound();
        var result = session.playAction(action);
        assertEquals(outcome, result.round().outcome());
        assertEquals(payout, result.paidOut());
        assertEquals(balance - 20 + payout, session.getState().tokens());
        assertEquals(Integer.toString(house), value(result.round(), "dealer.score"));
        var cards = result.round().items().stream().filter(i -> i.kind() == ViewKind.CARD).map(ViewItem::value).toList();
        assertFalse(cards.contains("HIDDEN"));
        assertEquals(cards.size(), cards.stream().distinct().count());
        var settled = session.getState();
        assertTrue(settled.playedTables().contains(Vertex.BLACKJACK));
        assertFalse(session.playAction(action).accepted());
        assertEquals(settled, session.getState());
        assertNotEquals(MoveStatus.SUCCESS, session.moveTo(Vertex.POKER).status());
        assertNotEquals(MoveStatus.SUCCESS, session.moveTo(Vertex.ORACLE).status());
    }

    @Test void oracleOpensOnlyAfterTheThirdRequiredRound() {
        var demo = new DemoTableFactory();
        var session = new GameSession(new Graph(), type -> type == TableType.BLACKJACK
                ? new BlackjackTable() : demo.create(type), () -> 15L);
        for (Vertex stop : List.of(Vertex.ROULETTE, Vertex.POKER, Vertex.ROULETTE, Vertex.BLACKJACK)) {
            assertEquals(MoveStatus.SUCCESS, session.moveTo(stop).status());
            session.startRound();
            if (stop == Vertex.BLACKJACK) {
                assertFalse(session.getState().playedTables().contains(Vertex.BLACKJACK));
                assertNotEquals(MoveStatus.SUCCESS, session.moveTo(Vertex.ORACLE).status());
                session.playAction(BlackjackAction.STAND);
            } else {
                session.playAction(session.getRoundView().actions().getFirst().action());
            }
        }
        assertEquals(MoveStatus.SUCCESS, session.moveTo(Vertex.ORACLE).status());
    }

    private static String value(RoundView view, String id) {
        return view.items().stream().filter(item -> item.id().equals(id)).findFirst().orElseThrow().value();
    }
}
