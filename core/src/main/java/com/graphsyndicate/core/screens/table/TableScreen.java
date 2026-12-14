package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.navigation.ScreenId;
import com.graphsyndicate.core.audio.AudioManager.Cue;
import com.graphsyndicate.core.character.CatReaction;
import com.graphsyndicate.core.character.CharacterEmotion;
import com.graphsyndicate.core.character.TableMood;
import com.graphsyndicate.core.character.TatoReaction;
import com.graphsyndicate.core.ui.TableDialogue;
import com.graphsyndicate.core.ui.ResultReactionOverlay;
import com.graphsyndicate.core.ui.ReplayControl;
import com.graphsyndicate.core.ui.TableCharacterPose;
import com.graphsyndicate.core.screens.BaseScreen;
import com.graphsyndicate.core.screens.MapTravel;
import com.graphsyndicate.core.screens.TicketScreen;
import com.graphsyndicate.core.session.SessionController;
import com.graphsyndicate.core.session.UiStep;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.ChipFlight;
import com.graphsyndicate.core.ui.FeltPanel;
import com.graphsyndicate.core.ui.ResultBanner;
import com.graphsyndicate.core.ui.TableIcon;
import com.graphsyndicate.core.ui.Hud;
import com.graphsyndicate.core.ui.MessageBanner;
import com.graphsyndicate.core.ui.NavigationBar;
import com.graphsyndicate.core.ui.Panel;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.core.ui.theme.Theme;
import com.graphsyndicate.domain.RoundPhase;
import com.graphsyndicate.domain.GameStatus;
import com.graphsyndicate.domain.MoveStatus;
import com.graphsyndicate.domain.map.Vertex;
import com.graphsyndicate.domain.table.ActionOption;
import com.graphsyndicate.domain.table.RoundView;
import com.graphsyndicate.domain.table.RoundOutcome;
import com.graphsyndicate.domain.table.TableType;

import java.util.UUID;


/**
 * Generic minigame screen. On show it asks the controller to enter the round (which calls
 * {@code startRound()} only in READY), then delegates drawing to the {@link RoundRenderer} registered
 * for the table type. Balances and outcomes are read from the session.
 */
public final class TableScreen extends BaseScreen {

    private final SessionController session;
    private final NavigationBar nav;
    private final Hud hud;
    private final MessageBanner banner;
    private final Label roundMessage;
    private final TableDialogue dialogue;
    private final TableCharacterPose tablePose;
    private ResultReactionOverlay overlay;
    private final Cell<?> medallionCell;
    private final Cell<?> reactionCell;
    private final boolean compactTable;
    private boolean revealing;
    private BlackjackRenderer.Board blackjack;
    private PokerRoundRenderer.Board poker;
    private HoldemRenderer.Hand holdem;
    private SlotRenderer.Reels slot;
    private final MapTravel replay = new MapTravel();
    private ReplayControl tableReplay;
    private ReplayControl overlayReplay;
    private RouletteRoundRenderer.Presentation roulette;
    private final RouletteHistoryWidget history;
    private final Table roundBody = new Table();

    public TableScreen(GraphSyndicateGame game) {
        super(game);
        session = game.session();
        boolean rouletteTable = session != null && session.state().currentVertex() == Vertex.ROULETTE;
        boolean oracleTable = session != null && session.state().currentVertex() == Vertex.ORACLE;
        boolean slotTable = session != null && session.state().currentVertex() == Vertex.SLOT;
        compactTable = oracleTable || slotTable || session != null && session.state().currentVertex() == Vertex.POKER;
        if (compactTable) root.pad(14, 22, 14, 22);
        if (rouletteTable) {
            root.padTop(13).padBottom(12);
            if (!game.hasSession()) background.frontPalette("153e33", "ae7843");
        }

        nav = new NavigationBar("Mesa", skin);
        nav.addButton("Mapa", CasinoButton.Variant.SECONDARY, () -> {
            if (!revealing && !replay.locked()) goTo(ScreenId.MAP);
        });
        nav.addButton(compactTable ? "Abandonar" : "Abandonar partida", CasinoButton.Variant.DANGER, () -> {
            if (!revealing && !replay.locked()) confirmAbandon();
        });
        hud = new Hud(game, rouletteTable, compactTable);
        history = rouletteTable ? new RouletteHistoryWidget(skin, game.rouletteHistory().numbers()) : null;
        var presentation = session == null ? null : session.presentation();
        trackCharacterActivity(presentation);
        tablePose = presentation != null && !rouletteTable ? new TableCharacterPose(game, presentation) : null;
        banner = new MessageBanner(skin);
        dialogue = new TableDialogue(game, skin);

        boolean characterStage = presentation != null && game.characterArt().available();
        Panel panel = new FeltPanel(skin, !characterStage);
        if (rouletteTable) panel.pad(9, 16, 9, 16);
        panel.top();
        roundMessage = UiText.wrap(UiText.body("", skin));
        if (!rouletteTable && !slotTable) panel.add(roundMessage).growX().left().pad(2, 12, 0, 12).row();
        Table content = new Table();
        content.add(roundBody).grow();
        if (rouletteTable) {
            reactionCell = null;
            Panel footer = new Panel(skin, Panel.Look.DARK);
            footer.pad(5, 9, 5, 14);
            medallionCell = presentation == null ? null : footer.add(hud.medallion()).size(338, 157).padRight(20);
            Table status = new Table();
            status.add(UiText.muted("Estado de la ronda", skin)).left().row();
            status.add(new Stack(roundMessage, banner)).growX().height(56);
            footer.add(status).growX().minWidth(160).left();
            footer.add(history).width(450).padLeft(12);
            panel.add(content).grow().row();
            panel.add(footer).growX().padTop(8);
        } else if (presentation != null) {
            Table side = new Panel(skin, Panel.Look.DARK);
            side.pad(6);
            reactionCell = characterStage ? side.add(tablePose).size(174, oracleTable ? 105 : 205) : null;
            if (reactionCell != null) {
                side.row();
            }
            medallionCell = side.add(hud.medallion()).size(Theme.MEDALLION_WIDTH, Theme.MEDALLION_HEIGHT);
            content.add(side).width(Theme.MEDALLION_WIDTH + 12).padLeft(Theme.PAD_M).bottom();
        } else {
            medallionCell = null;
            reactionCell = null;
        }
        if (!rouletteTable) panel.add(content).grow().padTop(slotTable ? 0 : Theme.PAD_M);

        if (compactTable) {
            Table header = new Table();
            header.add(nav).growX();
            header.add(hud).padLeft(8);
            root.add(header).growX().row();
            root.add(banner).growX().height(new com.badlogic.gdx.scenes.scene2d.ui.Value() {
                        @Override public float get(com.badlogic.gdx.scenes.scene2d.Actor actor) {
                            return banner.isVisible() ? banner.getPrefHeight() : 0;
                        }
                    }).row();
        } else {
            root.add(nav).growX().row();
            root.add(hud).growX().padTop(Theme.PAD_S).row();
            if (!rouletteTable) root.add(banner).growX().minHeight(40).padTop(Theme.PAD_S).row();
        }
        root.add(panel).grow().padTop(Theme.PAD_S).row();
        if (presentation != null) root.add(dialogue).growX().height(34).padTop(4);
    }

    @Override
    protected void layout(boolean tall) {
        if (medallionCell != null && tablePose != null) {
            medallionCell.height(tall ? Theme.MEDALLION_TALL_HEIGHT : Theme.MEDALLION_HEIGHT);
            if (reactionCell != null) {
                reactionCell.height(session.state().currentVertex() == Vertex.ORACLE ? 105 : tall ? 242 : 205);
            }
            medallionCell.getTable().invalidateHierarchy();
        }
    }

    @Override
    protected void onShow() {
        if (session == null) {
            goTo(ScreenId.MAIN_MENU);
            return;
        }
        boolean starting = session.roundPhase() == RoundPhase.READY;
        UiStep step = session.enterRound();
        apply(step);
        if (starting && step.kind() == UiStep.Kind.SHOW_ROUND && step.round().table() == TableType.POKER) {
            hud.medallion().react(CharacterEmotion.THOUGHTFUL, CatReaction.TOUCH_CARD);
        }
    }

    private void onAction(ActionOption option) {
        if (revealing || game.navigator().hasPending()) {
            return;
        }
        if (roulette != null || poker != null || slot != null) revealing = true;
        UiStep step = session.act(option);
        if (holdem != null && game.ambientMotion()
                && (step.kind() == UiStep.Kind.SHOW_ROUND || step.kind() == UiStep.Kind.ROUND_FINISHED)) {
            revealing = true;
            roundMessage.setText("El rival observa el bote");
            roundBody.addAction(Actions.sequence(Actions.delay(.42f), Actions.run(() -> presentAction(option, step))));
            return;
        }
        presentAction(option, step);
    }

    private void presentAction(ActionOption option, UiStep step) {
        if (step.kind() != UiStep.Kind.ROUND_FINISHED) {
            revealing = false;
            if (blackjack != null && step.kind() == UiStep.Kind.STAY) blackjack.enable(true);
            if (poker != null && step.kind() == UiStep.Kind.STAY) poker.ready();
            if (holdem != null && step.kind() == UiStep.Kind.STAY) holdem.ready(true);
            if (roulette != null && step.kind() == UiStep.Kind.STAY) roulette.reject();
            apply(step);
            return;
        }

        if (step.round().table() == TableType.ORACLE && game.ambientMotion()) {
            revealing = true;
            banner.show("Oráculo · Cada decisión tiene una consecuencia.", MessageBanner.Tone.INFO);
            game.audio().play(Cue.DIALOGUE);
            roundBody.addAction(Actions.sequence(Actions.delay(.85f), Actions.run(() -> showResolvedAction(step))));
            return;
        }
        if (slot != null) {
            reactAtSlot(CharacterEmotion.FOCUSED, CatReaction.WATCH, TatoReaction.ALERT);
            slot.reveal(step.round(), () -> reactAtSlot(CharacterEmotion.NERVOUS, CatReaction.WATCH, TatoReaction.WATCH),
                    () -> showResolvedAction(step));
            return;
        }
        if (roulette != null) {
            var winner = RouletteRoundRenderer.winningNumber(step.round());
            if (winner.isPresent()) {
                game.audio().play(Cue.BET_COMMIT);
                hud.medallion().react(CharacterEmotion.NERVOUS, CatReaction.TRACK_BALL);
                roundMessage.setText("Giro en curso");
                boolean recorded = game.rouletteHistory().record(UUID.randomUUID(), step);
                roulette.spinTo(winner.getAsInt(), game.ambientMotion(), () -> {
                    if (recorded) history.reveal(game.rouletteHistory().numbers(), game.ambientMotion());
                    showResolvedAction(step);
                });
                return;
            }
            revealing = false;
            apply(step);
            banner.show("La rueda no recibió un número válido. Consulta el resultado de la mesa.",
                    MessageBanner.Tone.ERROR);
            return;
        }
        if (poker != null) {
            roundMessage.setText("Mesa de Póker");
            poker.finish(step.round(), option.action() == com.graphsyndicate.domain.games.poker.PokerAction.FOLD,
                    () -> showResolvedAction(step));
        } else showResolvedAction(step);
    }

    private void showResolvedAction(UiStep step) {
        revealing = false;
        if (slot != null && step.round().table() == TableType.SLOT) {
            var celebration = slot.showResult(step.round(), step.paidOut());
            presentMood(step.round());
            if (celebration.jackpot) {
                reactAtSlot(CharacterEmotion.CELEBRATING, CatReaction.DANCE, TatoReaction.JACKPOT);
            } else if (celebration.won) {
                reactAtSlot(CharacterEmotion.SURPRISED, CatReaction.TOUCH_CHIP, TatoReaction.CHIPS);
            } else {
                reactAtSlot(CharacterEmotion.SAD, CatReaction.COMFORT, TatoReaction.COMFORT);
            }
            hud.update(session.state(), session.roundPhase());
            hud.updateStatus(session.gameStatus());
            scheduleDeparture(game.ambientMotion() ? celebration.jackpot ? 5f : 4f : 2f,
                    session.gameStatus() == GameStatus.IN_PROGRESS ? ScreenId.MAP : ScreenId.RESULT);
            return;
        }
        apply(step);
        if (holdem != null && !session.slotBonusReady() && session.gameStatus() == GameStatus.IN_PROGRESS) {
            holdem.addAction(Actions.sequence(Actions.delay(holdem.revealTime), Actions.run(() -> {
                presentMood(step.round());
                if (step.paidOut() > 0) showPayout(step.paidOut(), step.round().outcome() == RoundOutcome.WON);
            })));
            return;
        }
        if (session.slotBonusReady()) {
            revealing = true;
            banner.show("Bonus SLOT · entrada gratuita", MessageBanner.Tone.SUCCESS);
            float revealTime = blackjack != null ? blackjack.revealTime : holdem != null ? holdem.revealTime : 0;
            scheduleDeparture(revealTime + (game.ambientMotion() ? 1.8f : .55f), ScreenId.TABLE);
            return;
        }
        if (session.gameStatus() != GameStatus.IN_PROGRESS) {
            revealing = true;
            if (step.round().table() == TableType.ORACLE) {
                reactToResult(step.round().outcome() == RoundOutcome.WON);
                return;
            }
            float revealTime = blackjack != null ? blackjack.revealTime : holdem != null ? holdem.revealTime : 0;
            scheduleDeparture(revealTime + (game.ambientMotion() ? 2.2f : 1f), ScreenId.RESULT);
            return;
        }
        if (blackjack != null) {
            if (step.round().outcome() == RoundOutcome.WON || step.round().outcome() == RoundOutcome.LOST) {
                blackjack.addAction(Actions.sequence(Actions.delay(blackjack.revealTime + (game.ambientMotion() ? .85f : 0f)),
                        Actions.run(() -> {
                            if (overlay == null && !game.navigator().hasPending())
                                showResultOverlay(step.round(), step.paidOut(), step.round().outcome() == RoundOutcome.WON);
                        })));
            }
            return;
        }
        if (step.round().table() == TableType.ORACLE) {
            reactToResult(step.round().outcome() == RoundOutcome.WON);
            return;
        }
        RoundOutcome outcome = step.round().outcome();
        if (outcome == RoundOutcome.WON || outcome == RoundOutcome.LOST) {
            boolean won = outcome == RoundOutcome.WON;
            reactToResult(won);
            // Poker reaches this point after its final deal and hand reveal have finished.
            if (roulette == null) {
                showResultOverlay(step.round(), step.paidOut(), won);
            } else {
                // Leave the winning pocket and the official balance visible before the overlay.
                roundBody.addAction(Actions.sequence(Actions.delay(game.ambientMotion() ? 1.6f : .65f),
                        Actions.run(() -> {
                            if (!game.navigator().hasPending()) showResultOverlay(step.round(), step.paidOut(), won);
                        })));
            }
        } else if (step.paidOut() > 0 && outcome != RoundOutcome.PENDING) {
            game.audio().play(Cue.REFUND);
            showPayout(step.paidOut(), false);
        }
    }

    private void scheduleDeparture(float delay, ScreenId destination) {
        roundBody.addAction(Actions.sequence(Actions.delay(delay), Actions.run(() -> {
            if (!game.navigator().hasPending()) goTo(destination);
        })));
    }

    private void reactAtSlot(CharacterEmotion emotion, CatReaction cat, TatoReaction dog) {
        var character = session.character();
        if (character != null) hud.medallion().react(emotion, character.hasCat() ? cat : dog);
    }

    private void reactToResult(boolean won) {
        game.audio().play(won ? Cue.PROFILE_WIN : Cue.PROFILE_LOSS, 1f, 0f);
        var character = session.character();
        if (character != null) {
            CharacterEmotion emotion = won
                    ? (character.hasCat() ? CharacterEmotion.HAPPY : CharacterEmotion.CELEBRATING)
                    : (character.hasCat() ? CharacterEmotion.DEFEATED : CharacterEmotion.FRUSTRATED);
            hud.medallion().react(emotion, session.companionRoundReaction());
        }
    }

    private void showResultOverlay(RoundView view, int amount, boolean won) {
        String payout = amount == UiStep.UNKNOWN_PAYOUT ? null : roulette != null
                ? "Premio bruto: " + amount + " fichas" : payoutText(view.outcome(), amount);
        overlayReplay = roulette == null && blackjack == null ? null : new ReplayControl(skin, this::playAgain);
        refreshReplay(null);
        overlay = new ResultReactionOverlay(game, view, session.character(), session.companionRoundReaction(),
                payout, session.state().tokens(), () -> closePresentation(amount, won), () -> {
                    if (!replay.locked()) goTo(ScreenId.MAP);
                },
                blackjack != null ? blackjack.scoreline(skin) : poker == null ? null : PokerComparison.create(skin, view, game.ambientMotion()), overlayReplay, roulette == null ? null : new RouletteHistoryWidget(skin, game.rouletteHistory().numbers()));
        stage.cancelTouchFocus();
        stage.addActor(overlay);
        stage.setKeyboardFocus(overlay);
        stage.setScrollFocus(overlay);
    }

    private void closePresentation(int amount, boolean won) {
        if (overlay != null) {
            if (replay.locked() || game.navigator().hasPending()) return;
            stage.unfocus(overlay);
            overlay.remove();
            overlay = null;
            overlayReplay = null;
            hud.medallion().finishReaction();
            if (poker == null && blackjack == null) showPayout(amount, won);
        }
    }

    private void playAgain() {
        if (revealing || replay.locked() || game.navigator().hasPending()) return;
        var option = MapTravel.repeatOption(session);
        if (option == null || !option.enabled()) {
            refreshReplay(null);
            return;
        }
        MoveStatus status = replay.request(session, option);
        if (status != MoveStatus.SUCCESS) {
            refreshReplay(status);
            game.audio().play(Cue.ERROR);
            return;
        }
        var arrival = replay.finish();
        refreshReplay(null);
        game.openAcceptedTable(new TicketScreen.Admission(arrival.confirmed().currentVertex(),
                arrival.charged(), arrival.before().tokens(), arrival.confirmed().tokens()));
    }

    private void refreshReplay(MoveStatus failure) {
        var option = MapTravel.repeatOption(session);
        if (tableReplay != null) tableReplay.update(option, failure, replay.locked());
        if (overlayReplay != null) overlayReplay.update(option, failure, replay.locked());
    }

    private void showPayout(int amount, boolean won) {
        if (amount > 0 && game.ambientMotion()) {
            ChipFlight flight = new ChipFlight(game, amount, ChipFlight.anchor(roundBody, .66f, .43f),
                    hud.tokenAnchor(), .13f, false, won);
            stage.addActor(flight);
            flight.addAction(Actions.sequence(Actions.delay(3.15f), Actions.removeActor()));
        }
    }

    private String payoutText(RoundOutcome outcome, int paidOut) {
        if (slot != null || poker != null || holdem != null || blackjack != null) return "Premio bruto: " + paidOut + " fichas";
        if (outcome == RoundOutcome.WON) {
            long gain = (long) paidOut - session.acceptedEntryCost();
            return gain > 0 ? "Ganancia neta: +" + gain + " fichas" : "Premio: " + paidOut + " fichas";
        }
        if (outcome == RoundOutcome.LOST && paidOut == 0) {
            return "Entrada perdida: " + session.acceptedEntryCost() + " fichas";
        }
        return "Devolución: " + paidOut + " fichas";
    }

    private void apply(UiStep step) {
        switch (step.kind()) {
            case SHOW_ROUND -> {
                showRound(step.round(), step.paidOut());
                if (blackjack != null || compactTable) banner.clearMessage();
                else banner.show(step.message(), MessageBanner.Tone.INFO);
            }
            case ROUND_FINISHED -> {
                showRound(step.round(), step.paidOut());
                if (blackjack != null || compactTable) banner.clearMessage();
                else banner.show(poker == null ? step.message() : null, MessageBanner.Tone.INFO);
            }
            case STAY -> {
                game.audio().play(Cue.ERROR);
                banner.show(step.message(), MessageBanner.Tone.WARNING);
            }
            case RETURN_TO_MAP -> {
                game.audio().play(Cue.ERROR);
                game.postNotice(step.message());
                goTo(ScreenId.MAP);
                return;
            }
            case OPEN_TABLE -> {
                // Not produced while a table is shown.
            }
        }
        hud.update(session.state(), session.roundPhase(), roulette == null || step.kind() != UiStep.Kind.ROUND_FINISHED);
        hud.updateStatus(session.gameStatus());
    }

    private void showRound(RoundView view, int paidOut) {
        nav.setTitle(view.table() == TableType.ROULETTE ? "Ruleta" : view.title());
        if (tablePose != null) {
            tablePose.watch(view.table());
        }
        nav.setIcon(new TableIcon(view.table(), skin));
        RoundRenderer renderer = game.roundRenderers().forTable(view.table());
        if (roulette == null || !view.finished() || RouletteRoundRenderer.winningNumber(view).isEmpty()) {
            roundBody.clearChildren();
            var board = renderer instanceof BlackjackRenderer && blackjack != null
                    ? new BlackjackRenderer.Board(view, blackjack.view, skin, this::onAction, game.ambientMotion(), game.audio()::play)
                    : holdem != null && HoldemRenderer.supports(view)
                    ? new HoldemRenderer.Hand(game, view, holdem.view, skin, this::onAction)
                    : renderer.render(view, skin, this::onAction);
            blackjack = board instanceof BlackjackRenderer.Board hand ? hand : null;
            slot = board instanceof SlotRenderer.Reels reels ? reels : null;
            holdem = board instanceof HoldemRenderer.Hand hand ? hand : null;
            poker = board instanceof PokerRoundRenderer.Board cards ? cards : null;
            roulette = board instanceof RouletteRoundRenderer.Presentation specialized ? specialized : null;
            roundBody.add(board).grow();
            if ((poker == null && blackjack == null) || !view.finished()) roundBody.row();
        }
        if (holdem != null && holdem.revealTime > 0) {
            if (!view.finished()) holdem.addAction(Actions.sequence(Actions.delay(holdem.revealTime),
                    Actions.run(() -> presentMood(view))));
        } else if (blackjack == null || blackjack.revealTime == 0) {
            presentMood(view);
        } else if (!view.finished()) {
            blackjack.addAction(Actions.sequence(Actions.delay(blackjack.revealTime),
                    Actions.run(() -> presentMood(view))));
        }
        if (roulette != null) {
            roundMessage.setText(view.finished() ? "Resultado confirmado" : "Elige una apuesta y confirma el giro");
            if (view.finished()) {
                tableReplay = new ReplayControl(skin, this::playAgain);
                refreshReplay(null);
                roulette.showResult(view, paidOut, session.state().tokens(), () -> {
                    if (!replay.locked()) goTo(ScreenId.MAP);
                }, tableReplay);
            }
        } else {
            roundMessage.setText(poker == null ? view.message()
                    : "Entrada: " + session.acceptedEntryCost() + " fichas   ·   "
                    + (view.finished() ? "Mano terminada" : "Tu turno"));
            if (view.finished() && blackjack != null) {
                roundMessage.setText("Revelando la mano");
                Table result = resultPanel(view, paidOut);
                roundBody.add(result).padLeft(8);
                result.setVisible(false);
                blackjack.addAction(Actions.sequence(Actions.delay(blackjack.revealTime), Actions.run(() -> {
                    result.setVisible(true);
                    roundMessage.setText(view.message());
                    if (view.outcome() == RoundOutcome.DRAW) game.audio().play(Cue.REFUND);
                    else reactToResult(view.outcome() == RoundOutcome.WON);
                    presentMood(view);
                })));
            } else if (view.finished()) {
                Table result = resultPanel(view, paidOut);
                roundBody.add(result).padTop(Theme.PAD_S);
                if (holdem != null && holdem.revealTime > 0) {
                    result.setVisible(false);
                    holdem.addAction(Actions.sequence(Actions.delay(holdem.revealTime), Actions.run(() -> {
                        result.setVisible(true);
                        roundMessage.setText(view.message());
                    })));
                    roundMessage.setText("Revelando la mano");
                }
            }
        }
    }

    private void presentMood(RoundView view) {
        var character = session.character();
        if (character == null) return;
        boolean analytical = character.hasCat();
        var mood = TableMood.atTable(view, session.state().tokens(), session.acceptedEntryCost(),
                session.state().winStreak());
        hud.medallion().rest(mood.emotion(analytical));
        dialogue.show(view.table(), mood, character.name(), analytical);
    }

    private Table resultPanel(RoundView view, int paidOut) {
        if (holdem != null || view.table() == TableType.ORACLE) {
            Table footer = new Table();
            var outcome = UiText.accent(com.graphsyndicate.core.ui.DisplayText.outcome(view.outcome()), skin);
            outcome.setColor(switch (view.outcome()) {
                case WON -> Theme.SUCCESS;
                case LOST -> Theme.RED_HOVER;
                default -> Theme.CREAM;
            });
            Table settlement = new Table();
            settlement.add(outcome).padRight(10);
            if (holdem != null) {
                if (paidOut != UiStep.UNKNOWN_PAYOUT)
                    settlement.add(UiText.body(payoutText(view.outcome(), paidOut), skin));
                tableReplay = new ReplayControl(skin, this::playAgain);
                refreshReplay(null);
            }
            footer.add(settlement).colspan(holdem != null ? 2 : 1).padBottom(4).row();
            if (holdem != null) footer.add(tableReplay).padRight(8);
            footer.add(new CasinoButton(session.gameStatus() == GameStatus.IN_PROGRESS ? "Volver al mapa" : "Ver desenlace",
                    CasinoButton.Variant.SECONDARY, skin, () -> goTo(
                            session.gameStatus() == GameStatus.IN_PROGRESS ? ScreenId.MAP : ScreenId.RESULT)))
                    .height(44);
            return footer;
        }
        ResultBanner result = new ResultBanner(view.outcome(), skin);
        if (game.ambientMotion()) {
            result.reveal();
        }
        if (poker != null && (view.outcome() == RoundOutcome.WON || view.outcome() == RoundOutcome.LOST
                || view.outcome() == RoundOutcome.DRAW)) {
            result.add(PokerComparison.create(skin, view, false)).padBottom(6).row();
        }
        if (paidOut != UiStep.UNKNOWN_PAYOUT) {
            result.add(UiText.accent(payoutText(view.outcome(), paidOut), skin)).row();
        }
        result.add(UiText.body("Saldo actual: " + session.state().tokens() + " fichas", skin)).padBottom(Theme.PAD_M).row();
        if (blackjack != null) {
            tableReplay = new ReplayControl(skin, this::playAgain);
            refreshReplay(null);
            result.add(tableReplay).growX().padBottom(4).row();
            result.add(new CasinoButton("Ver resumen", CasinoButton.Variant.PRIMARY, skin,
                    () -> {
                        if (overlay != null) return;
                        if (view.outcome() == RoundOutcome.DRAW)
                            new com.graphsyndicate.core.ui.PokerSummaryDialog(view, paidOut, session.state().tokens(), skin).show(stage, null);
                        else showResultOverlay(view, paidOut, view.outcome() == RoundOutcome.WON);
                    })).height(40).row();
        }
        Table choices = poker == null ? result : new Table();
        if (poker != null) {
            choices.add(new PokerControl("Ver resumen", CasinoButton.Variant.PRIMARY, skin, () -> {
                if (overlay != null) return;
                if (view.outcome() == RoundOutcome.WON || view.outcome() == RoundOutcome.LOST) {
                    showResultOverlay(view, paidOut, view.outcome() == RoundOutcome.WON);
                    return;
                }
                var summary = new com.graphsyndicate.core.ui.PokerSummaryDialog(view, paidOut, session.state().tokens(), skin);
                summary.show(stage, null);
            })).minWidth(142).height(48).padRight(4);
        }
        CasinoButton map = poker == null
                ? new CasinoButton(session.gameStatus() == GameStatus.IN_PROGRESS ? "Volver al mapa" : "Ver desenlace",
                        CasinoButton.Variant.PRIMARY, skin, () -> goTo(
                                session.gameStatus() == GameStatus.IN_PROGRESS ? ScreenId.MAP : ScreenId.RESULT))
                : new PokerControl("Volver al mapa", CasinoButton.Variant.SECONDARY, skin, () -> goTo(ScreenId.MAP));
        choices.add(map).minWidth(poker == null ? Theme.BUTTON_MIN_WIDTH : 142).height(poker == null ? Theme.BUTTON_HEIGHT : 48);
        if (poker != null) result.add(choices);
        return result;
    }
}
