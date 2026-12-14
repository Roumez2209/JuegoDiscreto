package com.graphsyndicate.domain.games.poker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import static com.graphsyndicate.domain.games.poker.HoldemAction.Kind.*;

/** Samples only unknown cards, independent of the actual deck and the player's hole cards. */
class HoldemOpponent {
    record Context(List<PokerCard> hole, List<PokerCard> board, int pot, int toCall,
                   int stack, List<String> history) {
        Context {
            hole = List.copyOf(hole);
            board = List.copyOf(board);
            history = List.copyOf(history);
        }
    }

    private enum Profile {
        CONSERVATIVE(.12, .015, 2.0), AGGRESSIVE(-.09, .12, 1.25),
        CALCULATING(.02, .035, 1.7), UNPREDICTABLE(-.03, .08, 1.45);

        final double caution, bluff, sizing;
        Profile(double caution, double bluff, double sizing) {
            this.caution = caution;
            this.bluff = bluff;
            this.sizing = sizing;
        }
    }

    private static final int SAMPLES = 10;
    private Random random;
    private Profile profile;

    void start(long seed) {
        random = new Random(seed ^ 0x32C5A1295L);
        profile = Profile.values()[random.nextInt(Profile.values().length)];
    }

    HoldemAction choose(Context context, List<HoldemAction> options) {
        double equity = estimate(context);
        double price = (double) context.toCall() / (context.pot() + context.toCall());
        boolean bluff = random.nextDouble() < profile.bluff;
        if ((equity > .66 + profile.caution || bluff) && context.stack() > context.toCall()) {
            int target = (int) Math.ceil(context.pot() / profile.sizing);
            var wager = options.stream().filter(action -> action.kind() == BET || action.kind() == RAISE)
                    .min(Comparator.comparingInt(action -> Math.abs(action.amount() - target)));
            if (wager.isPresent()) return wager.get();
            if (equity > .8 && context.stack() <= context.pot()) {
                var allIn = options.stream().filter(action -> action.kind() == ALL_IN).findFirst();
                if (allIn.isPresent()) return allIn.get();
            }
        }
        // The rival opens the blind-versus-blind hand instead of ending it before the player acts.
        if (context.history().size() > 1 && context.toCall() > 0 && equity < price + profile.caution && !bluff) {
            return new HoldemAction(FOLD);
        }
        return options.getFirst();
    }

    private double estimate(Context context) {
        List<PokerCard> unseen = new ArrayList<>(52);
        for (Suit suit : Suit.values()) {
            for (Rank rank : Rank.values()) {
                PokerCard card = new PokerCard(rank, suit);
                if (!context.hole().contains(card) && !context.board().contains(card)) unseen.add(card);
            }
        }
        double wins = 0;
        for (int sample = 0; sample < SAMPLES; sample++) {
            Collections.shuffle(unseen, random);
            var community = new ArrayList<>(context.board());
            community.addAll(unseen.subList(2, 2 + 5 - community.size()));
            var self = new ArrayList<>(community);
            self.addAll(context.hole());
            var other = new ArrayList<>(community);
            other.addAll(unseen.subList(0, 2));
            int difference = HoldemHand.best(self).compareTo(HoldemHand.best(other));
            wins += difference > 0 ? 1 : difference == 0 ? .5 : 0;
        }
        return wins / SAMPLES;
    }
}
