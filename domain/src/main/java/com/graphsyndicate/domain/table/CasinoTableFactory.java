package com.graphsyndicate.domain.table;

import com.graphsyndicate.domain.games.blackjack.BlackjackTable;
import com.graphsyndicate.domain.games.oracle.OracleTable;
import com.graphsyndicate.domain.games.poker.PokerTable;
import com.graphsyndicate.domain.games.roulette.RouletteTable;
import com.graphsyndicate.domain.games.slot.SlotTable;

/** Creates a fresh implementation for each casino table. */
public final class CasinoTableFactory implements TableFactory {
    @Override public InspectableTable create(TableType type) {
        return switch (type) {
            case ROULETTE -> new RouletteTable();
            case POKER -> new PokerTable();
            case BLACKJACK -> new BlackjackTable();
            case ORACLE -> new OracleTable();
            case SLOT -> new SlotTable();
        };
    }
}
