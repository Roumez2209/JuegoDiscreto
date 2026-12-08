package com.graphsyndicate.core.screens;

import com.graphsyndicate.core.session.SessionController;
import com.graphsyndicate.core.session.UiStep;
import com.graphsyndicate.domain.GameState;
import com.graphsyndicate.domain.MoveOption;
import com.graphsyndicate.domain.MoveStatus;

/** Owns one map confirmation through the handoff to the dealer. */
final class MapTravel {

    record Arrival(GameState before, GameState confirmed) {
        int charged() {
            return before.tokens() - confirmed.tokens();
        }
    }

    private boolean locked;
    private Arrival arrival;

    boolean locked() {
        return locked;
    }

    MoveStatus request(SessionController session, MoveOption option) {
        if (locked) {
            return null;
        }
        locked = true;
        try {
            GameState before = session.state();
            UiStep step = session.move(option);
            if (step.kind() == UiStep.Kind.OPEN_TABLE) {
                arrival = new Arrival(before, session.state());
            }
            return session.lastMoveStatus();
        } finally {
            if (arrival == null) {
                locked = false;
            }
        }
    }

    Arrival finish() {
        Arrival confirmed = arrival;
        arrival = null;
        return confirmed;
    }

    Arrival arrival() {
        return arrival;
    }
}
