package com.graphsyndicate.core.screens;

import com.graphsyndicate.core.session.SessionController;
import com.graphsyndicate.core.session.UiStep;
import com.graphsyndicate.domain.GameState;
import com.graphsyndicate.domain.MoveOption;
import com.graphsyndicate.domain.MoveStatus;
import com.graphsyndicate.domain.RoundPhase;

/** Owns one move confirmation through the handoff to the dealer. */
public final class MapTravel {

    public record Arrival(GameState before, GameState confirmed) {
        public int charged() {
            return before.tokens() - confirmed.tokens();
        }
    }

    private boolean locked;
    private Arrival arrival;

    public boolean locked() {
        return locked;
    }

    public MoveStatus request(SessionController session, MoveOption option) {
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

    public Arrival finish() {
        Arrival confirmed = arrival;
        arrival = null;
        return confirmed;
    }

    public static MoveOption repeatOption(SessionController session) {
        if (session.roundPhase() != RoundPhase.FINISHED) return null;
        var current = session.state().currentVertex();
        return session.availableMoves().stream().filter(option -> option.destination() == current)
                .findFirst().orElse(null);
    }

    Arrival arrival() {
        return arrival;
    }
}
