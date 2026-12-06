package com.graphsyndicate.core.ui;

import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.graphsyndicate.core.ui.theme.Theme;
import com.graphsyndicate.domain.GameState;
import com.graphsyndicate.domain.RoundPhase;
import com.graphsyndicate.domain.Vertex;

import java.util.StringJoiner;

/** Status bar with location, round phase, completed tables, tokens and streak, read from {@link GameState}. */
public class Hud extends Panel {

    private final Label location;
    private final Label phase;
    private final Label completed;
    private final TokenIndicator tokens;
    private final StreakIndicator streak;

    public Hud(Skin skin) {
        super(skin, Look.DARK);
        location = UiText.accent("", skin);
        phase = UiText.small("", skin);
        completed = UiText.muted("", skin);
        tokens = new TokenIndicator(skin);
        streak = new StreakIndicator(skin);

        Table info = new Table();
        info.add(location).left().padRight(Theme.PAD_M);
        info.add(phase).left().row();
        info.add(completed).colspan(2).left().padTop(2);

        add(info).expandX().left();
        add(tokens).padRight(Theme.PAD_L);
        add(streak);
    }

    public void update(GameState state, RoundPhase roundPhase) {
        location.setText(DisplayText.vertex(state.currentVertex()));
        phase.setText("· " + DisplayText.phase(roundPhase));
        completed.setText("Mesas completadas: " + completedTables(state));
        tokens.setTokens(state.tokens());
        streak.setStreak(state.winStreak());
    }

    private static String completedTables(GameState state) {
        StringJoiner joiner = new StringJoiner(", ");
        for (Vertex vertex : Vertex.values()) {
            if (state.playedTables().contains(vertex)) {
                joiner.add(DisplayText.vertex(vertex));
            }
        }
        return joiner.length() == 0 ? "ninguna" : joiner.toString();
    }
}
