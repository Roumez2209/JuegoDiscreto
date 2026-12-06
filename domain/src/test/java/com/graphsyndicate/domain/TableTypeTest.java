package com.graphsyndicate.domain;

import com.graphsyndicate.domain.table.TableType;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TableTypeTest {
    @Test
    void everyTypeHasDisplayName() {
        for (TableType t : TableType.values()) {
            assertFalse(t.getDisplayName().isBlank(), t.name());
        }
    }
}