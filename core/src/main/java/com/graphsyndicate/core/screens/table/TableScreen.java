package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.navigation.ScreenId;
import com.graphsyndicate.core.audio.AudioManager.Cue;
import com.graphsyndicate.core.character.CatReaction;
import com.graphsyndicate.core.character.CharacterEmotion;
import com.graphsyndicate.core.ui.ResultReactionOverlay;
import com.graphsyndicate.core.ui.TableCharacterPose;
import com.graphsyndicate.core.screens.BaseScreen;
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
import com.graphsyndicate.domain.table.ActionOption;
import com.graphsyndicate.domain.table.RoundView;
import com.graphsyndicate.domain.table.RoundOutcome;
import com.graphsyndicate.domain.table.TableType;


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
    private final TableCharacterPose tablePose;
    private ResultReactionOverlay overlay;
    private final Cell<?> medallionCell;
    private final Cell<?> reactionCell;
    private boolean revealing;
    private final Table roundBody = new Table();

    public TableScreen(GraphSyndicateGame game) {
        super(game);
        session = game.session();

        nav = new NavigationBar("Mesa", skin);
        nav.addButton("Mapa", CasinoButton.Variant.SECONDARY, () -> goTo(ScreenId.MAP));
        nav.addButton("Abandonar partida", CasinoButton.Variant.DANGER, this::confirmAbandon);
        hud = new Hud(game);
        var presentation = session == null ? null : session.presentation();
        trackCharacterActivity(presentation);
        tablePose = presentation != null ? new TableCharacterPose(game, presentation) : null;
        banner = new MessageBanner(skin);

        boolean characterStage = presentation != null && game.characterArt().available();
        Panel panel = new FeltPanel(skin, !characterStage);
        panel.top();
        roundMessage = UiText.wrap(UiText.body("", skin));
        panel.add(roundMessage).growX().left().pad(2, 49, 0, 49).row();
        Table content = new Table();
        content.add(roundBody).grow();
        if (presentation != null) {
            Table side = new Panel(skin, Panel.Look.DARK);
            side.pad(6);
            reactionCell = characterStage ? side.add(tablePose).size(174, 205) : null;
            if (reactionCell != null) {
                side.row();
            }
            medallionCell = side.add(hud.medallion()).size(Theme.MEDALLION_WIDTH, Theme.MEDALLION_HEIGHT);
            content.add(side).width(Theme.MEDALLION_WIDTH + 12).padLeft(Theme.PAD_M).bottom();
        } else {
            medallionCell = null;
            reactionCell = null;
        }
        panel.add(content).grow().padTop(Theme.PAD_M);

        root.add(nav).growX().row();
        root.add(hud).growX().padTop(Theme.PAD_S).row();
        root.add(banner).growX().minHeight(40).padTop(Theme.PAD_S).row();
        root.add(panel).grow().padTop(Theme.PAD_S);
    }

    @Override
    protected void layout(boolean tall) {
        if (medallionCell != null) {
            medallionCell.height(tall ? Theme.MEDALLION_TALL_HEIGHT : Theme.MEDALLION_HEIGHT);
            if (reactionCell != null) {
                reactionCell.height(tall ? 242 : 205);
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
        UiStep step = session.act(option);
        if (step.kind() != UiStep.Kind.ROUND_FINISHED) {
            apply(step);
            return;
        }

        boolean roulette = step.round().table() == TableType.ROULETTE;
        if (roulette) {
            game.audio().play(Cue.CHIP_SELECT);
            game.audio().play(Cue.BET_COMMIT);
        }
        if (roulette && game.ambientMotion()) {
            revealing = true;
            hud.medallion().react(CharacterEmotion.NERVOUS, CatReaction.TRACK_BALL);
            roundBody.clearChildren();
            roundBody.add(new RouletteReveal(skin, game.audio(), () -> showResolvedAction(step))).size(265);
        } else {
            if (roulette) {
                game.audio().play(Cue.WHEEL_RESULT);
            }
            showResolvedAction(step);
        }
    }

    private void showResolvedAction(UiStep step) {
        revealing = false;
        apply(step);
        respondToResult(step.round(), step.paidOut());
    }

    private void respondToResult(RoundView view, int amount) {
        RoundOutcome outcome = view.outcome();
        boolean won = outcome == RoundOutcome.WON;
        if (won || outcome == RoundOutcome.LOST) {
            game.audio().play(won ? Cue.PROFILE_WIN : Cue.PROFILE_LOSS, 1f, 0f);
            var character = session.character();
            if (character != null) {
                CharacterEmotion emotion = won
                        ? (character.hasCat() ? CharacterEmotion.HAPPY : CharacterEmotion.CELEBRATING)
                        : (character.hasCat() ? CharacterEmotion.DEFEATED : CharacterEmotion.FRUSTRATED);
                hud.medallion().react(emotion, session.companionRoundReaction());
            }
            overlay = new ResultReactionOverlay(game, view, character, session.companionRoundReaction(),
                    amount == UiStep.UNKNOWN_PAYOUT ? null : payoutText(outcome, amount),
                    session.state().tokens(), () -> closePresentation(amount, won), () -> goTo(ScreenId.MAP));
            stage.cancelTouchFocus();
            stage.addActor(overlay);
            stage.setKeyboardFocus(overlay);
            stage.setScrollFocus(overlay);
            return;
        }
        if (amount > 0 && outcome != RoundOutcome.PENDING) {
            game.audio().play(Cue.REFUND);
            showPayout(amount, false);
        }
    }

    private void closePresentation(int amount, boolean won) {
        if (overlay != null) {
            overlay.remove();
            overlay = null;
            hud.medallion().finishReaction();
            showPayout(amount, won);
        }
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
                banner.show(step.message(), MessageBanner.Tone.INFO);
            }
            case ROUND_FINISHED -> {
                showRound(step.round(), step.paidOut());
                banner.show(step.message(), MessageBanner.Tone.INFO);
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
        hud.update(session.state(), session.roundPhase());
    }

    private void showRound(RoundView view, int paidOut) {
        nav.setTitle(view.title());
        if (tablePose != null) {
            tablePose.watch(view.table());
        }
        if (view.finished()) {
            hud.medallion().rest(CharacterEmotion.NEUTRAL);
        } else {
            boolean humo = session.character() != null && session.character().hasCat();
            hud.medallion().rest(switch (view.table()) {
                case ROULETTE -> humo ? CharacterEmotion.FOCUSED : CharacterEmotion.NERVOUS;
                case POKER -> humo ? CharacterEmotion.THOUGHTFUL : CharacterEmotion.CONFIDENT;
                case BLACKJACK -> CharacterEmotion.FOCUSED;
                case ORACLE -> CharacterEmotion.THOUGHTFUL;
                case SLOT -> CharacterEmotion.SURPRISED;
            });
        }
        nav.setIcon(new TableIcon(view.table(), skin));
        roundMessage.setText(view.message());
        roundBody.clearChildren();
        RoundRenderer renderer = game.roundRenderers().forTable(view.table());
        roundBody.add(renderer.render(view, skin, this::onAction)).grow().row();
        if (view.finished()) {
            roundBody.add(resultPanel(view, paidOut)).padTop(Theme.PAD_M);
        }
    }

    private Table resultPanel(RoundView view, int paidOut) {
        ResultBanner result = new ResultBanner(view.outcome(), skin);
        if (game.ambientMotion()) {
            result.reveal();
        }
        if (paidOut != UiStep.UNKNOWN_PAYOUT) {
            result.add(UiText.accent(payoutText(view.outcome(), paidOut), skin)).row();
        }
        result.add(UiText.body("Saldo actual: " + session.state().tokens() + " fichas", skin)).padBottom(Theme.PAD_M).row();
        result.add(new CasinoButton("Volver al mapa", CasinoButton.Variant.PRIMARY, skin, () -> goTo(ScreenId.MAP)))
                .minWidth(Theme.BUTTON_MIN_WIDTH).height(Theme.BUTTON_HEIGHT);
        return result;
    }
}
