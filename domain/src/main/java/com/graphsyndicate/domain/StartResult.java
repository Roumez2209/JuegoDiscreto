package com.graphsyndicate.domain;

import com.graphsyndicate.domain.table.RoundView;

import java.util.Objects;

public record StartResult(StartStatus status, String message, RoundView round) {
    public StartResult {
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(message, "message");
    }

    public boolean success() {
        return status == StartStatus.STARTED;
    }
}
