package com.graphsyndicate.core.history;

import com.badlogic.gdx.Preferences;
import com.graphsyndicate.core.session.GameApiFactories;
import com.graphsyndicate.core.session.SessionController;
import com.graphsyndicate.core.session.UiStep;
import com.graphsyndicate.domain.games.roulette.RouletteTable;
import com.graphsyndicate.domain.map.Graph;
import com.graphsyndicate.domain.table.RoundOutcome;
import com.graphsyndicate.domain.table.RoundView;
import com.graphsyndicate.domain.table.TableType;
import com.graphsyndicate.domain.table.ViewItem;
import com.graphsyndicate.domain.table.ViewKind;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class RouletteHistoryTest {
    @Test
    void startsEmptyAndPersistsMostRecentFirstIncludingRepeatedNumbers() {
        Map<String, String> data = new HashMap<>();
        var history = open(data);
        assertTrue(history.numbers().isEmpty());
        UUID first = UUID.randomUUID();
        assertTrue(history.record(first, result(17, RoundOutcome.WON)));
        assertTrue(history.record(UUID.randomUUID(), result(17, RoundOutcome.LOST)));
        assertTrue(history.record(UUID.randomUUID(), result(0, RoundOutcome.LOST)));
        assertFalse(history.record(first, result(17, RoundOutcome.WON)));
        var reopened = open(data);
        assertEquals(List.of(0, 17, 17), reopened.numbers());
        assertFalse(reopened.record(first, result(17, RoundOutcome.WON)));
        assertTrue(reopened.record(UUID.randomUUID(), result(36, RoundOutcome.WON)));
        assertEquals(List.of(36, 0, 17, 17), open(data).numbers());
    }

    @Test
    void savesOnlyConfirmedRouletteReceipts() {
        var history = open(new HashMap<>());
        assertFalse(history.record(UUID.randomUUID(), result(37, RoundOutcome.WON)));
        assertFalse(history.record(UUID.randomUUID(), result(-1, RoundOutcome.LOST)));
        assertFalse(history.record(UUID.randomUUID(), result(14, RoundOutcome.DEMO)));
        assertFalse(history.record(UUID.randomUUID(), new UiStep(UiStep.Kind.STAY, "", null, -1)));
        assertFalse(history.record(UUID.randomUUID(), new UiStep(UiStep.Kind.RETURN_TO_MAP, "", null, -1)));
        var pending = new RoundView(TableType.ROULETTE, "Ruleta", "", false, RoundOutcome.PENDING,
                List.of(new ViewItem("result", "", "12", ViewKind.NUMBER)), List.of());
        assertFalse(history.record(UUID.randomUUID(), new UiStep(UiStep.Kind.ROUND_FINISHED, "", pending, 0)));
        assertTrue(history.numbers().isEmpty());
    }

    @Test
    void capsStorageAndRecoversValidEntriesFromCorruptedData() {
        Map<String, String> data = new HashMap<>();
        var history = open(data);
        for (int i = 0; i < 103; i++) history.record(UUID.randomUUID(), result(i % 37, RoundOutcome.LOST));
        assertEquals(100, history.numbers().size());
        assertEquals(28, history.numbers().getFirst());
        assertEquals(3, history.numbers().getLast());
        String valid = data.values().iterator().next();
        data.replaceAll((key, previous) -> "garbage\n" + UUID.randomUUID() + ":99\n" + valid);
        List<String> warnings = new ArrayList<>();
        var recovered = new RouletteHistory(prefs(data, false), warnings::add);
        assertEquals(history.numbers(), recovered.numbers());
        assertFalse(warnings.isEmpty());
    }

    @Test
    void persistenceFailureKeepsTheOfficialResultInMemory() {
        List<String> warnings = new ArrayList<>();
        var history = new RouletteHistory(prefs(new HashMap<>(), true), warnings::add);
        assertTrue(history.record(UUID.randomUUID(), result(14, RoundOutcome.WON)));
        assertEquals(List.of(14), history.numbers());
        assertEquals(1, warnings.size());
    }

    @Test
    void recordsRealSessionReceiptsAcrossIndependentPartiesWithoutChangingState() {
        Map<String, String> data = new HashMap<>();
        var factory = GameApiFactories.withTables(new Graph(), type -> new RouletteTable() {
            @Override public void start(int stake, long seed) { super.start(stake, 42); }
        });
        for (int i = 0; i < 3; i++) {
            var session = new SessionController(factory.get());
            session.move(session.availableMoves().getFirst());
            session.enterRound();
            var option = session.roundView().actions().stream().filter(o -> o.label().equals("Red")).findFirst().orElseThrow();
            var receipt = session.act(option);
            var settled = session.state();
            assertEquals(65, settled.tokens());
            var history = open(data);
            var id = UUID.randomUUID();
            assertTrue(history.record(id, receipt));
            assertFalse(history.record(id, session.enterRound()));
            assertEquals(settled, session.state());
        }
        assertEquals(List.of(14, 14, 14), open(data).numbers());
    }

    private static RouletteHistory open(Map<String, String> data) {
        return new RouletteHistory(prefs(data, false), fail -> fail(fail));
    }

    private static UiStep result(int number, RoundOutcome outcome) {
        return new UiStep(UiStep.Kind.ROUND_FINISHED, "", new RoundView(TableType.ROULETTE, "Ruleta",
                "", true, outcome, List.of(new ViewItem("result", "", Integer.toString(number), ViewKind.NUMBER)),
                List.of()), 0);
    }

    private static Preferences prefs(Map<String, String> data, boolean failFlush) {
        return (Preferences) Proxy.newProxyInstance(Preferences.class.getClassLoader(), new Class<?>[]{Preferences.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getString" -> data.getOrDefault((String) args[0], (String) args[1]);
                    case "putString" -> {
                        data.put((String) args[0], (String) args[1]);
                        yield proxy;
                    }
                    case "flush" -> {
                        if (failFlush) throw new IllegalStateException("disco de prueba");
                        yield null;
                    }
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }
}
