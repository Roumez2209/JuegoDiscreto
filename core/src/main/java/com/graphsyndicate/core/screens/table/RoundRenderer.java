package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.graphsyndicate.domain.table.ActionOption;
import com.graphsyndicate.domain.table.RoundView;

import java.util.function.Consumer;

/**
 * Extension point of {@link TableScreen}: draws one {@link RoundView}.
 *
 * <p>A specialized renderer per minigame (wheel, cards, reels...) can be registered later in
 * {@link RoundRenderers}. Implementations must only present the view: they report the player's choice
 * through {@code onAction} with the exact {@link ActionOption} received, and never compute results.</p>
 */
@FunctionalInterface
public interface RoundRenderer {

    /**
     * @param view     snapshot returned by the session
     * @param skin     shared skin (do not dispose)
     * @param onAction callback for the chosen option
     * @return the actor to place in the table screen; any resources it creates must be owned by it
     */
    Actor render(RoundView view, Skin skin, Consumer<ActionOption> onAction);
}
