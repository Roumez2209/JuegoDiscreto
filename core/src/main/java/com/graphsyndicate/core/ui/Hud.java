package com.graphsyndicate.core.ui;

import com.badlogic.gdx.math.Vector2;
import java.util.function.Consumer;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.graphsyndicate.core.ui.theme.Theme;
import com.graphsyndicate.domain.GameState;
import com.graphsyndicate.domain.GameStatus;
import com.graphsyndicate.domain.MoveOption;
import com.graphsyndicate.domain.MoveStatus;
import com.graphsyndicate.domain.RoundPhase;

/** Compact readout shared by the map and every table. */
public class Hud extends Panel {

    private final Label location;
    private final Label phase;
    private final Label status;
    private final Label completed;
    private final Label oracle;
    private final TokenIndicator tokens;
    private final StreakIndicator streak;
    private final CharacterEmotionWidget medallion;
    private Integer shownBalance;

    public Hud(GraphSyndicateGame game) {
        this(game, false);
    }

    public Hud(GraphSyndicateGame game, boolean map) {
        this(game, map, false);
    }

    public Hud(GraphSyndicateGame game, boolean map, boolean compact) {
        super(game.skin(), Look.DARK);
        Skin skin = game.skin();
        var presentation = game.session() == null ? null : game.session().presentation();
        medallion = new CharacterEmotionWidget(game, presentation, CharacterEmotionWidget.Mount.HUD);
        location = map ? UiText.heading("", skin) : null;
        phase = map ? UiText.small("", skin) : UiText.accent("", skin);
        status = UiText.small("", skin);
        completed = UiText.muted("", skin);
        oracle = UiText.muted("", skin);
        tokens = new TokenIndicator(skin);
        tokens.accent(game.characterTheme().route());
        streak = new StreakIndicator(skin);
        pad(4, compact ? 6 : Theme.PAD_M, 4, compact ? 6 : Theme.PAD_M);
        if (map) {
            Table session = new Table();
            session.add(status).left().row();
            session.add(phase).left();
            add(location).left().padRight(Theme.PAD_L);
            add(session).left().padRight(Theme.PAD_L);
        } else if (!compact) {
            add(phase).left().padRight(Theme.PAD_L);
        }
        Table progress = new Table();
        progress.add(completed).left().row();
        if (!compact) progress.add(oracle).left();
        add(progress).expandX().left().padRight(Theme.PAD_M);
        Panel account = new Panel(skin, Look.DEFAULT);
        // The textured face has a three-unit border and a five-unit drop shadow.
        // Reserve insets independently of the text width and keep both rows centered in the face.
        account.setBackground(skin.newDrawable(account.getBackground(), game.characterTheme().panel()));
        account.pad(6, 12, 11, 12);
        account.add(tokens).center().padRight(Theme.PAD_M);
        account.add(streak).center();
        add(account);
    }

    public CharacterEmotionWidget medallion() {
        return medallion;
    }

    public Consumer<Vector2> tokenAnchor() {
        return tokens.chipAnchor();
    }

    public void updateOracleRoute(MoveOption oracleMove) {
        if (oracleMove != null && oracleMove.enabled()) {
            oracle.setText("Oráculo accesible");
        } else if (oracleMove != null && oracleMove.reason() == MoveStatus.ORACLE_LOCKED) {
            oracle.setText("Oráculo bloqueado");
        } else {
            oracle.setText("");
        }
    }

    public void updateStatus(GameStatus gameStatus) {
        status.setText(DisplayText.gameStatus(gameStatus));
    }

    public void update(GameState state, RoundPhase roundPhase) {
        update(state, roundPhase, true);
    }

    public void update(GameState state, RoundPhase roundPhase, boolean animateBalance) {
        if (location != null) {
            location.setText(DisplayText.vertex(state.currentVertex()));
            phase.setText(DisplayText.phase(roundPhase));
        } else {
            phase.setText(DisplayText.vertex(state.currentVertex()) + " · " + DisplayText.phase(roundPhase));
        }
        completed.setText("Mesas completadas " + state.playedTables().size());
        if (shownBalance != null && shownBalance != state.tokens()) {
            medallion.signal();
        }
        shownBalance = state.tokens();
        if (animateBalance) tokens.setTokens(state.tokens());
        else tokens.showConfirmed(state.tokens());
        streak.setStreak(state.winStreak());
    }
}
