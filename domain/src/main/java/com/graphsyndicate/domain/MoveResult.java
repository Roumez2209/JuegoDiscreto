
package com.graphsyndicate.domain;

public record MoveResult(
        MoveStatus status,
        String message
) {
    public boolean success() {
        return status == MoveStatus.SUCCESS;
    }
}
