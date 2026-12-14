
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

public final class PokerTable implements InspectableTable {

    private static final int STAKE = 25;
    private static final int WIN_PAYOUT = 50;
    private static final int TIE_PAYOUT = 25;
    private static final int LOSS_PAYOUT = 0;
    private static final int FOLD_PAYOUT = 10;
    private static final int TRIPS_BONUS = 25;
    private static final int PRIVATE_CARDS_ON_CONTINUE = 2;

    private PokerDeck deck;

    private final List<PokerCard> playerCards = new ArrayList<>();
    private final List<PokerCard> houseCards = new ArrayList<>();
    private final List<PokerCard> communityCards = new ArrayList<>();

    private boolean started;
    private boolean finished;
    private int finalPayout;

    private RoundOutcome outcome = RoundOutcome.PENDING;
    private PokerBestHand playerBest;
    private PokerBestHand houseBest;

    @Override
    public TableType type() {
        return TableType.POKER;
    }

    @Override
    public void start(int stake, long seed) {

        if (started) {
            throw new IllegalStateException(
                    "The round has already started"
            );
        }

        if (stake != STAKE) {
            throw new IllegalArgumentException(
                    "Invalid poker stake"
            );
        }

        //GameSession provides the seed
        deck = new PokerDeck(seed);

        playerCards.clear();
        houseCards.clear();
        communityCards.clear();

        //Initial deal: two private cards for each side
        //and two shared community cards
        for (int i = 0; i < 2; i++) {
            playerCards.add(deck.draw());
            houseCards.add(deck.draw());
            communityCards.add(deck.draw());
        }

        outcome = RoundOutcome.PENDING;
        finalPayout = 0;
        playerBest = null;
        houseBest = null;
        finished = false;
        started = true;
    }

    @Override
    public boolean isFinished() {
        return finished;
    }

    @Override
    public int payout() {
        if (!finished) {
            throw new IllegalStateException(
                    "The round has not finished"
            );
        }

        //This is a gross payout, not a balance change
        return finalPayout;
    }

    @Override
    public TurnResult act(PlayerAction action) {

        if (!started) {
            return new TurnResult(
                    false, false, "La ronda aún no ha comenzado."
            );
        }

        if (finished) {
            return new TurnResult(
                    false, true, "La ronda ya terminó."
            );
        }

        if (!(action instanceof PokerAction pokerAction)) {
            return new TurnResult(
                    false, false, "Acción de póker inválida."
            );
        }

        if (pokerAction == PokerAction.FOLD) {
            //Folding ends the round without revealing house cards
            outcome = RoundOutcome.FOLD;
            finalPayout = FOLD_PAYOUT;
            finished = true;

            return new TurnResult(
                    true, true, "Te retiraste."
            );
        }

        //CONTINUE: dos propias más por lado, alternadas, y la última comunitaria
        for (int i = 0; i < PRIVATE_CARDS_ON_CONTINUE; i++) {
            playerCards.add(deck.draw());
            houseCards.add(deck.draw());
        }
        communityCards.add(deck.draw());

        //Cada lado elige entre cuatro propias y las tres comunitarias
        playerBest = PokerHandEvaluator.bestHand(
                availableCards(playerCards)
        );

        houseBest = PokerHandEvaluator.bestHand(
                availableCards(houseCards)
        );

        int comparison = playerBest.value().compareTo(
                houseBest.value()
        );

        if (comparison > 0) {
            outcome = RoundOutcome.WON;
            finalPayout = WIN_PAYOUT;
        } else if (comparison < 0) {
            outcome = RoundOutcome.LOST;
            finalPayout = LOSS_PAYOUT;
        } else {
            outcome = RoundOutcome.DRAW;
            finalPayout = TIE_PAYOUT;
        }

        //El bono se suma gane, pierda o empate el trío
        if (hasTripsBonus()) {
            finalPayout += TRIPS_BONUS;
        }

        finished = true;

        String message = switch (outcome) {
            case WON -> "¡Ganaste!";
            case LOST -> "Perdiste.";
            case DRAW -> "¡Empate!";
            default -> throw new IllegalStateException(
                    "Unexpected poker outcome"
            );
        };

        return new TurnResult(true, true, message);
    }

    //Solo hay mejor mano tras el enfrentamiento, así que retirarse nunca da bono
    private boolean hasTripsBonus() {
        return playerBest != null
                && playerBest.value().category() == PokerHandCategory.TRIPS;
    }

    //Combine private and community cards without changing either list
    private List<PokerCard> availableCards(
            List<PokerCard> privateCards
    ) {
        List<PokerCard> available = new ArrayList<>(
                privateCards.size() + communityCards.size()
        );
        available.addAll(privateCards);
        available.addAll(communityCards);
        return available;
    }

    @Override
    public RoundView view() {

        if (!started) {
            throw new IllegalStateException(
                    "La ronda aún no ha comenzado."
            );
        }

        List<ViewItem> items = new ArrayList<>();

        //Player cards are always visible
        addCards(items, "player", playerCards, true);

        //House cards are revealed only after CONTINUE
        boolean revealHouse = finished
                && outcome != RoundOutcome.FOLD;

        addCards(items, "house", houseCards, revealHouse);

        //Community cards are shared and visible
        addCards(items, "community", communityCards, true);

        if (finished) {
            items.add(new ViewItem(
                    "payout",
                    "Premio bruto",
                    Integer.toString(finalPayout),
                    ViewKind.NUMBER
            ));
        }

        //Publish the winning card positions only after a showdown
        if (playerBest != null && houseBest != null) {
            addBestHand(items, "player", playerBest);
            addBestHand(items, "house", houseBest);
            items.add(new ViewItem("showdown.reason", "Desempate",
                    PokerShowdown.reason(outcome, playerBest.value(), houseBest.value()), ViewKind.TEXT));
            if (hasTripsBonus()) {
                items.add(new ViewItem("bonus.trips", "Bono Trío",
                        Integer.toString(TRIPS_BONUS), ViewKind.NUMBER));
            }
            if (PokerShowdown.isClose(outcome, playerBest.value(), houseBest.value())) {
                items.add(new ViewItem("showdown.close", "Casi", "¡Casi!", ViewKind.TEXT));
            }
        }

        List<ActionOption> actions = finished
                ? List.of()
                : List.of(
                new ActionOption(
                        PokerAction.CONTINUE, "Continuar"
                ),
                new ActionOption(
                        PokerAction.FOLD, "Retirarse"
                )
        );

        String message = switch (outcome) {
            case PENDING -> "Continúa o retírate.";
            case WON -> "¡Ganaste!";
            case LOST -> "Perdiste.";
            case DRAW -> "¡Empate!";
            case FOLD -> "Te retiraste.";
            default -> throw new IllegalStateException(
                    "Unexpected poker outcome"
            );
        };

        return new RoundView(
                type(),
                "Póker",
                message,
                finished,
                outcome,
                items,
                actions
        );
    }

    //Publish the cards using stable IDs for the frontend
    private static void addCards(
            List<ViewItem> items,
            String owner,
            List<PokerCard> cards,
            boolean visible
    ) {
        String label = switch (owner) {
            case "player" -> "Carta del jugador ";
            case "house" -> "Carta de la casa ";
            default -> "Carta comunitaria ";
        };
        for (int i = 0; i < cards.size(); i++) {
            items.add(new ViewItem(
                    owner + ".card." + i,
                    label + (i + 1),
                    visible ? cardCode(cards.get(i)) : "HIDDEN",
                    ViewKind.CARD
            ));
        }
    }

    //Publish exactly which positions form the best hand
    private void addBestHand(
            List<ViewItem> items,
            String owner,
            PokerBestHand best
    ) {
        items.add(new ViewItem(
                owner + ".best.category",
                "Mejor mano",
                best.value().category().name(),
                ViewKind.TEXT
        ));

        items.add(new ViewItem(owner + ".best.description", "Combinación",
                PokerShowdown.describe(best.value()), ViewKind.TEXT));

        //Position IDs identify the exact cards to highlight
        for (int i = 0; i < best.cards().size(); i++) {
            PokerCard card = best.cards().get(i);

            String cardId = findCardId(
                    owner, card
            );

            items.add(new ViewItem(
                    owner + ".best." + i,
                    "Carta seleccionada " + (i + 1),
                    cardId,
                    ViewKind.TEXT
            ));
        }
    }

    //Find whether a selected card is private or community
    private String findCardId(String owner, PokerCard card) {
        List<PokerCard> privateCards = owner.equals("player")
                ? playerCards : houseCards;

        int privateIndex = privateCards.indexOf(card);

        if (privateIndex >= 0) {
            return owner + ".card." + privateIndex;
        }

        int communityIndex = communityCards.indexOf(card);

        if (communityIndex >= 0) {
            return "community.card." + communityIndex;
        }

        throw new IllegalStateException(
                "Best hand contains an unknown card"
        );
    }

    //Convert a card to the code used by the poker frontend
    //Examples: AS, KH, 10D, 7C
    private static String cardCode(PokerCard card) {
        int value = card.rank().getValue();

        String rank = switch (value) {
            case 11 -> "J";
            case 12 -> "Q";
            case 13 -> "K";
            case 14 -> "A";
            default -> Integer.toString(value);
        };

        String suit = switch (card.suit()) {
            case SPADES -> "S";
            case HEARTS -> "H";
            case DIAMONDS -> "D";
            case CLUBS -> "C";
        };

        return rank + suit;
    }
}
