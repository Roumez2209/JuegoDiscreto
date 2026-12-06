package com.graphsyndicate.domain.demo;

import com.graphsyndicate.domain.InspectableTable;
import com.graphsyndicate.domain.TableFactory;
import com.graphsyndicate.domain.TableType;

public final class DemoTableFactory implements TableFactory {
    @Override
    public InspectableTable create(TableType type) {
        return new DemoTable(type);
    }
}
