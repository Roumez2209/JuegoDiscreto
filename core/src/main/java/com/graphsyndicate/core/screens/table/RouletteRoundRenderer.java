package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.audio.AudioManager.Cue;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.DisplayText;
import com.graphsyndicate.core.ui.Panel;
import com.graphsyndicate.core.ui.ReplayControl;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.core.ui.theme.Theme;
import com.graphsyndicate.domain.games.roulette.RouletteAction;
import com.graphsyndicate.domain.games.roulette.RouletteBet;
import com.graphsyndicate.domain.games.roulette.RouletteRules;
import com.graphsyndicate.domain.table.ActionOption;
import com.graphsyndicate.domain.table.RoundView;

import java.util.List;
import java.util.OptionalInt;
import java.util.function.Consumer;

public final class RouletteRoundRenderer implements RoundRenderer {
    private static final List<RouletteBet> CATALOGUE = new RouletteRules(0).getAllBets();
    private final GraphSyndicateGame game;
    private final GenericRoundRenderer fallback = new GenericRoundRenderer();

    public RouletteRoundRenderer(GraphSyndicateGame game) { this.game = game; }

    @Override
    public Actor render(RoundView view, Skin skin, Consumer<ActionOption> onAction) {
        boolean realView = view.finished() ? winningNumber(view).isPresent()
                : !view.actions().isEmpty() && view.actions().stream().allMatch(o -> o.action() instanceof RouletteAction);
        return realView ? new Presentation(game, skin, view, onAction) : fallback.render(view, skin, onAction);
    }

    static OptionalInt winningNumber(RoundView view) {
        return integerItem(view, "result").stream().filter(n -> n >= 0 && n < RouletteRules.OUTCOMES).findFirst();
    }

    private static OptionalInt integerItem(RoundView view, String id) {
        var value = view.items().stream().filter(item -> item.id().equals(id)).findFirst();
        if (value.isEmpty()) return OptionalInt.empty();
        try {
            return OptionalInt.of(Integer.parseInt(value.get().value()));
        } catch (NumberFormatException invalid) {
            return OptionalInt.empty();
        }
    }

    static final class Presentation extends Table {
        private final GraphSyndicateGame game;
        private final RouletteBets selection;
        private final RouletteBetBoard board;
        private final RouletteReveal wheel;
        private final Label selected;
        private final Label readout;
        private final Label heading;
        private final Label eyebrow;
        private final Label economy;
        private final CasinoButton spin;
        private final CasinoButton back;
        private final Table resultActions;
        private final Cell<Stack> actionCell;
        private final Cell<Label> economyCell;
        private final Cell<Label> admissionCell;
        private final Label admission;
        private Runnable leave;

        Presentation(GraphSyndicateGame game, Skin skin, RoundView view, Consumer<ActionOption> onAction) {
            this.game = game;
            selection = new RouletteBets(view.actions());
            wheel = new RouletteReveal(skin, game.audio());
            board = new RouletteBetBoard(skin, view.actions(), view.finished() ? CATALOGUE : List.of(), this::choose);
            var wheelSide = new Table();
            heading = UiText.heading("RULETA EUROPEA", skin);
            heading.setColor(Theme.GOLD);
            wheelSide.add(heading).padBottom(3).row();
            wheelSide.add(wheel).size(334).row();
            add(wheelSide).width(348).growY().padRight(16);

            Panel controls = new Panel(skin, Panel.Look.DARK);
            controls.pad(8, 11, 8, 11);
            controls.top();
            eyebrow = UiText.accent("SELECCIONA TU APUESTA", skin);
            controls.add(eyebrow).center().padBottom(5).row();
            controls.add(board).growX().minWidth(630).height(191).row();
            selected = UiText.heading("Elige una apuesta", skin);
            selected.setAlignment(Align.center);
            controls.add(selected).growX().height(32).padTop(2).row();
            readout = UiText.small("Una apuesta por ronda", skin);
            readout.setAlignment(Align.center);
            controls.add(readout).growX().height(20).row();
            admission = UiText.muted(entryText(view), skin);
            admission.setAlignment(Align.center);
            admissionCell = controls.add(admission).growX().height(19);
            controls.row();
            economy = UiText.small("", skin);
            economy.setAlignment(Align.center);
            economyCell = controls.add(economy).growX().height(0).padBottom(2);
            controls.row();
            spin = new CasinoButton("Girar ruleta", CasinoButton.Variant.PRIMARY, skin, () -> {
                ActionOption option = selection.confirm();
                if (option != null) {
                    setControls(false);
                    onAction.accept(option);
                }
            }).enabled(false);
            back = new CasinoButton("Volver al mapa", CasinoButton.Variant.SECONDARY, skin, () -> leave.run());
            Table spinRow = new Table();
            spinRow.add(spin).width(310).height(40).top();
            spinRow.top();
            resultActions = new Table();
            resultActions.top();
            resultActions.setVisible(false);
            actionCell = controls.add(new Stack(spinRow, resultActions)).growX().height(40);
            add(controls).grow().center();
        }

        private String entryText(RoundView view) {
            var admission = game.admission();
            if (admission != null && admission.table() == com.graphsyndicate.domain.map.Vertex.ROULETTE) {
                return "Entrada " + admission.price() + " · Saldo " + admission.previousBalance()
                        + " → " + admission.balance();
            }
            int entry = integerItem(view, "stake").orElse(game.session().acceptedEntryCost());
            return "Entrada pagada · " + entry + " fichas";
        }

        private void choose(ActionOption option) {
            if (!selection.select(option)) return;
            RouletteBet bet = RouletteBets.bet(option);
            board.select(bet);
            selected.setText(RouletteBets.description(bet));
            readout.setText(bet.favorableNumbers().size() == 1 ? "Apuesta seleccionada"
                    : "Apuesta seleccionada · " + bet.cardinality() + " números cubiertos");
            game.audio().play(Cue.CHIP_SELECT);
            spin.enabled(true);
        }

        void setControls(boolean enabled) {
            board.setInteractive(enabled);
            spin.enabled(enabled && selection.selected() != null);
        }

        void reject() {
            selection.rejected();
            setControls(true);
        }

        void spinTo(int number, boolean motion, Runnable landed) {
            readout.setText("La bola está en juego");
            setControls(false);
            wheel.spin(number, motion ? RouletteReveal.SECONDS : 0, landed);
        }

        void showResult(RoundView view, int paidOut, int balance, Runnable returnToMap, ReplayControl replay) {
            int number = winningNumber(view).orElseThrow();
            wheel.settle(number);
            board.reveal(number, view.outcome());
            var name = view.items().stream().filter(item -> item.id().equals("bet"))
                    .map(item -> item.value()).findFirst().orElse("");
            var bet = CATALOGUE.stream().filter(option -> option.name().equals(name)).findFirst();
            bet.ifPresent(board::select);
            String color = switch (RouletteWheelGeometry.color(number)) {
                case ZERO -> "Verde";
                case RED -> "Rojo";
                case BLACK -> "Negro";
            };
            heading.setText(number + " · " + color.toUpperCase(java.util.Locale.ROOT));
            eyebrow.setText("RESULTADO DE LA RONDA");
            selected.setText(DisplayText.outcome(view.outcome()));
            selected.setColor(view.outcome() == com.graphsyndicate.domain.table.RoundOutcome.WON ? Theme.SUCCESS : Theme.CREAM);
            readout.setText(bet.map(b -> "Apuesta · " + RouletteBets.description(b)).orElse("Ronda concluida")
                    + "   |   " + admission.getText());
            admission.setVisible(false);
            admissionCell.height(0);
            economyCell.height(19);
            int reward = paidOut < 0 ? integerItem(view, "payout").orElse(-1) : paidOut;
            economy.setText((reward >= 0 ? "Premio bruto " + reward + " · " : "") + "Saldo final " + balance + " fichas");
            leave = returnToMap;
            spin.setVisible(false);
            resultActions.clear();
            resultActions.add(back).width(220).height(ReplayControl.BUTTON_HEIGHT).top().padRight(10);
            resultActions.add(replay).width(335).top();
            resultActions.setVisible(true);
            actionCell.height(ReplayControl.BUTTON_HEIGHT + ReplayControl.DETAIL_HEIGHT);
            actionCell.getTable().invalidateHierarchy();
            setControls(false);
        }
    }
}
