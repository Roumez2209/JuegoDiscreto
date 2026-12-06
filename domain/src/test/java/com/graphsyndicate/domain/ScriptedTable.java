package com.graphsyndicate.domain;

import com.graphsyndicate.domain.table.ActionOption;
import com.graphsyndicate.domain.table.InspectableTable;
import com.graphsyndicate.domain.table.PlayerAction;
import com.graphsyndicate.domain.table.RoundOutcome;
import com.graphsyndicate.domain.table.RoundView;
import com.graphsyndicate.domain.table.TableType;
import com.graphsyndicate.domain.table.TurnResult;

import java.util.List;

/** A deterministic table for testing the session with controlled turns and payouts. */
class ScriptedTable implements InspectableTable {
    enum Action implements PlayerAction {
        ADVANCE
    }

    private final TableType type;
    private final int actionsToFinish;
    private final int paidOut;
    private final RoundOutcome outcome;
    private int turns;

    int startCalls;
    int receivedStake;
    long receivedSeed;
    PlayerAction lastAction;
    int payoutCalls;

    ScriptedTable(TableType type, int actionsToFinish, int paidOut, RoundOutcome outcome) {
        this.type = type;
        this.actionsToFinish = actionsToFinish;
        this.paidOut = paidOut;
        this.outcome = outcome;
    }

    @Override
    public TableType type() {
        return type;
    }

    @Override
    public void start(int stake, long seed) {
        startCalls++;
        receivedStake = stake;
        receivedSeed = seed;
    }

    @Override
    public boolean isFinished() {
        return turns == actionsToFinish;
    }

    @Override
    public int payout() {
        if (!isFinished()) {
            throw new IllegalStateException("Cannot pay an open round");
        }
        payoutCalls++;
        return paidOut;
    }

    @Override
    public TurnResult act(PlayerAction action) {
        if (startCalls == 0 || isFinished() || action != Action.ADVANCE) {
            return new TurnResult(false, isFinished(), "Action unavailable");
        }
        lastAction = action;
        turns++;
        return new TurnResult(true, isFinished(), "Action accepted");
    }

    @Override
    public RoundView view() {
        List<ActionOption> actions = isFinished() ? List.of() : List.of(new ActionOption(Action.ADVANCE, "Advance"));
        return new RoundView(type, type.getDisplayName(), "Test round", isFinished(),
                isFinished() ? outcome : RoundOutcome.PENDING, List.of(), actions);
    }
}
