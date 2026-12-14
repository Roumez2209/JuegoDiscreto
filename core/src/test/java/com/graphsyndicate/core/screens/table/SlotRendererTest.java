package com.graphsyndicate.core.screens.table;

import com.graphsyndicate.domain.demo.DemoAction;
import com.graphsyndicate.domain.demo.DemoTableFactory;
import com.graphsyndicate.domain.table.TableType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SlotRendererTest {
    @Test
    void preservesThePublishedSymbolsInReelOrder() {
        var table = new DemoTableFactory().create(TableType.SLOT);
        table.start(0, 17);
        assertEquals(List.of("?", "?", "?"), SlotRenderer.symbols(table.view()));
        assertTrue(table.act(DemoAction.SPIN).finished());
        assertEquals(List.of("7", "BAR", "CHERRY"), SlotRenderer.symbols(table.view()));
        assertEquals(0, table.payout());
    }
}
