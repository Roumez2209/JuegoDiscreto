package com.graphsyndicate.domain;

import com.graphsyndicate.domain.games.slot.SlotRules;
import com.graphsyndicate.domain.table.ActionOption;
import com.graphsyndicate.domain.table.InspectableTable;
import com.graphsyndicate.domain.table.PlayerAction;
import com.graphsyndicate.domain.table.RoundOutcome;
import com.graphsyndicate.domain.table.RoundView;
import com.graphsyndicate.domain.table.TableType;
import com.graphsyndicate.domain.table.TurnResult;
import com.graphsyndicate.domain.table.ViewItem;
import com.graphsyndicate.domain.table.ViewKind;

import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;

/** Free bonus spin. Three matching symbols pay 60 tokens and a pair pays 15. */
final class SlotTable implements InspectableTable {
    private static final List<ActionOption> ACTIONS = List.of(new ActionOption(Action.SPIN, "Girar"));

    private enum Action implements PlayerAction { SPIN }

    private Random random;
    private List<String> reels = List.of("?", "?", "?");
    private boolean finished;
    private int reward;

    @Override
    public TableType type() {
        return TableType.SLOT;
    }

    @Override
    public void start(int stake, long seed) {
        if (random != null) throw new IllegalStateException("Slot ya está preparado");
        if (stake != 0) throw new IllegalArgumentException("El bonus Slot es gratuito");
        random = new Random(seed);
    }

    @Override
    public TurnResult act(PlayerAction action) {
        if (random == null || finished || action != Action.SPIN) {
            return new TurnResult(false, finished, "Tirada no disponible");
        }
        reels = IntStream.range(0, 3).mapToObj(i -> SlotRules.SYMBOLS.get(random.nextInt(SlotRules.SYMBOLS.size()))).toList();
        reward = switch ((int) reels.stream().distinct().count()) {
            case 1 -> SlotRules.JACKPOT_PAYOUT;
            case 2 -> SlotRules.PAIR_PAYOUT;
            default -> 0;
        };
        finished = true;
        return new TurnResult(true, true, message());
    }

    @Override
    public boolean isFinished() {
        return finished;
    }

    @Override
    public int payout() {
        if (!finished) throw new IllegalStateException("La tirada sigue pendiente");
        return reward;
    }

    @Override
    public RoundView view() {
        if (random == null) throw new IllegalStateException("La tirada no ha comenzado");
        var items = IntStream.range(0, reels.size())
                .mapToObj(i -> new ViewItem("reel." + i, "Rodillo " + (i + 1), reels.get(i), ViewKind.SYMBOL))
                .toList();
        RoundOutcome outcome = !finished ? RoundOutcome.PENDING : reward > 0 ? RoundOutcome.WON : RoundOutcome.LOST;
        return new RoundView(type(), "Slot", message(), finished, outcome, items, finished ? List.of() : ACTIONS);
    }

    private String message() {
        if (!finished) return "Gira los rodillos";
        return reward > 0 ? "Premio de " + reward + " fichas" : "Tirada sin premio";
    }
}
