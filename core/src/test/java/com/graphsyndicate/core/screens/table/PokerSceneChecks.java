package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.domain.games.poker.PokerAction;
import com.graphsyndicate.domain.table.ActionOption;
import com.graphsyndicate.domain.table.RoundOutcome;
import com.graphsyndicate.domain.table.RoundView;
import com.graphsyndicate.domain.table.Table;
import com.graphsyndicate.domain.table.TableType;
import com.graphsyndicate.domain.table.ViewItem;
import com.graphsyndicate.domain.table.ViewKind;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.List;


/** Desktop checks: run with the real skin after LWJGL has initialized its graphics context. */
public final class PokerSceneChecks {
    public static void run(Skin skin) {
        checkSharedCardEmphasis(skin);
        checkShowdownMoment(skin);
        checkCardsFitTheirSlots(skin);
        for (boolean motion : List.of(true, false)) {
            ActionOption fold = new ActionOption(PokerAction.FOLD, "Retirarse");
            ViewItem hidden = new ViewItem("house.card.0", "Casa", "HIDDEN", ViewKind.CARD);
            RoundView open = new RoundView(TableType.POKER, "Póker", "", false, RoundOutcome.PENDING,
                    List.of(hidden), List.of(fold));
            RoundView initialDeal = new RoundView(TableType.POKER, "Póker", "", false, RoundOutcome.PENDING,
                    List.of(hidden, new ViewItem("community.card.0", "", "QD", ViewKind.CARD),
                            new ViewItem("community.card.1", "", "9C", ViewKind.CARD)), List.of(fold));
            var cues = new java.util.ArrayList<com.graphsyndicate.core.audio.AudioManager.Cue>();
            var initialBoard = new PokerRoundRenderer(() -> motion, cues::add).render(initialDeal, skin, ignored -> {});
            if (countFaces(initialBoard) != 2) throw new AssertionError("Both public cards must be face up");
            for (int i = 0; i < 90; i++) initialBoard.act(1f / 60f);
            // Each published slot gets one swish. Empty slots and reduced motion stay quiet.
            if (java.util.Collections.frequency(cues, com.graphsyndicate.core.audio.AudioManager.Cue.CARD_SLIDE)
                    != (motion ? 3 : 0)) throw new AssertionError("Deal sound timing");
            AtomicInteger calls = new AtomicInteger();
            var board = new PokerRoundRenderer(() -> motion).render(open, skin, choice -> {
                if (choice != fold) throw new AssertionError("Option was replaced");
                calls.incrementAndGet();
            });
            CasinoButton button = findButton(board);
            if (button.isDisabled() != motion) throw new AssertionError("Initial deal lock");
            for (int i = 0; i < 90; i++) board.act(1f / 60f);
            button.fire(new ChangeEvent());
            button.fire(new ChangeEvent());
            if (calls.get() != 1) throw new AssertionError("Duplicate submission");
            board.ready();
            button.fire(new ChangeEvent());
            if (calls.get() != 2) throw new AssertionError("Rejected option was not restored");
            RoundView end = new RoundView(TableType.POKER, "Póker", "", true, RoundOutcome.FOLD,
                    List.of(hidden), List.of());
            AtomicInteger finishes = new AtomicInteger();
            board.finish(end, true, finishes::incrementAndGet);
            if (finishes.get() != (motion ? 0 : 1)) throw new AssertionError("Reduced motion timing");
            for (int i = 0; i < 90; i++) board.act(1f / 60f);
            if (finishes.get() != 1) throw new AssertionError("Result callback count");
            var next = new PokerRoundRenderer(() -> motion).render(open, skin, ignored -> {});
            var reveal = new RoundView(TableType.POKER, "Póker", "", true, RoundOutcome.WON,
                    List.of(new ViewItem("house.card.0", "", "KH", ViewKind.CARD),
                            new ViewItem("community.card.2", "", "10D", ViewKind.CARD),
                            new ViewItem("player.card.2", "", "AC", ViewKind.CARD)), List.of());
            next.finish(reveal, false, () -> {});
            for (int i = 0; i < 90; i++) next.act(1f / 60f);
            if (countFaces(board) != 0 || countFaces(next) != 3) throw new AssertionError("Published faces");

        }
    }

    // Una carta más alta que su hueco invade la fila vecina y tapa la franja de la mejor mano.
    private static void checkCardsFitTheirSlots(Skin skin) {
        for (boolean finished : List.of(false, true)) {
            var items = new java.util.ArrayList<ViewItem>();
            for (String zone : List.of("house", "community", "player")) {
                for (int i = 0; i < PokerRoundRenderer.slotsFor(zone); i++) {
                    items.add(new ViewItem(zone + ".card." + i, "", "10H", ViewKind.CARD));
                }
            }
            var view = new RoundView(TableType.POKER, "Póker", "", finished,
                    finished ? RoundOutcome.WON : RoundOutcome.PENDING, items, List.of());
            var board = new PokerRoundRenderer(() -> false).render(view, skin, ignored -> {});
            board.setSize(520, 420);
            board.validate();
            checkFit(board);
        }
    }

    private static void checkFit(Group group) {
        if (group instanceof com.badlogic.gdx.scenes.scene2d.ui.Table table) table.validate();
        for (Actor actor : group.getChildren()) {
            if (actor instanceof PokerCardActor card) {
                card.validate();
                if (card.getHeight() > group.getHeight() || card.getWidth() > group.getWidth())
                    throw new AssertionError("Card " + card.getWidth() + "x" + card.getHeight()
                            + " overflows slot " + group.getWidth() + "x" + group.getHeight()
                            + ", needs " + card.getMinWidth() + "x" + card.getMinHeight());
                for (Actor part : card.getChildren()) {
                    if (part.getY() < 0 || part.getY() + part.getHeight() > card.getHeight())
                        throw new AssertionError("Card content overflows: y=" + part.getY() + " h=" + part.getHeight());
                }
            } else if (actor instanceof Group child) checkFit(child);
        }
    }

    // El "casi" y el trío deben quedarse en la mesa antes de que la pantalla de resultado la tape.
    private static void checkShowdownMoment(Skin skin) {
        var open = new RoundView(TableType.POKER, "Póker", "", false, RoundOutcome.PENDING, List.of(),
                List.of(new ActionOption(PokerAction.CONTINUE, "Continuar")));
        for (ViewItem cue : List.of(new ViewItem("showdown.close", "Casi", "¡Casi!", ViewKind.TEXT),
                new ViewItem("bonus.trips", "Bono Trío", "25", ViewKind.NUMBER))) {
            for (boolean motion : List.of(true, false)) {
                var result = new RoundView(TableType.POKER, "Póker", "", true, RoundOutcome.LOST,
                        List.of(cue), List.of());
                var board = new PokerRoundRenderer(() -> motion).render(open, skin, ignored -> {});
                board.setSize(480, 400);
                AtomicInteger finishes = new AtomicInteger();
                board.finish(result, false, finishes::incrementAndGet);
                for (int i = 0; i < 240; i++) board.act(1f / 60f);
                if ((board.findActor("Momento del enfrentamiento") != null) != motion)
                    throw new AssertionError("Showdown moment for " + cue.id() + " motion=" + motion);
                if (motion && finishes.get() != 0) throw new AssertionError("Moment cut short for " + cue.id());
                for (int i = 0; i < 120; i++) board.act(1f / 60f);
                if (finishes.get() != 1) throw new AssertionError("Moment never completed for " + cue.id());
            }
        }
    }

    // A single shared community card must retain both owners' marks after showdown.
    private static void checkSharedCardEmphasis(Skin skin) {
        var items = List.of(new ViewItem("community.card.0", "", "AH", ViewKind.CARD),
                new ViewItem("player.best.0", "", "community.card.0", ViewKind.TEXT),
                new ViewItem("house.best.0", "", "community.card.0", ViewKind.TEXT));
        for (RoundOutcome outcome : List.of(RoundOutcome.WON, RoundOutcome.LOST, RoundOutcome.DRAW)) {
            var view = new RoundView(TableType.POKER, "Póker", "", true, outcome, items, List.of());
            var board = new PokerRoundRenderer(() -> false).render(view, skin, ignored -> {});
            var frame = findCardFrame(board);
            if (frame == null || frame.getPadBottom() <= 0 || frame.getPadTop() <= 0) {
                throw new AssertionError("Missing shared-card bands");
            }
            int comparison = Float.compare(frame.getPadBottom(), frame.getPadTop());
            int expected = outcome == RoundOutcome.WON ? 1 : outcome == RoundOutcome.LOST ? -1 : 0;
            if (comparison != expected) throw new AssertionError("Incorrect emphasis for " + outcome);
        }
    }

    private static com.badlogic.gdx.scenes.scene2d.ui.Table findCardFrame(Group group) {
        for (Actor actor : group.getChildren()) {
            if (actor instanceof PokerCardActor) return (com.badlogic.gdx.scenes.scene2d.ui.Table) group;
            if (actor instanceof Group child) {
                var frame = findCardFrame(child);
                if (frame != null) return frame;
            }
        }
        return null;
    }

    private static int countFaces(Group group) {
        int count = 0;
        for (Actor actor : group.getChildren()) {
            if (actor instanceof PokerCardActor card
                    && card.getChildren().first() instanceof com.badlogic.gdx.scenes.scene2d.ui.Label) count++;
            else if (actor instanceof Group child) count += countFaces(child);
        }
        return count;
    }

    private static CasinoButton findButton(Group group) {
        for (Actor actor : group.getChildren()) {
            if (actor instanceof CasinoButton button) return button;
            if (actor instanceof Group child) {
                CasinoButton found = findButton(child);
                if (found != null) return found;
            }
        }
        return null;
    }
}
