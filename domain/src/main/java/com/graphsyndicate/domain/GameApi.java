package com.graphsyndicate.domain;

import java.util.List;

/** Session operations available to the frontend. */
public interface GameApi {
    GameState getState();

    GameStatus getGameStatus();

    List<MoveOption> getAvailableMoves();

    MoveResult moveTo(Vertex destination);

    RoundPhase getRoundPhase();

    StartResult startRound(long seed);

    ActionResult playAction(PlayerAction action);

    /** Returns the current or last finished round view, or null before a round starts. */
    RoundView getRoundView();
}
