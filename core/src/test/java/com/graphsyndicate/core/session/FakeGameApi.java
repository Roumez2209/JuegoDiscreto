package com.graphsyndicate.core.session;

import com.graphsyndicate.domain.ActionResult;
import com.graphsyndicate.domain.GameApi;
import com.graphsyndicate.domain.GameState;
import com.graphsyndicate.domain.GameStatus;
import com.graphsyndicate.domain.MoveOption;
import com.graphsyndicate.domain.MoveResult;
import com.graphsyndicate.domain.table.PlayerAction;
import com.graphsyndicate.domain.RoundPhase;
import com.graphsyndicate.domain.table.RoundView;
import com.graphsyndicate.domain.StartResult;
import com.graphsyndicate.domain.map.Vertex;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Scriptable GameApi: returns preset results and records the calls received. */
final class FakeGameApi implements GameApi {

    RoundPhase phase = RoundPhase.NONE;
    RoundView view;
    MoveResult moveResult;
    StartResult startResult;
    ActionResult actionResult;

    final List<Vertex> moves = new ArrayList<>();
    final List<PlayerAction> actions = new ArrayList<>();
    int startCalls;

    @Override
    public GameState getState() {
        return new GameState(Vertex.START, 50, Set.of(), null, 0);
    }

    @Override
    public GameStatus getGameStatus() {
        return GameStatus.IN_PROGRESS;
    }

    @Override
    public List<MoveOption> getAvailableMoves() {
        return List.of();
    }

    @Override
    public MoveResult moveTo(Vertex destination) {
        moves.add(destination);
        return moveResult;
    }

    @Override
    public RoundPhase getRoundPhase() {
        return phase;
    }

    @Override
    public StartResult startRound() {
        startCalls++;
        return startResult;
    }

    @Override
    public ActionResult playAction(PlayerAction action) {
        actions.add(action);
        return actionResult;
    }

    @Override
    public RoundView getRoundView() {
        return view;
    }
}
