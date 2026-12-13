package com.graphsyndicate.domain.table;

import com.graphsyndicate.domain.demo.DemoTableFactory;
import com.graphsyndicate.domain.games.blackjack.BlackjackTable;
import com.graphsyndicate.domain.games.oracle.OracleTable;
import com.graphsyndicate.domain.games.poker.PokerTable;
import com.graphsyndicate.domain.games.roulette.RouletteTable;

/** Registers the implemented casino tables, with the existing demo for SLOT. */
public final class CasinoTableFactory implements TableFactory {
    private final TableFactory demo = new DemoTableFactory();

    @Override public InspectableTable create(TableType type) {
        return switch (type) {
            case ROULETTE -> new RouletteTable();
            case POKER -> new PokerTable();
            case BLACKJACK -> new BlackjackTable();
            case ORACLE -> new OracleTable();
            case SLOT -> demo.create(type);
        };
    }
}
