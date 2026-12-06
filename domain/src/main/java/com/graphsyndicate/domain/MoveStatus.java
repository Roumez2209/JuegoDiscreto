
package com.graphsyndicate.domain;

// The frontend uses these codes to tell what happened when the player tried to move.
public enum MoveStatus {
    SUCCESS, // The move was accepted and the round is ready to start.
    NO_EDGE, // There is no edge to the selected destination.
    INSUFFICIENT_TOKENS, // The player cannot afford the entry fee.
    BONUS_NOT_ALLOWED, // The player tried to choose SLOT as a destination.
    INVALID_DESTINATION, // The request did not include a destination.
    ORACLE_LOCKED, // The player still has to finish a round at one or more of the tables required by Oracle.
    ROUND_NOT_STARTED, // The current round is already paid for and is still waiting to start.
    ROUND_IN_PROGRESS, // The player has to finish the active round before moving.
    TABLE_UNAVAILABLE, // The factory has no table for this destination.
    TABLE_ERROR // The factory or the table type check failed before charging the entry.
}
