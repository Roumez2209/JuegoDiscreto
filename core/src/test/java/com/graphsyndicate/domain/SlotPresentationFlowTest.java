package com.graphsyndicate.domain;

import com.graphsyndicate.core.session.SessionController;
import com.graphsyndicate.core.session.UiStep;
import com.graphsyndicate.domain.map.Graph;
import com.graphsyndicate.domain.map.Vertex;
import com.graphsyndicate.domain.games.slot.SlotRules;
import com.graphsyndicate.domain.table.ViewKind;
import com.graphsyndicate.domain.table.CasinoTableFactory;
import com.graphsyndicate.domain.table.TableType;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SlotPresentationFlowTest {
    @Test
    void bonusCanOpenAgainAndTakesPriorityOverReplay() {
        var api = new GameSession(new Graph(), new CasinoTableFactory(), () -> 42, origin -> true);
        var controller = new SessionController(api);
        for (int i = 0; i < 2; i++) {
            assertTrue(api.moveTo(Vertex.ROULETTE).success());
            var roulette = controller.enterRound().round();
            assertEquals(UiStep.Kind.ROUND_FINISHED, controller.act(roulette.actions().getFirst()).kind());
            assertTrue(controller.slotBonusReady());
            assertEquals(MoveStatus.ROUND_NOT_STARTED, api.moveTo(Vertex.ROULETTE).status());
            int balance = api.getTokens();
            var slot = controller.enterRound().round();
            assertEquals(TableType.SLOT, slot.table());
            var result = controller.act(slot.actions().getFirst());
            assertEquals(UiStep.Kind.ROUND_FINISHED, result.kind());
            assertEquals(balance + result.paidOut(), api.getTokens());
            assertEquals(Vertex.ROULETTE, api.getCurrentVertex());
            assertFalse(controller.slotBonusReady());
        }
    }

    @Test
    void opensTheFreeBonusAndKeepsTheSettledOrigin() {
        var api = new GameSession(new Graph(), new CasinoTableFactory(), () -> 42, vertex -> true);
        var controller = new SessionController(api);
        assertTrue(api.moveTo(Vertex.ROULETTE).success());
        var main = controller.enterRound();
        assertEquals(UiStep.Kind.ROUND_FINISHED, controller.act(main.round().actions().getFirst()).kind());
        int balance = api.getTokens();
        assertTrue(controller.slotBonusReady());
        assertEquals(Vertex.ROULETTE, controller.state().bonusOrigin());
        assertFalse(api.moveTo(Vertex.POKER).success());
        var bonus = controller.enterRound();
        assertEquals(TableType.SLOT, bonus.round().table());
        assertEquals(balance, api.getTokens());
        var spin = bonus.round().actions().getFirst();
        var result = controller.act(spin);
        assertEquals(UiStep.Kind.ROUND_FINISHED, result.kind());
        var symbols = result.round().items().stream().filter(item -> item.kind() == ViewKind.SYMBOL)
                .map(item -> item.value()).toList();
        assertEquals(3, symbols.size());
        assertTrue(SlotRules.SYMBOLS.containsAll(symbols));
        assertEquals(2, symbols.stream().distinct().count());
        assertEquals(Vertex.ROULETTE, controller.state().currentVertex());
        assertNull(controller.state().bonusOrigin());
        assertNotEquals(UiStep.Kind.ROUND_FINISHED, controller.act(spin).kind());
        assertEquals(balance + SlotRules.PAIR_PAYOUT, api.getTokens());
    }
}
