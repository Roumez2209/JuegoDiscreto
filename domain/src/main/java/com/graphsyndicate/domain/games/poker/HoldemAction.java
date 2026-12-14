package com.graphsyndicate.domain.games.poker;

import com.graphsyndicate.domain.table.PlayerAction;
import java.util.Objects;

/** BET and RAISE specify the player's total contribution on this street. */
public record HoldemAction(Kind kind, int amount) implements PlayerAction {
    public enum Kind { CHECK, CALL, BET, RAISE, FOLD, ALL_IN }

    public HoldemAction {
        Objects.requireNonNull(kind);
    }

    public HoldemAction(Kind kind) { this(kind, 0); }
}
