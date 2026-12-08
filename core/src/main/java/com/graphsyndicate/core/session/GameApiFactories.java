package com.graphsyndicate.core.session;

import com.graphsyndicate.domain.GameApi;
import com.graphsyndicate.domain.GameSession;
import com.graphsyndicate.domain.map.Graph;
import com.graphsyndicate.domain.demo.DemoTableFactory;

import java.util.function.Supplier;

/**
 * The only place in {@code core} that knows the concrete {@link GameSession}. Screens receive a
 * {@link GameApi} through {@link SessionController}.
 */
public final class GameApiFactories {

    private GameApiFactories() {
    }

    /**
     * One new session per game, using the temporary demo tables of S1-06. Replace the factory here
     * when the real tables are available.
     */
    public static Supplier<GameApi> demo() {
        return demo(new Graph());
    }

    public static Supplier<GameApi> demo(Graph graph) {
        return () -> new GameSession(graph, new DemoTableFactory());
    }
}
