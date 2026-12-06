package com.graphsyndicate.core.screens.table;

import com.graphsyndicate.domain.table.TableType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertSame;

class RoundRenderersTest {

    @Test
    void usesFallbackUnlessASpecializedRendererIsRegistered() {
        RoundRenderer generic = (view, skin, onAction) -> null;
        RoundRenderer poker = (view, skin, onAction) -> null;
        RoundRenderers renderers = new RoundRenderers(generic).register(TableType.POKER, poker);

        assertSame(poker, renderers.forTable(TableType.POKER));
        for (TableType type : TableType.values()) {
            if (type != TableType.POKER) {
                assertSame(generic, renderers.forTable(type));
            }
        }
    }
}
