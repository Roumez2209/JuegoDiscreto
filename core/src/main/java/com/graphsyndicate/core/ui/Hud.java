package com.graphsyndicate.core.ui;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.graphsyndicate.core.ui.theme.Theme;
import com.graphsyndicate.domain.GameState;
import com.graphsyndicate.domain.MoveOption;
import com.graphsyndicate.domain.MoveStatus;
import com.graphsyndicate.domain.RoundPhase;

/** Compact readout shared by the map and every table. */
public class Hud extends Panel {

    private final Label phase;
    private final Label completed;
    private final Label oracle;
    private final TokenIndicator tokens;
    private final StreakIndicator streak;

    public Hud(Skin skin) {
        super(skin, Look.DARK);
        phase = UiText.accent("", skin);
        completed = UiText.muted("", skin);
        oracle = UiText.muted("", skin);
        tokens = new TokenIndicator(skin);
        streak = new StreakIndicator(skin);
        pad(7, Theme.PAD_M, 7, Theme.PAD_M);
        add(phase).left().padRight(Theme.PAD_L);
        add(completed).expandX().left();
        add(oracle).padRight(Theme.PAD_L);
        add(tokens).padRight(Theme.PAD_L);
        add(streak);
    }

    public Vector2 tokenCenter() {
        return tokens.localToStageCoordinates(new Vector2(tokens.getWidth() / 2, tokens.getHeight() / 2));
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

    public void update(GameState state, RoundPhase roundPhase) {
        phase.setText(DisplayText.vertex(state.currentVertex()) + " · " + DisplayText.phase(roundPhase));
        completed.setText("Mesas completadas " + state.playedTables().size());
        tokens.setTokens(state.tokens());
        streak.setStreak(state.winStreak());
    }
}
