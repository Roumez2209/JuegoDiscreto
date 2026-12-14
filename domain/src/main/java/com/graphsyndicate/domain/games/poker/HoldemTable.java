package com.graphsyndicate.domain.games.poker;

import com.graphsyndicate.domain.table.ActionOption;
import com.graphsyndicate.domain.table.InspectableTable;
import com.graphsyndicate.domain.table.PlayerAction;
import com.graphsyndicate.domain.table.RoundOutcome;
import com.graphsyndicate.domain.table.RoundView;
import com.graphsyndicate.domain.table.TableType;
import com.graphsyndicate.domain.table.TurnResult;
import com.graphsyndicate.domain.table.ViewItem;
import com.graphsyndicate.domain.table.ViewKind;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static com.graphsyndicate.domain.games.poker.HoldemAction.Kind.*;

public final class HoldemTable implements InspectableTable {
    private enum Street {
        PRE_FLOP("Preflop"), FLOP("Flop"), TURN("Turn"), RIVER("River");
        final String label;
        Street(String label) { this.label = label; }
    }

    static final int BUY_IN = 25;
    private static final int BIG_BLIND = 2;
    private static final int PLAYER = 0, RIVAL = 1;
    private final List<PokerCard> player = new ArrayList<>(2);
    private final List<PokerCard> rival = new ArrayList<>(2);
    private final List<PokerCard> board = new ArrayList<>(5);
    private final List<String> history = new ArrayList<>();
    private final int[] stack = new int[2], streetPaid = new int[2], committed = new int[2];
    private final HoldemOpponent opponent;
    private PokerDeck deck;
    private Street street;
    private int seat, actions, minimumRaise, potAwarded;
    private boolean playerButton = true;
    private RoundOutcome outcome = RoundOutcome.PENDING;
    private HoldemHand playerBest, rivalBest;
    private HoldemAction.Kind event;

    public HoldemTable() { this(new HoldemOpponent()); }

    HoldemTable(HoldemOpponent opponent) {
        this.opponent = Objects.requireNonNull(opponent);
    }

    public void playerOnButton(boolean value) {
        if (deck != null) throw new IllegalStateException("The hand has already started");
        playerButton = value;
    }

    @Override public TableType type() { return TableType.POKER; }

    @Override public void start(int stake, long seed) {
        if (deck != null || stake != BUY_IN) throw new IllegalArgumentException("A new hand needs a buy-in of 25");
        deck = new PokerDeck(seed);
        opponent.start(seed);
        stack[PLAYER] = stack[RIVAL] = stake;
        street = Street.PRE_FLOP;
        minimumRaise = BIG_BLIND;
        seat = playerButton ? PLAYER : RIVAL;
        List<PokerCard> first = seat == PLAYER ? player : rival;
        List<PokerCard> second = seat == PLAYER ? rival : player;
        for (int i = 0; i < 2; i++) {
            first.add(deck.draw());
            second.add(deck.draw());
        }
        pay(seat, 1);
        pay(1 - seat, BIG_BLIND);
        history.add((playerButton ? "Tú" : "Rival") + " · ciega pequeña 1 / ciega grande 2");
        playRival();
    }

    @Override public boolean isFinished() { return outcome != RoundOutcome.PENDING; }

    @Override public int payout() {
        if (!isFinished()) throw new IllegalStateException("The hand is open");
        return stack[PLAYER];
    }

    @Override public TurnResult act(PlayerAction action) {
        if (deck == null || isFinished() || seat != PLAYER || !(action instanceof HoldemAction bet)
                || !legal().contains(bet)) {
            return new TurnResult(false, isFinished(), "La acción no está disponible.");
        }
        event = null;
        apply(bet);
        playRival();
        return new TurnResult(true, isFinished(), isFinished() ? verdict() : history.getLast());
    }

    private void playRival() {
        while (!isFinished() && seat == RIVAL) {
            var offered = legal();
            var decision = opponent.choose(new HoldemOpponent.Context(rival, board, pot(), due(),
                    stack[RIVAL], history), offered);
            if (!offered.contains(decision)) throw new IllegalStateException("Opponent chose an illegal action");
            apply(decision);
        }
    }

    private List<HoldemAction> legal() {
        List<HoldemAction> result = new ArrayList<>();
        int due = due();
        if (due == 0) result.add(new HoldemAction(CHECK));
        else {
            result.add(new HoldemAction(CALL));
            result.add(new HoldemAction(FOLD));
        }
        if (stack[seat] > due && stack[1 - seat] > 0) {
            int current = streetPaid[1 - seat];
            int max = streetPaid[seat] + stack[seat];
            for (int total = current + minimumRaise; total < max; total++) {
                result.add(new HoldemAction(current == 0 ? BET : RAISE, total));
            }
        }
        if (stack[seat] > 0 && (stack[1 - seat] > 0 || stack[seat] <= due)) {
            result.add(new HoldemAction(ALL_IN));
        }
        return List.copyOf(result);
    }

    private int due() { return Math.max(0, streetPaid[1 - seat] - streetPaid[seat]); }
    private int pot() { return committed[PLAYER] + committed[RIVAL]; }

    private void apply(HoldemAction action) {
        history.add((seat == PLAYER ? "Tú · " : "Rival · ") + label(action));
        if (action.kind() == ALL_IN || action.kind() == FOLD && event == null) event = action.kind();
        if (action.kind() == FOLD) {
            settle(1 - seat, seat == PLAYER ? RoundOutcome.FOLD : RoundOutcome.WON);
            return;
        }
        int prior = Math.max(streetPaid[PLAYER], streetPaid[RIVAL]);
        switch (action.kind()) {
            case CALL -> pay(seat, Math.min(due(), stack[seat]));
            case BET, RAISE -> pay(seat, action.amount() - streetPaid[seat]);
            case ALL_IN -> pay(seat, stack[seat]);
            case CHECK -> { }
            case FOLD -> throw new IllegalStateException("Already handled fold");
        }
        int raise = streetPaid[seat] - prior;
        actions = raise > 0 ? 1 : actions + 1;
        if (raise > 0) minimumRaise = Math.max(minimumRaise, raise);

        boolean matched = streetPaid[PLAYER] == streetPaid[RIVAL];
        if ((stack[PLAYER] == 0 || stack[RIVAL] == 0)
                && (matched || streetPaid[seat] < streetPaid[1 - seat])) {
            while (street != Street.RIVER) dealNext();
            showdown();
        } else if (matched && actions >= 2) {
            if (street == Street.RIVER) showdown();
            else {
                dealNext();
                streetPaid[PLAYER] = streetPaid[RIVAL] = 0;
                actions = 0;
                minimumRaise = BIG_BLIND;
                seat = playerButton ? RIVAL : PLAYER;
            }
        } else {
            seat = 1 - seat;
        }
    }

    private void dealNext() {
        street = Street.values()[street.ordinal() + 1];
        deck.draw(); // Burn before each community street.
        for (int i = 0; i < (street == Street.FLOP ? 3 : 1); i++) board.add(deck.draw());
    }

    private void pay(int who, int amount) {
        stack[who] -= amount;
        streetPaid[who] += amount;
        committed[who] += amount;
    }

    private void showdown() {
        playerBest = best(player);
        rivalBest = best(rival);
        int comparison = playerBest.compareTo(rivalBest);
        settle(comparison > 0 ? PLAYER : comparison < 0 ? RIVAL : -1,
                comparison > 0 ? RoundOutcome.WON : comparison < 0 ? RoundOutcome.LOST : RoundOutcome.DRAW);
    }

    private HoldemHand best(List<PokerCard> hole) {
        List<PokerCard> cards = new ArrayList<>(board);
        cards.addAll(hole);
        return HoldemHand.best(cards);
    }

    private void settle(int winner, RoundOutcome result) {
        int matched = Math.min(committed[PLAYER], committed[RIVAL]);
        for (int i = 0; i < stack.length; i++) stack[i] += committed[i] - matched;
        potAwarded = 2 * matched;
        if (winner < 0) {
            stack[PLAYER] += matched;
            stack[RIVAL] += matched;
        } else stack[winner] += potAwarded;
        committed[PLAYER] = committed[RIVAL] = 0;
        outcome = result;
    }

    @Override public RoundView view() {
        if (deck == null) throw new IllegalStateException("The hand has not started");
        List<ViewItem> items = new ArrayList<>();
        text(items, "holdem.street", "Etapa", playerBest == null ? street.label : "Showdown");
        text(items, "holdem.button", "Botón", playerButton ? "Tú · ciega pequeña" : "Rival · ciega pequeña");
        text(items, "holdem.player", "Tu stack", Integer.toString(stack[PLAYER]));
        text(items, "holdem.rival", "Stack rival", Integer.toString(stack[RIVAL]));
        text(items, "holdem.pot", isFinished() ? "Bote repartido" : "Bote", Integer.toString(isFinished() ? potAwarded : pot()));
        if (event != null) text(items, "holdem.event", "Acción pública", event.name());
        if (!isFinished()) text(items, "holdem.call", "Por igualar", Integer.toString(due()));
        cards(items, "player", player, true);
        cards(items, "community", board, true);
        cards(items, "house", rival, playerBest != null);
        if (playerBest != null) {
            text(items, "holdem.best.player", playerBest.label(), selected(playerBest));
            text(items, "holdem.best.house", rivalBest.label(), selected(rivalBest));
        }
        for (int i = Math.max(0, history.size() - 3); i < history.size(); i++) {
            text(items, "holdem.log." + i, "Acción", history.get(i));
        }
        return new RoundView(type(), "Texas Hold’em", isFinished() ? verdict() : "Tu turno",
                isFinished(), outcome, items, isFinished() ? List.of()
                : legal().stream().map(action -> new ActionOption(action, label(action))).toList());
    }

    private String label(HoldemAction action) {
        return switch (action.kind()) {
            case CHECK -> "Pasar";
            case CALL -> "Igualar " + Math.min(due(), stack[seat]);
            case BET -> "Apostar " + action.amount();
            case RAISE -> "Subir a " + action.amount();
            case FOLD -> "Retirarse";
            case ALL_IN -> "Todo dentro · " + stack[seat];
        };
    }

    private String verdict() {
        if (playerBest != null && playerBest.category() == rivalBest.category() && outcome != RoundOutcome.DRAW) {
            int i = 0;
            while (playerBest.ranks().get(i).equals(rivalBest.ranks().get(i))) i++;
            return (outcome == RoundOutcome.WON ? "Ganas" : "Gana el rival") + " por rango decisivo "
                    + Math.max(playerBest.ranks().get(i), rivalBest.ranks().get(i)) + ".";
        }
        return switch (outcome) {
            case WON -> "Ganas el bote.";
            case DRAW -> "Empate. El bote se reparte.";
            case LOST -> "El rival gana el bote.";
            case FOLD -> "Te retiras. Recuperas el stack restante.";
            default -> throw new IllegalStateException("The hand is not finished");
        };
    }

    private static void text(List<ViewItem> items, String id, String label, String value) {
        items.add(new ViewItem(id, label, value, ViewKind.TEXT));
    }

    private static void cards(List<ViewItem> items, String owner, List<PokerCard> cards, boolean visible) {
        for (int i = 0; i < cards.size(); i++) {
            items.add(new ViewItem(owner + ".card." + i, owner, visible ? code(cards.get(i)) : "HIDDEN", ViewKind.CARD));
        }
    }

    private static String selected(HoldemHand hand) {
        return String.join(" ", hand.cards().stream().map(HoldemTable::code).toList());
    }

    private static String code(PokerCard card) {
        return switch (card.rank()) {
            case JACK -> "J";
            case QUEEN -> "Q";
            case KING -> "K";
            case ACE -> "A";
            default -> Integer.toString(card.rank().getValue());
        } + card.suit().name().charAt(0);
    }
}
