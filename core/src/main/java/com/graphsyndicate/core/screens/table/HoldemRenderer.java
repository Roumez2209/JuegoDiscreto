package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.audio.AudioManager.Cue;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.DealerPortrait;
import com.graphsyndicate.core.ui.FeltPanel;
import com.graphsyndicate.core.ui.Panel;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.core.ui.theme.Styles;
import com.graphsyndicate.domain.games.poker.HoldemAction;
import com.graphsyndicate.domain.table.ActionOption;
import com.graphsyndicate.domain.table.RoundView;
import com.graphsyndicate.domain.table.ViewItem;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public final class HoldemRenderer implements RoundRenderer {
    private final GraphSyndicateGame game;
    private final PokerRoundRenderer legacy;

    public HoldemRenderer(GraphSyndicateGame game) {
        this.game = game;
        legacy = new PokerRoundRenderer(game::ambientMotion, cue -> game.audio().play(cue));
    }

    @Override public Actor render(RoundView view, Skin skin, Consumer<ActionOption> onAction) {
        return supports(view) ? new Hand(game, view, null, skin, onAction) : legacy.render(view, skin, onAction);
    }

    static boolean supports(RoundView view) {
        return view.items().stream().anyMatch(item -> item.id().equals("holdem.street"));
    }

    static final class Hand extends Table {
        final RoundView view;
        final float revealTime;
        private final List<CasinoButton> controls = new ArrayList<>();
        private boolean ready;
        private int selectedWager;

        Hand(GraphSyndicateGame game, RoundView view, RoundView previous, Skin skin, Consumer<ActionOption> send) {
            this.view = view;
            var felt = new FeltPanel(skin);
            felt.pad(8);
            add(felt).grow().row();
            var rival = new DealerPortrait(game, view.table());
            var shoe = new Image(skin.getRegion(Styles.CARD_BACK));
            Table upper = new Table();
            upper.add(rival).size(138, 84).padRight(12);
            float rivalReveal = cards(upper, "house", previous, skin, game, shoe, .1f);
            Table rivalStatus = new Table();
            rivalStatus.add(UiText.accent(value("holdem.street") + " · " + value("holdem.button"), skin)).left().row();
            rivalStatus.add(UiText.body("Stack rival · " + value("holdem.rival"), skin)).left();
            upper.add(rivalStatus).padLeft(12);
            upper.add(shoe).size(23, 31).padLeft(10);
            felt.add(upper).expandY().row();

            var pot = new Panel(skin, Panel.Look.DARK);
            pot.add(new Image(skin.getRegion(Styles.CHIP))).size(24).padRight(6);
            pot.add(UiText.accent((view.finished() ? "Bote repartido · " : "Bote · ") + value("holdem.pot"), skin));
            Table center = new Table();
            center.add(pot).padRight(16);
            Table community = new Table();
            center.add(community);
            float boardReveal = cards(community, "community", previous, skin, game, shoe, .12f);
            felt.add(center).expandY().row();

            Table own = new Table();
            float playerReveal = cards(own, "player", previous, skin, game, shoe, 0);
            own.add(UiText.accent("Tu stack · " + value("holdem.player") + (view.finished()
                    ? "" : "   ·   Por igualar " + value("holdem.call")), skin)).padLeft(12);
            felt.add(own).expandY().row();
            var log = view.items().stream().filter(item -> item.id().startsWith("holdem.log."))
                    .map(ViewItem::value).toList();
            if (!log.isEmpty()) felt.add(UiText.muted(String.join("   /   ",
                    log.subList(Math.max(0, log.size() - 2), log.size())), skin)).pad(3).row();
            revealTime = Math.max(rivalReveal, Math.max(boardReveal, playerReveal));
            if (view.finished() && !value("holdem.best.player").isEmpty()) {
                var handRanks = UiText.accent(bestLabel("player") + "   /   Rival: " + bestLabel("house"), skin);
                felt.add(handRanks).row();
                if (revealTime > 0) {
                    handRanks.setVisible(false);
                    handRanks.addAction(Actions.sequence(Actions.delay(revealTime), Actions.visible(true)));
                }
            }
            if (previous != null && !value("holdem.pot").equals(item(previous, "holdem.pot"))) {
                rival.gesture();
                if (game.ambientMotion()) {
                    pot.getColor().a = .48f;
                    pot.addAction(Actions.fadeIn(.4f));
                }
                game.audio().play(Cue.CHIP);
            }
            if (!view.finished()) {
                addControls(view, skin, send);
                if (revealTime == 0) ready(true);
                else addAction(Actions.sequence(Actions.delay(revealTime), Actions.run(() -> ready(true))));
            }
        }

        private float cards(Table row, String owner, RoundView previous, Skin skin, GraphSyndicateGame game,
                            Image shoe, float delay) {
            float latest = 0;
            for (ViewItem card : view.items()) {
                if (!card.id().startsWith(owner + ".card.")) continue;
                var frame = new Table();
                frame.add(new PokerCardActor(card.value(), skin, true)).grow();
                row.add(frame).size(50, 58).pad(2);
                String old = previous == null ? "" : item(previous, card.id());
                boolean animate = game.ambientMotion() && !old.equals(card.value());
                if (animate) {
                    if ("HIDDEN".equals(old)) {
                        frame.clearChildren();
                        frame.add(new PokerCardActor(old, skin, true)).grow();
                        frame.setTransform(true);
                        PokerDealAnimation.flipHouseCard(frame, (int) (delay * 6), card.value(), skin, game.audio()::play);
                        latest = Math.max(latest, delay + 1.1f);
                    } else {
                        PokerDealAnimation.deal(frame, delay, shoe, skin, game.audio()::play);
                        latest = Math.max(latest, delay + .38f);
                    }
                }
                if (view.finished() && isBest(owner, card.value())) {
                    var edge = skin.newDrawable(Styles.WHITE, com.badlogic.gdx.graphics.Color.GOLD);
                    Runnable highlight = () -> {
                        frame.setBackground(edge);
                        frame.pad(2);
                    };
                    if (animate) frame.addAction(Actions.sequence(Actions.delay(latest), Actions.run(highlight)));
                    else highlight.run();
                }
                delay += .13f;
            }
            return latest;
        }

        private boolean isBest(String owner, String card) {
            boolean playerWins = view.outcome() != com.graphsyndicate.domain.table.RoundOutcome.LOST;
            boolean rivalWins = view.outcome() != com.graphsyndicate.domain.table.RoundOutcome.WON;
            return !owner.equals("house") && playerWins && List.of(value("holdem.best.player").split(" ")).contains(card)
                    || !owner.equals("player") && rivalWins && List.of(value("holdem.best.house").split(" ")).contains(card);
        }

        private void addControls(RoundView view, Skin skin, Consumer<ActionOption> send) {
            var wagers = new ArrayList<ActionOption>();
            var buttons = new Table();
            for (var option : view.actions()) {
                var action = (HoldemAction) option.action();
                if (action.kind() == HoldemAction.Kind.BET || action.kind() == HoldemAction.Kind.RAISE) {
                    wagers.add(option);
                } else {
                    buttons.add(control(option.label(), skin, () -> submit(option, send))).height(38).pad(3);
                }
            }
            if (wagers.isEmpty()) {
                add(buttons).row();
                return;
            }
            var select = new Table();
            var confirm = control(wagers.getFirst().label(), skin, () -> submit(wagers.get(selectedWager), send));
            select.add(control("-", skin, () -> {
                selectedWager = Math.max(0, selectedWager - 1);
                confirm.setText(wagers.get(selectedWager).label());
            })).size(44, 36);
            select.add(confirm).height(38).minWidth(140).pad(4);
            select.add(control("+", skin, () -> {
                selectedWager = Math.min(wagers.size() - 1, selectedWager + 1);
                confirm.setText(wagers.get(selectedWager).label());
            })).size(44, 36);
            var strip = new Table();
            strip.add(buttons).row();
            strip.add(select);
            add(strip).padTop(4).row();
        }

        private CasinoButton control(String text, Skin skin, Runnable runnable) {
            var control = new CasinoButton(text, CasinoButton.Variant.PRIMARY, skin, runnable).enabled(false);
            controls.add(control);
            return control;
        }

        private void submit(ActionOption option, Consumer<ActionOption> send) {
            if (!ready) return;
            ready(false);
            send.accept(option);
        }

        void ready(boolean value) {
            ready = value;
            controls.forEach(control -> control.enabled(value));
        }

        private String bestLabel(String seat) {
            return view.items().stream().filter(it -> it.id().equals("holdem.best." + seat))
                    .map(ViewItem::label).findFirst().orElse("");
        }

        private String value(String key) { return item(view, key); }
    }

    private static String item(RoundView view, String key) {
        return view.items().stream().filter(item -> item.id().equals(key)).map(ViewItem::value).findFirst().orElse("");
    }
}
