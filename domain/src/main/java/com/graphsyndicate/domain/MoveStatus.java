
package com.graphsyndicate.domain;

public enum MoveStatus {
    SUCCESS,
    NO_EDGE,
    INSUFFICIENT_TOKENS,
    BONUS_NOT_ALLOWED,
    INVALID_DESTINATION,
    ORACLE_LOCKED,
    ROUND_NOT_STARTED,
    ROUND_IN_PROGRESS
}
