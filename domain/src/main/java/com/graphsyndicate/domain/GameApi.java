package com.graphsyndicate.domain;

import com.graphsyndicate.domain.table.PlayerAction;
import com.graphsyndicate.domain.table.RoundView;

import com.graphsyndicate.domain.map.Vertex;

import java.util.List;

/** Session operations available to the frontend. */
public interface GameApi {
    GameState getState();

    GameStatus getGameStatus();

    List<MoveOption> getAvailableMoves();

    MoveResult moveTo(Vertex destination);

    RoundPhase getRoundPhase();

    /** Starts the paid round with a seed chosen by the session. */
    StartResult startRound();

    ActionResult playAction(PlayerAction action);

    /** Returns the current or last finished round view, or null before a round starts. */
    RoundView getRoundView();
}
