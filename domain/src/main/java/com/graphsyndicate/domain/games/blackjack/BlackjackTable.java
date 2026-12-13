package com.graphsyndicate.domain.games.blackjack;

import com.graphsyndicate.domain.games.poker.PokerCard;
import com.graphsyndicate.domain.games.poker.PokerDeck;
import com.graphsyndicate.domain.table.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class BlackjackTable implements InspectableTable {
    private static final ActionOption HIT = new ActionOption(BlackjackAction.HIT, "Pedir");
    private static final ActionOption STAND = new ActionOption(BlackjackAction.STAND, "Plantarse");
    private final BlackjackRules rules;
    private final List<PokerCard> player = new ArrayList<>();
    private final List<PokerCard> dealer = new ArrayList<>();
    private PokerDeck deck;
    private RoundOutcome outcome = RoundOutcome.PENDING;

    public BlackjackTable() { this(BlackjackRules.BASIC); }
    public BlackjackTable(BlackjackRules rules) { this.rules = Objects.requireNonNull(rules); }
    @Override public TableType type() { return TableType.BLACKJACK; }

    @Override public void start(int stake, long seed) {
        if (deck != null) throw new IllegalStateException("Round already started");
        if (stake != rules.entry()) throw new IllegalArgumentException("Invalid entry");
        deck = new PokerDeck(seed);
        for (int i = 0; i < 2; i++) {
            player.add(deck.draw());
            dealer.add(deck.draw());
        }
    }

    @Override public boolean isFinished() { return outcome != RoundOutcome.PENDING; }

    @Override public TurnResult act(PlayerAction action) {
        if (deck == null || isFinished() || !(action instanceof BlackjackAction choice))
            return new TurnResult(false, isFinished(), "Acción no disponible.");
        int score = BlackjackRules.score(player);
        if (choice == BlackjackAction.HIT) {
            if (score == 21) return new TurnResult(false, false, "Con 21 debes plantarte.");
            player.add(deck.draw());
            if (BlackjackRules.score(player) > 21) outcome = RoundOutcome.LOST;
        } else {
            while (BlackjackRules.score(dealer) < rules.dealerStandsAt()) dealer.add(deck.draw());
            int house = BlackjackRules.score(dealer);
            outcome = house > 21 || score > house ? RoundOutcome.WON
                    : score == house ? RoundOutcome.DRAW : RoundOutcome.LOST;
        }
        return new TurnResult(true, isFinished(), message());
    }

    private String message() {
        return switch (outcome) {
            case WON -> "Ganaste a la casa.";
            case DRAW -> "Empate de puntos.";
            case LOST -> BlackjackRules.score(player) > 21 ? "Superaste 21." : "La casa tiene más puntos.";
            default -> "Tu turno";
        };
    }

    @Override public int payout() {
        return switch (outcome) {
            case WON -> rules.win();
            case DRAW -> rules.draw();
            case LOST -> rules.loss();
            default -> throw new IllegalStateException("Round is active");
        };
    }

    @Override public RoundView view() {
        if (deck == null) throw new IllegalStateException("Round has not started");
        List<ViewItem> items = new ArrayList<>();
        publish(items, "dealer", dealer, !isFinished());
        publish(items, "player", player, false);
        List<ActionOption> actions = isFinished() ? List.of()
                : BlackjackRules.score(player) == 21 ? List.of(STAND) : List.of(HIT, STAND);
        return new RoundView(type(), "Blackjack", message(), isFinished(), outcome, items, actions);
    }

    private static void publish(List<ViewItem> items, String owner, List<PokerCard> hand, boolean hidden) {
        // The public dealer score must not disclose the value of the hole card.
        int visible = hidden ? 1 : hand.size();
        int score = BlackjackRules.score(hand.subList(0, visible));
        items.add(new ViewItem(owner + ".score", "Puntos", Integer.toString(score), ViewKind.NUMBER));
        for (int i = 0; i < hand.size(); i++) {
            PokerCard card = hand.get(i);
            String rank = switch (card.rank()) {
                case JACK -> "J";
                case QUEEN -> "Q";
                case KING -> "K";
                case ACE -> "A";
                default -> Integer.toString(card.rank().getValue());
            };
            String face = rank + card.suit().name().charAt(0);
            items.add(new ViewItem(owner + ".card." + i, "Carta", i < visible ? face : "HIDDEN", ViewKind.CARD));
        }
    }
}
