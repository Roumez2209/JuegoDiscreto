package com.graphsyndicate.domain;

import com.graphsyndicate.core.session.SessionController;
import com.graphsyndicate.core.session.UiStep;
import com.graphsyndicate.domain.demo.DemoAction;
import com.graphsyndicate.domain.map.Graph;
import com.graphsyndicate.domain.map.Vertex;
import com.graphsyndicate.domain.table.ActionOption;
import com.graphsyndicate.domain.table.CasinoTableFactory;
import com.graphsyndicate.domain.table.TableType;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SlotPresentationFlowTest {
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
        var spin = new ActionOption(DemoAction.SPIN, "Girar");
        assertEquals(UiStep.Kind.ROUND_FINISHED, controller.act(spin).kind());
        assertEquals(Vertex.ROULETTE, controller.state().currentVertex());
        assertNull(controller.state().bonusOrigin());
        assertNotEquals(UiStep.Kind.ROUND_FINISHED, controller.act(spin).kind());
        assertEquals(balance, api.getTokens());
    }
}
