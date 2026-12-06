package com.graphsyndicate.domain.demo;

import com.graphsyndicate.domain.table.ActionOption;
import com.graphsyndicate.domain.table.InspectableTable;
import com.graphsyndicate.domain.table.PlayerAction;
import com.graphsyndicate.domain.games.poker.PokerAction;
import com.graphsyndicate.domain.table.RoundOutcome;
import com.graphsyndicate.domain.table.RoundView;
import com.graphsyndicate.domain.table.TableType;
import com.graphsyndicate.domain.table.TurnResult;
import com.graphsyndicate.domain.table.ViewItem;
import com.graphsyndicate.domain.table.ViewKind;

import java.util.List;

/** Fixed examples for the five screens, with a full entry refund when the preview ends. */
final class DemoTable implements InspectableTable {
    private final TableType type;
    private final List<ActionOption> actions;
    private int stake;
    private boolean started;
    private boolean finished;

    DemoTable(TableType type) {
        this.type = type;
        this.actions = switch (type) {
            case ROULETTE -> List.of(
                    new ActionOption(DemoAction.BET_RED, "Rojo"),
                    new ActionOption(DemoAction.BET_BLACK, "Negro"));
            case POKER -> List.of(
                    new ActionOption(PokerAction.CONTINUE, "Continuar"),
                    new ActionOption(PokerAction.FOLD, "Retirarse"));
            case BLACKJACK -> List.of(
                    new ActionOption(DemoAction.HIT, "Pedir"),
                    new ActionOption(DemoAction.STAND, "Plantarse"));
            case ORACLE -> List.of(
                    new ActionOption(DemoAction.ANSWER_TRUE, "Verdadero"),
                    new ActionOption(DemoAction.ANSWER_FALSE, "Falso"));
            case SLOT -> List.of(new ActionOption(DemoAction.SPIN, "Girar"));
        };
    }

    @Override
    public TableType type() {
        return type;
    }

    @Override
    public void start(int stake, long seed) {
        if (started) {
            throw new IllegalStateException("Demo round already started");
        }
        if (stake < 0) {
            throw new IllegalArgumentException("Negative stake");
        }
        this.stake = stake;
        started = true;
    }

    @Override
    public boolean isFinished() {
        return finished;
    }

    @Override
    public int payout() {
        if (!finished) {
            throw new IllegalStateException("Demo round is still open");
        }
        return stake;
    }

    @Override
    public TurnResult act(PlayerAction action) {
        if (!started || finished) {
            return new TurnResult(false, finished, "DEMO: ronda no disponible");
        }
        if (actions.stream().noneMatch(option -> option.action().equals(action))) {
            return new TurnResult(false, false, "DEMO: acción no disponible para esta mesa");
        }
        finished = true;
        return new TurnResult(true, true, "DEMO: ronda terminada, entrada devuelta");
    }

    @Override
    public RoundView view() {
        if (!started) {
            throw new IllegalStateException("Demo round has not started");
        }
        List<ViewItem> items = switch (type) {
            case ROULETTE -> rouletteItems();
            case POKER -> List.of(
                    new ViewItem("player.card.0", "Carta 1", "AS", ViewKind.CARD),
                    new ViewItem("player.card.1", "Carta 2", "7H", ViewKind.CARD),
                    new ViewItem("house.card.0", "Casa", "HIDDEN", ViewKind.CARD));
            case BLACKJACK -> List.of(
                    new ViewItem("player.card.0", "Carta 1", "10S", ViewKind.CARD),
                    new ViewItem("player.card.1", "Carta 2", "8D", ViewKind.CARD),
                    new ViewItem("dealer.card.0", "Casa", "6C", ViewKind.CARD));
            case ORACLE -> List.of(
                    new ViewItem("question", "Proposición", "¬(p ∧ q) ≡ (¬p ∨ ¬q)", ViewKind.LOGIC));
            case SLOT -> List.of(
                    new ViewItem("reel.0", "Rodillo 1", finished ? "7" : "?", ViewKind.SYMBOL),
                    new ViewItem("reel.1", "Rodillo 2", finished ? "BAR" : "?", ViewKind.SYMBOL),
                    new ViewItem("reel.2", "Rodillo 3", finished ? "CHERRY" : "?", ViewKind.SYMBOL));
        };
        String message = finished ? "DEMO: resultado ficticio" : "DEMO: datos de ejemplo";
        return new RoundView(type, type.getDisplayName(), message, finished,
                finished ? RoundOutcome.DEMO : RoundOutcome.PENDING, items, finished ? List.of() : actions);
    }

    private List<ViewItem> rouletteItems() {
        ViewItem wheel = new ViewItem("wheel", "Ruleta europea", "0-36", ViewKind.NUMBER);
        ViewItem entry = new ViewItem("stake", "Entrada pagada", Integer.toString(stake), ViewKind.NUMBER);
        if (finished) {
            return List.of(wheel, entry, new ViewItem("wheel.result", "Resultado de ejemplo", "17", ViewKind.NUMBER));
        }
        return List.of(wheel, entry);
    }
}
