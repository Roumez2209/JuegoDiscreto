package com.graphsyndicate.domain.demo;

import com.graphsyndicate.domain.table.InspectableTable;
import com.graphsyndicate.domain.table.TableFactory;
import com.graphsyndicate.domain.table.TableType;

public final class DemoTableFactory implements TableFactory {
    @Override
    public InspectableTable create(TableType type) {
        return new DemoTable(type);
    }
}
