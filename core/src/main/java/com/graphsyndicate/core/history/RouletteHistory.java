package com.graphsyndicate.core.history;

import com.badlogic.gdx.Preferences;
import com.graphsyndicate.core.session.UiStep;
import com.graphsyndicate.domain.games.roulette.RouletteRules;
import com.graphsyndicate.domain.table.RoundOutcome;
import com.graphsyndicate.domain.table.RoundView;
import com.graphsyndicate.domain.table.TableType;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.function.Consumer;

/** Application-wide chronological journal. It observes receipts and never mutates the session. */
public final class RouletteHistory {
    private static final String KEY = "recent-v1";
    static final int LIMIT = 100;
    private record Entry(UUID resolution, int number) {}

    private final Preferences storage;
    private final Consumer<String> report;
    private final List<Entry> latest = new ArrayList<>();

    public RouletteHistory(Preferences storage, Consumer<String> report) {
        this.storage = storage;
        this.report = report;
        try {
            if (storage != null) restore(storage.getString(KEY, ""));
        } catch (RuntimeException failure) {
            report.accept("No se pudo leer el historial de ruleta: " + failure);
        }
    }

    public List<Integer> numbers() {
        return latest.stream().map(Entry::number).toList();
    }

    public boolean record(UUID resolution, UiStep receipt) {
        if (receipt.kind() != UiStep.Kind.ROUND_FINISHED) return false;
        OptionalInt official = confirmedNumber(receipt.round());
        if (official.isEmpty() || latest.stream().anyMatch(entry -> entry.resolution().equals(resolution))) return false;
        latest.addFirst(new Entry(resolution, official.getAsInt()));
        if (latest.size() > LIMIT) latest.removeLast();
        if (storage == null) return true;
        StringBuilder data = new StringBuilder();
        for (Entry entry : latest) {
            data.append(entry.resolution()).append(':').append(entry.number()).append('\n');
        }
        try {
            storage.putString(KEY, data.toString()).flush();
        } catch (RuntimeException failure) {
            report.accept("No se pudo guardar el historial de ruleta: " + failure);
        }
        return true;
    }

    public static OptionalInt confirmedNumber(RoundView view) {
        if (view == null || view.table() != TableType.ROULETTE || !view.finished()
                || (view.outcome() != RoundOutcome.WON && view.outcome() != RoundOutcome.LOST)) {
            return OptionalInt.empty();
        }
        var item = view.items().stream().filter(value -> value.id().equals("result")).findFirst();
        if (item.isEmpty()) return OptionalInt.empty();
        try {
            int number = Integer.parseInt(item.get().value());
            return valid(number) ? OptionalInt.of(number) : OptionalInt.empty();
        } catch (NumberFormatException invalid) {
            return OptionalInt.empty();
        }
    }

    private void restore(String data) {
        var seen = new HashSet<UUID>();
        boolean corrupt = false;
        for (String row : data.split("\n")) {
            if (row.isBlank()) continue;
            if (latest.size() == LIMIT) break;
            try {
                int separator = row.indexOf(':');
                if (separator < 0) throw new IllegalArgumentException("registro incompleto");
                UUID id = UUID.fromString(row.substring(0, separator));
                int number = Integer.parseInt(row.substring(separator + 1));
                if (!valid(number) || !seen.add(id)) throw new IllegalArgumentException("registro inválido");
                latest.add(new Entry(id, number));
            } catch (IllegalArgumentException invalid) {
                corrupt = true;
            }
        }
        if (corrupt) report.accept("Se omitieron registros inválidos del historial de ruleta.");
    }

    private static boolean valid(int number) {
        return number >= 0 && number < RouletteRules.OUTCOMES;
    }
}
