package com.graphsyndicate.domain.games.oracle;

import com.graphsyndicate.domain.table.PlayerAction;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/** The values chosen by the player in a single submission. */
public record OracleAction(Map<String, Boolean> assignment) implements PlayerAction {
    public OracleAction {
        assignment = Collections.unmodifiableMap(new HashMap<>(assignment));
    }
}
