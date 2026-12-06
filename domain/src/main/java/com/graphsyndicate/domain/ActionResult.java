package com.graphsyndicate.domain;

import com.graphsyndicate.domain.table.RoundView;

import java.util.Objects;

/** paidOut is the gross amount credited by this action. */
public record ActionResult(ActionStatus status, String message, boolean finished, int paidOut,
                           RoundView round) {
    public ActionResult {
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(message, "message");
        if (paidOut < 0) {
            throw new IllegalArgumentException("Negative payout");
        }
    }

    public boolean accepted() {
        return status == ActionStatus.ACCEPTED;
    }
}
