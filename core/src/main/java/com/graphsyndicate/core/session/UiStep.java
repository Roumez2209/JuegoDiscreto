package com.graphsyndicate.core.session;

import com.graphsyndicate.domain.table.RoundView;

import java.util.Objects;

/**
 * What a screen must do after a request to the session. It only carries data that the session
 * returned; the frontend never computes balances or outcomes.
 *
 * @param kind    next UI step
 * @param message text to display, as returned by the session (may be null)
 * @param round   round view to draw (null when there is none)
 * @param paidOut gross payout credited by the session, or {@link #UNKNOWN_PAYOUT}
 */
public record UiStep(Kind kind, String message, RoundView round, int paidOut) {

    public static final int UNKNOWN_PAYOUT = -1;

    public enum Kind {
        /** A move was accepted and paid: open the table screen. */
        OPEN_TABLE,
        /** Draw the given round view. */
        SHOW_ROUND,
        /** The round finished: draw the final view and its result. */
        ROUND_FINISHED,
        /** The request was rejected; keep the current screen and show the message. */
        STAY,
        /** Nothing to show at the table (or the table failed): go back to the map. */
        RETURN_TO_MAP
    }

    public UiStep {
        Objects.requireNonNull(kind, "kind");
    }

    static UiStep openTable(String message) {
        return new UiStep(Kind.OPEN_TABLE, message, null, UNKNOWN_PAYOUT);
    }

    static UiStep showRound(RoundView round, String message) {
        return new UiStep(Kind.SHOW_ROUND, message, Objects.requireNonNull(round, "round"), UNKNOWN_PAYOUT);
    }

    static UiStep finished(RoundView round, String message, int paidOut) {
        return new UiStep(Kind.ROUND_FINISHED, message, Objects.requireNonNull(round, "round"), paidOut);
    }

    static UiStep stay(String message, RoundView round) {
        return new UiStep(Kind.STAY, message, round, UNKNOWN_PAYOUT);
    }

    static UiStep returnToMap(String message) {
        return new UiStep(Kind.RETURN_TO_MAP, message, null, UNKNOWN_PAYOUT);
    }
}
