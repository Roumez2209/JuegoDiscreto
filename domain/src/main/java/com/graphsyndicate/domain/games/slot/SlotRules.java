package com.graphsyndicate.domain.games.slot;

import java.util.List;

/** Published symbol set and paytable for the free bonus spin. */
public final class SlotRules {
    public static final List<String> SYMBOLS = List.of("7", "BAR", "CHERRY", "STAR", "BELL");
    public static final int BONUS_CHANCE_PERCENT = 20;
    public static final int PAIR_PAYOUT = 15;
    public static final int JACKPOT_PAYOUT = 60;

    private SlotRules() {
    }
}
