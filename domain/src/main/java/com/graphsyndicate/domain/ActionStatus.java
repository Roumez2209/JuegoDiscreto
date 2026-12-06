package com.graphsyndicate.domain;

public enum ActionStatus {
    ACCEPTED,
    INVALID_ACTION,
    NO_ACTIVE_ROUND,
    REJECTED_BY_TABLE,
    TABLE_ERROR // The table failed during the action and the session restored the previous state.
}
