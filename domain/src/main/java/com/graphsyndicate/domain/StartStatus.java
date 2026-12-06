package com.graphsyndicate.domain;

public enum StartStatus {
    STARTED,
    NOT_AT_TABLE,
    ROUND_ALREADY_ACTIVE,
    ROUND_ALREADY_FINISHED,
    TABLE_UNAVAILABLE,
    TABLE_ERROR // Starting the table failed and the session restored the previous state.
}
