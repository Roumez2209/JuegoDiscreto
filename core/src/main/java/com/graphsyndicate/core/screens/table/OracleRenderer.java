package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ProgressBar;
import com.badlogic.gdx.utils.Scaling;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton.TextButtonStyle;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.audio.AudioManager.Cue;
import com.graphsyndicate.core.audio.AvSettings.Option;
import com.graphsyndicate.core.screens.table.OraclePerformance.Beat;
import com.graphsyndicate.core.ui.CasinoButton;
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
    private boolean guideShown;

    public OracleRenderer(GraphSyndicateGame game) { this.game = game; }

    @Override public Actor render(RoundView view, Skin skin, Consumer<ActionOption> onAction) {
        if (view.items().stream().noneMatch(item -> item.id().startsWith("clue-"))) {
            return new GenericRoundRenderer().render(view, skin, onAction);
        }
        var investigation = new Investigation(view, skin, onAction, game);
        if (!guideShown && !view.finished()) {
            guideShown = true;
            investigation.addAction(Actions.run(investigation::showGuide));
        }
        return investigation;
    }

    /** Keeps the player's theory and inspected evidence visible between paid-round attempts. */
    public static final class Investigation extends Table {
        private static final String SUBMIT = "Presentar teoría";
        private static final Color INK = Color.valueOf("21182BED");
        private static final Color ARCHIVE = Color.valueOf("302137EB");
        private static final Color SEALED = Color.valueOf("224139");
        private static final Color REJECTED = Color.valueOf("532937");
        private static final Color GOLD = Color.valueOf("EAC785");

        private final GraphSyndicateGame game;
        private final Skin skin;
        private final OracleArtwork artwork;
        private final OraclePerformance performance;
        private final Label resultSeal;
        private final CasinoButton skip;
        private Runnable pendingTheory;
        private final Drawable closedFile;
        private final Drawable openFile;
        private final Drawable disputedFile;
        private final TextButtonStyle pendingFact;
        private final TextButtonStyle unselected;
        private final TextButtonStyle confirmedFact;
        private final TextButtonStyle discardedFact;
        private final Map<String, Boolean> theory = new LinkedHashMap<>();
        private final List<FactCard> facts = new ArrayList<>();
        private final List<EvidenceCard> evidence = new ArrayList<>();
        private final ScrollPane archiveScroll;
        private final Label dialogue;
        private final Label opportunities;
        private final ProgressBar progress;
        private final Label hint;
        private final CasinoButton submit;
        private final CasinoButton clear;
        private boolean evaluating;
        private boolean finished;
        private boolean victory;
        private int inspected = -1;

        Investigation(RoundView view, Skin skin, Consumer<ActionOption> onAction, GraphSyndicateGame game) {
            this.game = game;
            this.skin = skin;
            artwork = new OracleArtwork(skin);
            closedFile = skin.newDrawable(Styles.WHITE, INK);
            openFile = skin.newDrawable(Styles.WHITE, SEALED);
            disputedFile = skin.newDrawable(Styles.WHITE, REJECTED);
            pendingFact = factStyle(skin.newDrawable(Styles.WHITE, Color.valueOf("3C2B45")));
            unselected = factStyle(closedFile);
            confirmedFact = factStyle(openFile);
            discardedFact = factStyle(disputedFile);
            pad(5);

            var header = new Table();
            header.setBackground(closedFile);
            header.pad(8);
            performance = new OraclePerformance(game, artwork);
            header.add(performance).size(104, 90).padRight(10);
            var dossier = new Table();
            var chapter = UiText.small("EL ORÁCULO  /  LA ÚLTIMA MENTIRA", skin);
            chapter.setColor(GOLD);
            dossier.add(chapter).left().row();
            dossier.add(UiText.heading(item(view, "story"), skin)).left().row();
            dossier.add(UiText.wrap(UiText.small(item(view, "narrative"), skin))).minWidth(0).growX().left().row();
            dossier.add(UiText.wrap(UiText.small("Objetivo: determina qué hechos ocurrieron usando las evidencias.", skin)))
                    .minWidth(0).growX().left();
            header.add(dossier).minWidth(0).growX();
            opportunities = UiText.accent("", skin);
            var status = new Table();
            status.add(opportunities).row();
            status.add(new CasinoButton("Guía", CasinoButton.Variant.SECONDARY, skin, this::showGuide)).height(25);
            skip = new CasinoButton("Omitir animación", CasinoButton.Variant.SECONDARY, skin, this::completeEvaluation);
            status.add(skip).height(26).row();
            header.add(status).padLeft(8).right();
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
                reconstruction.add(card).growX().minWidth(0).padBottom(5).row();
            }
            var columns = new Table();
            archiveScroll = scroll(archive);
            columns.add(column("Archivo de evidencias", archiveScroll)).uniformX().grow();
            columns.add(column("Reconstrucción", scroll(reconstruction))).uniformX().grow().padLeft(9);
            add(columns).grow().minHeight(80).row();

            dialogue = UiText.wrap(UiText.body("", skin));
            dialogue.setStyle(new Label.LabelStyle(dialogue.getStyle()));
            dialogue.getStyle().background = closedFile;
            add(dialogue).growX().minHeight(40).pad(5, 5, 5, 5).row();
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
                pendingTheory = dispatch;
                performance.enter(Beat.SURPRISE);
                game.audio().play(Cue.BET_COMMIT);
                if (game.ambientMotion() && !game.settings().get(Option.SKIP)) {
                    skip.setVisible(true);
                    skip.enabled(true);
                    dialogue.addAction(Actions.sequence(Actions.alpha(.50f, .18f), Actions.alpha(1f, .55f)));
                    addAction(Actions.delay(OraclePerformance.EVALUATION_SECONDS, Actions.run(() -> {
                        if (pendingTheory == dispatch) completeEvaluation();
                    })));
                } else {
                    completeEvaluation();
                }
            });
            resultSeal = UiText.accent("", skin);
            resultSeal.setAlignment(Align.center);
            add(resultSeal).growX().height(0).row();
            hint = UiText.wrap(UiText.small("", skin));
            var footer = new Table();
            footer.setBackground(closedFile);
            footer.pad(4);
            footer.add(hint).growX().minWidth(0).left().padRight(5);
            footer.add(clear).height(28).row();
            var track = skin.newDrawable(Styles.WHITE, Color.valueOf("494052"));
            track.setMinHeight(5);
            var filled = skin.newDrawable(Styles.WHITE, GOLD);
            filled.setMinHeight(5);
            var progressStyle = new ProgressBar.ProgressBarStyle(track, null);
            progressStyle.knobBefore = filled;
            progress = new ProgressBar(0, facts.size(), 1, false, progressStyle);
            if (game.ambientMotion()) progress.setAnimateDuration(.18f);
            footer.add(progress).colspan(2).growX().height(5).pad(3, 0, 5, 0).row();
            footer.add(submit).colspan(2).growX().height(35);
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

        Beat beat() {
            return performance.beat();
        }

        private void completeEvaluation() {
            // El botón de omisión y el temporizador comparten un único envío.
            var submission = pendingTheory;
            if (submission == null) return;
            pendingTheory = null;
            dialogue.clearActions();
            dialogue.getColor().a = 1f;
            skip.setVisible(false);
            skip.enabled(false);
            submission.run();
        }

        /** Actualiza la escena con el resultado ya validado por la sesión. */
        public void update(RoundView view) {
            boolean submitted = evaluating;
            evaluating = false;
            skip.setVisible(false);
            skip.enabled(false);
            finished = view.finished();
            victory = view.outcome() == RoundOutcome.WON;
            opportunities.setText("Oportunidades: " + item(view, "attempts-remaining"));
            dialogue.setText(view.message());
            dialogue.setColor(view.outcome() == RoundOutcome.WON ? Theme.SUCCESS
                    : view.outcome() == RoundOutcome.LOST ? Theme.RED_HOVER : GOLD);
            String conflict = item(view, "contradiction");
            if (finished) showSeal(victory);
            else if (submitted) performance.enter(conflict.isEmpty() ? Beat.DISAPPOINT : Beat.WARN);
            else performance.enter(Beat.SPEAK);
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

        private void showSeal(boolean won) {
            performance.enter(won ? Beat.WIN : Beat.LOSS);
            resultSeal.setText(won ? "CASO RESUELTO" : "CASO SIN RESOLVER");
            resultSeal.setColor(won ? GOLD : Theme.RED_HOVER);
            getCell(resultSeal).height(25);
            invalidateHierarchy();
            if (game.ambientMotion()) {
                resultSeal.getColor().a = 0f;
                resultSeal.addAction(won
                        ? Actions.sequence(Actions.delay(.16f), Actions.fadeIn(.45f, Interpolation.pow2Out))
                        : Actions.sequence(Actions.delay(.37f), Actions.fadeIn(.50f)));
            }
        }

        public boolean isEvaluating() {
            return evaluating;
        }

        private void refreshCards() {
            progress.setValue(theory.size());
            hint.setText(theory.size() + " / " + facts.size() + " determinados · "
                    + (finished ? "Expediente cerrado" : evaluating ? "Contrastando la teoría…"
                    : theory.size() == facts.size() ? "Teoría lista"
                    : "Faltan hechos por determinar"));
            submit.enabled(!finished && !evaluating && theory.size() == facts.size());
            clear.enabled(!finished && !evaluating && !theory.isEmpty());
            String links = inspected < 0 ? "" : evidence.get(inspected).links;
            for (var card : facts) card.refresh(links.contains(card.name));
            for (int i = 0; i < evidence.size(); i++) evidence.get(i).refresh(i == inspected);
        }

        private void showGuide() {
            if (!evaluating && getStage() != null) OracleTutorial.show(getStage(), skin, artwork);
        }

        private void inspect(int index) {
            if (evaluating || getStage() == null) return;
            inspected = index;
            var card = evidence.get(index);
            card.examined = true;
            if (!finished) performance.enter(Beat.INTRIGUE);
            if (!finished && evidence.stream().noneMatch(e -> e.conflict)) {
                dialogue.setText(index % 2 == 0 ? "Una evidencia aislada puede engañarte."
                        : "La verdad no depende de la suerte.");
            }
            refreshCards();
            var detail = new Dialog("Evidencia " + (index + 1), skin);
            var body = detail.getContentTable();
            var photograph = new Image(card.illustration, Scaling.fit);
            body.add(photograph).size(380, 185).pad(6).row();
            body.add(UiText.wrap(UiText.body(card.clue.getText().toString(), skin))).width(380).pad(6).row();
            body.add(UiText.accent(card.expression + "   ·   Hechos " + letters(card.links), skin)).pad(6);
            detail.button(new CasinoButton("Volver al tablero", CasinoButton.Variant.PRIMARY, skin, null), true);
            detail.key(com.badlogic.gdx.Input.Keys.ESCAPE, true);
            detail.show(getStage(), game.ambientMotion() ? Actions.fadeIn(.18f) : null);
            if (game.ambientMotion()) {
                photograph.setOrigin(Align.center);
                photograph.setScale(.22f, .93f);
                photograph.addAction(Actions.scaleTo(1f, 1f, .28f, Interpolation.pow3Out));
            }
        }

        private static String letters(String links) {
            return String.join(" · ", links.split(""));
        }

        private final class EvidenceCard extends Table {
            private final Label clue;
            private final Label related;
            private final CasinoButton inspect;
            private final Drawable illustration;
            private final String expression;
            private final String links;
            private boolean conflict;
            private boolean examined;

            EvidenceCard(int index, String text, String expression, String links) {
                this.links = links;
                this.expression = expression;
                var art = artwork.evidence(text);
                illustration = art.drawable();
                pad(6);
                clue = UiText.wrap(UiText.small(text, skin));
                related = UiText.small("", skin);
                inspect = new CasinoButton("Abrir evidencia " + (index + 1),
                        CasinoButton.Variant.SECONDARY, skin, () -> inspect(index));
                inspect.setStyle(factStyle(pendingFact.up));
                var heading = UiText.small("EVIDENCIA " + (index + 1) + "  /  " + art.title(), skin);
                heading.setColor(GOLD);
                var preview = new Image(illustration, Scaling.fill);
                // Recorta la foto panorámica al marco y conserva la proporción.
                var frame = new com.badlogic.gdx.scenes.scene2d.ui.Container<>(preview);
                frame.fill();
                frame.setClip(true);
                frame.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ClickListener() {
                    @Override public void clicked(com.badlogic.gdx.scenes.scene2d.InputEvent event, float x, float y) {
                        inspect(index);
                    }
                });
                add(heading).left().row();
                add(frame).growX().minWidth(0).height(100).padTop(5).row();
                add(clue).growX().minWidth(0).left().padTop(5).row();
                var tools = new Table();
                tools.add(related).growX().left();
                tools.add(inspect).height(23);
                add(tools).growX().padTop(4);
            }

            void refresh(boolean selected) {
                setBackground(conflict ? disputedFile : selected ? openFile : closedFile);
                getColor().a = finished && !victory ? .68f : evaluating && !selected ? .62f : 1f;
                inspect.enabled(!evaluating);
                clue.setColor(conflict ? Theme.RED_HOVER : Theme.CREAM);
                related.setText((examined ? "Examinada" : "Por examinar") + "   ·   " + letters(links));
                related.setColor(GOLD);
            }
        }

        private final class FactCard extends Table {
            private final String name;
            private final CasinoButton unknown;
            private final CasinoButton yes;
            private final CasinoButton no;
            private final CasinoButton references;
            private final Label description;

            FactCard(String name, String fact) {
                this.name = name;
                pad(5);
                var text = Character.toUpperCase(fact.charAt(0)) + fact.substring(1);
                description = UiText.wrap(UiText.body(name + "  /  " + text, skin));
                add(description).colspan(4).growX().minWidth(0).left().padBottom(4).row();
                references = new CasinoButton("Pistas", CasinoButton.Variant.SECONDARY, skin, this::showReferences);
                references.setName(name + ":Pistas");
                references.setStyle(factStyle(pendingFact.up));
                unknown = stateButton("Desconocido", "desconocido", null);
                yes = stateButton("Verdadero", "verdadero", true);
                no = stateButton("Falso", "falso", false);
                add(references).height(30).padRight(2);
                for (var button : List.of(yes, no, unknown)) add(button).growX().minWidth(0).height(30).padLeft(2);
            }

            private CasinoButton stateButton(String label, String icon, Boolean value) {
                var button = new CasinoButton(label, CasinoButton.Variant.SECONDARY, skin, () -> {
                    if (evaluating || finished) return;
                    if (value == null) theory.remove(name);
                    else theory.put(name, value);
                    performance.enter(value == null ? Beat.OBSERVE : Beat.THINK);
                    refreshCards();
                    if (game.ambientMotion()) {
                        clearActions();
                        getColor().a = .7f;
                        boolean linked = inspected < 0 || evidence.get(inspected).links.contains(name);
                        addAction(Actions.alpha(linked ? 1f : .72f, .22f));
                    }
                });
                button.setName(name + ":" + label);
                button.add(new Image(artwork.image(icon), Scaling.fit)).size(13).pad(2);
                button.getLabel().setFontScale(.84f);
                return button;
            }

            private void showReferences() {
                var detail = new Dialog("Pistas del hecho " + name, skin);
                for (int i = 0; i < evidence.size(); i++) {
                    int index = i;
                    if (!evidence.get(i).links.contains(name)) continue;
                    detail.getContentTable().add(new CasinoButton("Abrir evidencia " + (i + 1),
                            CasinoButton.Variant.SECONDARY, skin, () -> {
                        detail.hide(null);
                        inspect(index);
                    })).height(36).pad(3).row();
                }
                detail.button(new CasinoButton("Cerrar", CasinoButton.Variant.SECONDARY, skin, null), true);
                detail.show(getStage(), null);
            }

            void refresh(boolean linked) {
                var state = theory.get(name);
                setBackground(linked ? openFile : closedFile);
                description.setColor(linked ? GOLD : Theme.CREAM);
                if (!hasActions()) getColor().a = inspected < 0 || linked ? 1f : .72f;
                unknown.setStyle(state == null ? pendingFact : unselected);
                yes.setStyle(Boolean.TRUE.equals(state) ? confirmedFact : unselected);
                no.setStyle(Boolean.FALSE.equals(state) ? discardedFact : unselected);
                for (var button : List.of(unknown, yes, no)) button.enabled(!evaluating && !finished);
                references.enabled(!evaluating);
            }
        }

    }

    private static String item(RoundView view, String id) {
        return view.items().stream().filter(item -> item.id().equals(id))
                .map(item -> item.value()).findFirst().orElse("");
    }
}
