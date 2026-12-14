package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton.TextButtonStyle;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.audio.AudioManager.Cue;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.DealerPortrait;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.core.ui.theme.Styles;
import com.graphsyndicate.core.ui.theme.Theme;
import com.graphsyndicate.domain.games.oracle.OracleAction;
import com.graphsyndicate.domain.table.ActionOption;
import com.graphsyndicate.domain.table.RoundOutcome;
import com.graphsyndicate.domain.table.RoundView;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public final class OracleRenderer implements RoundRenderer {
    private final GraphSyndicateGame game;

    public OracleRenderer(GraphSyndicateGame game) { this.game = game; }

    @Override public Actor render(RoundView view, Skin skin, Consumer<ActionOption> onAction) {
        if (view.items().stream().noneMatch(item -> item.id().startsWith("clue-"))) {
            return new GenericRoundRenderer().render(view, skin, onAction);
        }
        return new Investigation(view, skin, onAction, game);
    }

    /** Keeps the player's theory and inspected evidence visible between paid-round attempts. */
    public static final class Investigation extends Table {
        private static final String SUBMIT = "Presentar teoría";
        private static final Color INK = Color.valueOf("21182B");
        private static final Color ARCHIVE = Color.valueOf("302137");
        private static final Color SEALED = Color.valueOf("224139");
        private static final Color REJECTED = Color.valueOf("532937");
        private static final Color GOLD = Color.valueOf("EAC785");

        private final GraphSyndicateGame game;
        private final Skin skin;
        private final Drawable closedFile;
        private final Drawable openFile;
        private final Drawable disputedFile;
        private final TextButtonStyle pendingFact;
        private final TextButtonStyle confirmedFact;
        private final TextButtonStyle discardedFact;
        private final Map<String, Boolean> theory = new LinkedHashMap<>();
        private final List<FactCard> facts = new ArrayList<>();
        private final List<EvidenceCard> evidence = new ArrayList<>();
        private final ScrollPane archiveScroll;
        private final Label dialogue;
        private final Label opportunities;
        private final Label progress;
        private final CasinoButton submit;
        private final CasinoButton clear;
        private boolean evaluating;
        private boolean finished;
        private int inspected = -1;

        Investigation(RoundView view, Skin skin, Consumer<ActionOption> onAction, GraphSyndicateGame game) {
            this.game = game;
            this.skin = skin;
            closedFile = skin.newDrawable(Styles.WHITE, INK);
            openFile = skin.newDrawable(Styles.WHITE, SEALED);
            disputedFile = skin.newDrawable(Styles.WHITE, REJECTED);
            pendingFact = factStyle(skin.newDrawable(Styles.WHITE, Color.valueOf("3C2B45")));
            confirmedFact = factStyle(openFile);
            discardedFact = factStyle(disputedFile);
            setBackground(closedFile);
            pad(10);
            var header = new Table();
            var portrait = new DealerPortrait(game, view.table());
            header.add(portrait).size(128, 66).padRight(10);
            var dossier = new Table();
            var chapter = UiText.small("EL ORÁCULO  /  LA ÚLTIMA MENTIRA", skin);
            chapter.setColor(GOLD);
            dossier.add(chapter).left().row();
            dossier.add(UiText.heading(item(view, "story"), skin)).left().row();
            dossier.add(UiText.wrap(UiText.small(item(view, "narrative"), skin))).minWidth(0).growX().left();
            header.add(dossier).minWidth(0).growX();
            opportunities = UiText.accent("", skin);
            header.add(opportunities).padLeft(10).right();
            add(header).growX().padBottom(6).row();

            var archive = new Table().top();
            var reconstruction = new Table().top();
            for (var clue : view.items()) {
                if (!clue.id().startsWith("clue-")) continue;
                int index = evidence.size();
                var card = new EvidenceCard(index, clue.label(), clue.value(), item(view, "links-" + index));
                evidence.add(card);
                archive.add(card).growX().padBottom(5).row();
            }
            for (var variable : view.items()) {
                if (!variable.id().startsWith("variable-")) continue;
                String name = variable.value();
                String question = item(view, "proposition-" + name);
                String fact = question.startsWith("¿") && question.endsWith("?")
                        ? question.substring(1, question.length() - 1) : question;
                var card = new FactCard(name, fact);
                facts.add(card);
                reconstruction.add(card.button).uniformX().growX().minWidth(0).height(79).pad(0, 2, 5, 2);
                if (facts.size() % 2 == 0) reconstruction.row();
            }
            var columns = new Table();
            archiveScroll = scroll(archive);
            columns.add(column("Archivo de evidencias", archiveScroll)).uniformX().grow();
            columns.add(column("Reconstrucción de los hechos", scroll(reconstruction))).uniformX().grow().padLeft(9);
            add(columns).grow().minHeight(80).row();

            dialogue = UiText.wrap(UiText.body("", skin));
            add(dialogue).growX().minHeight(40).pad(5, 5, 5, 5).row();
            progress = UiText.small("", skin);
            clear = new CasinoButton("Borrar teoría", CasinoButton.Variant.SECONDARY, skin, () -> {
                theory.clear();
                refreshCards();
            });
            submit = new CasinoButton(SUBMIT, CasinoButton.Variant.PRIMARY, skin, () -> {
                if (evaluating || finished || theory.size() != facts.size()) return;
                var action = new ActionOption(new OracleAction(theory), SUBMIT);
                evaluating = true;
                refreshCards();
                dialogue.setText("El Oráculo confronta tu teoría con las evidencias…");
                Runnable dispatch = () -> onAction.accept(action);
                if (game.ambientMotion()) {
                    game.audio().play(Cue.DIALOGUE);
                    dialogue.addAction(Actions.sequence(Actions.alpha(.45f, .20f), Actions.alpha(1f, .24f),
                            Actions.run(dispatch)));
                } else {
                    dispatch.run();
                }
            });
            var footer = new Table();
            footer.add(progress).growX().left();
            footer.add(clear).height(38).padRight(6);
            footer.add(submit).height(38);
            add(footer).growX();
            update(view);
            if (game.ambientMotion()) {
                columns.getColor().a = 0;
                columns.addAction(Actions.fadeIn(.32f));
            }
        }

        private TextButtonStyle factStyle(Drawable surface) {
            var style = new TextButtonStyle();
            style.up = surface;
            style.over = skin.newDrawable(Styles.WHITE, Color.valueOf("493952"));
            style.down = style.over;
            style.font = UiText.small("", skin).getStyle().font;
            style.fontColor = Theme.CREAM;
            return style;
        }

        private Table column(String title, ScrollPane scroll) {
            var panel = new Table();
            panel.setBackground(skin.newDrawable(Styles.WHITE, ARCHIVE));
            panel.pad(7);
            panel.add(UiText.accent(title, skin)).left().padBottom(6).row();
            panel.add(scroll).grow().minSize(0);
            return panel;
        }

        private ScrollPane scroll(Table content) {
            var style = new ScrollPane.ScrollPaneStyle();
            style.vScroll = skin.newDrawable(Styles.WHITE, INK);
            style.vScroll.setMinWidth(5);
            style.vScrollKnob = skin.newDrawable(Styles.WHITE, GOLD);
            style.vScrollKnob.setMinWidth(5);
            style.vScrollKnob.setMinHeight(12);
            var scroll = new ScrollPane(content, style);
            scroll.setOverscroll(false, false);
            scroll.setSmoothScrolling(game.ambientMotion());
            scroll.setScrollingDisabled(true, false);
            scroll.setFadeScrollBars(false);
            return scroll;
        }

        /** Refreshes feedback from the domain without discarding the theory or resetting scroll. */
        public void update(RoundView view) {
            evaluating = false;
            finished = view.finished();
            opportunities.setText("Oportunidades: " + item(view, "attempts-remaining"));
            dialogue.setText(view.message());
            dialogue.setColor(view.outcome() == RoundOutcome.WON ? Theme.SUCCESS
                    : view.outcome() == RoundOutcome.LOST ? Theme.RED_HOVER : GOLD);
            String conflict = item(view, "contradiction");
            for (int i = 0; i < evidence.size(); i++) {
                var card = evidence.get(i);
                card.conflict = conflict.equals(String.valueOf(i));
                if (card.conflict) {
                    inspected = i;
                    dialogue.setText(view.message() + " " + item(view, "contradiction-rule"));
                }
            }
            refreshCards();
            if (!conflict.isEmpty()) {
                archiveScroll.validate();
                var card = evidence.get(inspected);
                archiveScroll.scrollTo(0, card.getY(), card.getWidth(), card.getHeight());
            }
            if (game.ambientMotion() && (finished || !conflict.isEmpty())) {
                dialogue.getColor().a = .55f;
                dialogue.addAction(Actions.fadeIn(.45f));
            }
        }

        public boolean isEvaluating() {
            return evaluating;
        }

        private void refreshCards() {
            progress.setText(theory.size() + " / " + facts.size() + " hechos determinados");
            submit.enabled(!finished && !evaluating && theory.size() == facts.size());
            clear.enabled(!finished && !evaluating && !theory.isEmpty());
            String links = inspected < 0 ? "" : evidence.get(inspected).links;
            for (var card : facts) card.refresh(links.contains(card.name));
            for (int i = 0; i < evidence.size(); i++) evidence.get(i).refresh(i == inspected);
        }

        private final class EvidenceCard extends Table {
            private final Label clue;
            private final Label logic;
            private final CasinoButton inspect;
            private final String links;
            private boolean conflict;

            EvidenceCard(int index, String text, String expression, String links) {
                this.links = links;
                pad(5);
                clue = UiText.wrap(UiText.small(text, skin));
                logic = UiText.small(expression, skin);
                logic.setColor(GOLD);
                inspect = new CasinoButton("Examinar evidencia " + (index + 1),
                        CasinoButton.Variant.SECONDARY, skin, () -> {
                    if (evaluating) return;
                    inspected = inspected == index ? -1 : index;
                    if (!finished && evidence.stream().noneMatch(card -> card.conflict)) {
                        dialogue.setText("Los hechos no mienten. Las personas sí.");
                    }
                    refreshCards();
                });
                add(inspect).growX().height(27).row();
                add(clue).growX().minWidth(0).left().padTop(3).row();
                add(logic).left().height(0);
            }

            void refresh(boolean selected) {
                setBackground(conflict ? disputedFile : selected ? openFile : closedFile);
                inspect.enabled(!evaluating);
                clue.setColor(conflict ? Theme.RED_HOVER : Theme.CREAM);
                logic.setVisible(selected);
                getCell(logic).height(selected ? 20 : 0);
                invalidateHierarchy();
            }
        }

        private final class FactCard {
            private final String name;
            private final String fact;
            private final CasinoButton button;

            FactCard(String name, String fact) {
                this.name = name;
                this.fact = Character.toUpperCase(fact.charAt(0)) + fact.substring(1);
                button = new CasinoButton("", CasinoButton.Variant.SECONDARY, skin, () -> {
                    if (evaluating || finished) return;
                    Boolean state = theory.get(name);
                    if (state == null) theory.put(name, true);
                    else if (state) theory.put(name, false);
                    else theory.remove(name);
                    refreshCards();
                    if (game.ambientMotion()) {
                        buttonPulse(this);
                    }
                });
                button.getLabel().setWrap(true);
                button.getLabel().setAlignment(Align.left);
                button.getLabel().setFontScale(.85f);
                button.getLabelCell().pad(4, 9, 4, 9);
            }

            void refresh(boolean linked) {
                Boolean state = theory.get(name);
                String stamp = state == null ? "Sin determinar" : state ? "Confirmado" : "Descartado";
                button.setStyle(state == null ? pendingFact : state ? confirmedFact : discardedFact);
                button.setText(name + "  /  " + stamp + "\n" + fact);
                button.getLabel().setColor(linked ? GOLD : state == null ? Theme.CREAM
                        : state ? Theme.SUCCESS : Theme.RED_HOVER);
                button.enabled(!evaluating && !finished);
            }
        }

        private static void buttonPulse(FactCard card) {
            card.button.clearActions();
            card.button.getColor().a = .65f;
            card.button.addAction(Actions.fadeIn(.22f));
        }
    }

    private static String item(RoundView view, String id) {
        return view.items().stream().filter(item -> item.id().equals(id))
                .map(item -> item.value()).findFirst().orElse("");
    }
}
