package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.navigation.ScreenId;
import com.graphsyndicate.core.screens.BaseScreen;
import com.graphsyndicate.core.session.SessionController;
import com.graphsyndicate.core.session.UiStep;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.FeltPanel;
import com.graphsyndicate.core.ui.ResultBanner;
import com.graphsyndicate.core.ui.TableIcon;
import com.graphsyndicate.core.ui.Hud;
import com.graphsyndicate.core.ui.MessageBanner;
import com.graphsyndicate.core.ui.NavigationBar;
import com.graphsyndicate.core.ui.Panel;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.core.ui.theme.Theme;
import com.graphsyndicate.domain.ActionOption;
import com.graphsyndicate.domain.RoundView;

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
    private final Table roundBody = new Table();

    public TableScreen(GraphSyndicateGame game) {
        super(game);
        session = game.session();

        nav = new NavigationBar("Mesa", skin);
        nav.addButton("Mapa", CasinoButton.Variant.SECONDARY, () -> goTo(ScreenId.MAP));
        nav.addButton("Abandonar partida", CasinoButton.Variant.DANGER, this::confirmAbandon);
        hud = new Hud(skin);
        banner = new MessageBanner(skin);

        Panel panel = new FeltPanel(skin, true);
        panel.top();
        roundMessage = UiText.wrap(UiText.body("", skin));
        panel.add(roundMessage).growX().left().pad(2, 49, 0, 49).row();
        panel.add(roundBody).grow().padTop(Theme.PAD_M);

        root.add(nav).growX().row();
        root.add(hud).growX().padTop(Theme.PAD_S).row();
        root.add(banner).growX().minHeight(40).padTop(Theme.PAD_S).row();
        root.add(panel).grow().padTop(Theme.PAD_S);
    }

    @Override
    protected void onShow() {
        if (session == null) {
            goTo(ScreenId.MAIN_MENU);
            return;
        }
        apply(session.enterRound());
    }

    private void onAction(ActionOption option) {
        apply(session.act(option));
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
            case STAY -> banner.show(step.message(), MessageBanner.Tone.WARNING);
            case RETURN_TO_MAP -> {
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
            result.add(UiText.accent("Devolución acreditada: " + paidOut + " fichas", skin)).row();
        }
        result.add(UiText.body("Saldo actual: " + session.state().tokens() + " fichas", skin)).padBottom(Theme.PAD_M).row();
        result.add(new CasinoButton("Volver al mapa", CasinoButton.Variant.PRIMARY, skin, () -> goTo(ScreenId.MAP)))
                .minWidth(Theme.BUTTON_MIN_WIDTH).height(Theme.BUTTON_HEIGHT);
        return result;
    }
}
