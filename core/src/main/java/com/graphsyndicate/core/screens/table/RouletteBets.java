package com.graphsyndicate.core.screens.table;

import com.graphsyndicate.domain.games.roulette.RouletteAction;
import com.graphsyndicate.domain.games.roulette.RouletteBet;
import com.graphsyndicate.domain.table.ActionOption;

import java.util.List;

final class RouletteBets {
    record Place(int column, int row, int columns, int rows, String label) {}

    private final List<ActionOption> offered;
    private ActionOption selected;
    private boolean locked;

    RouletteBets(List<ActionOption> offered) {
        this.offered = List.copyOf(offered);
    }

    boolean select(ActionOption candidate) {
        if (locked || offered.stream().noneMatch(option -> option == candidate)) return false;
        selected = candidate;
        return true;
    }

    ActionOption selected() { return selected; }

    ActionOption confirm() {
        if (locked || selected == null) return null;
        locked = true;
        return selected;
    }

    void rejected() { locked = false; }

    static RouletteBet bet(ActionOption option) {
        return ((RouletteAction) option.action()).getBet();
    }

    static Place place(RouletteBet bet) {
        int first = bet.favorableNumbers().stream().mapToInt(Integer::intValue).min().orElseThrow();
        return switch (bet.type()) {
            case NUMBER -> first == 0 ? new Place(0, 2, 1, 3, "0")
                    : new Place(1 + (first - 1) / 3, 2 + (first - 1) % 3, 1, 1, Integer.toString(first));
            case COLUMN -> new Place(13, 1 + first, 1, 1, "C" + first);
            case DOZEN -> new Place(1 + (first - 1) / 3, 1, 4, 1, first + "–" + (first + 11));
            case HALF -> new Place(first == 1 ? 1 : 11, 0, 2, 1, first + "–" + (first + 17));
            case COLOR -> bet.name().equals("Red") ? new Place(5, 0, 2, 1, "Rojo") : new Place(7, 0, 2, 1, "Negro");
            case PARITY -> first == 2 ? new Place(3, 0, 2, 1, "Par") : new Place(9, 0, 2, 1, "Impar");
        };
    }

    static String description(RouletteBet bet) {
        String name = place(bet).label();
        return switch (bet.type()) {
            case NUMBER -> "Número " + name;
            case COLUMN -> "Columna " + name.substring(1);
            case DOZEN -> "Docena " + name;
            default -> name;
        };
    }
}
