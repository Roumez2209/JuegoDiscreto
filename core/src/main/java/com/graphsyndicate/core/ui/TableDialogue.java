package com.graphsyndicate.core.ui;

import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.utils.Align;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.character.TableMood;
import com.graphsyndicate.domain.table.TableType;

/** Screen-owned dialogue. Its clock and queued replies disappear on navigation. */
public final class TableDialogue extends Panel {
    private final GraphSyndicateGame game;
    private final Label text;
    private float remaining;
    private int priority;
    private int variation;
    private TableMood last;

    public TableDialogue(GraphSyndicateGame game, Skin skin) {
        super(skin, Look.DARK);
        this.game = game;
        text = UiText.wrap(UiText.small("", skin));
        text.setAlignment(Align.center);
        pad(4, 10, 4, 10);
        add(text).grow();
        setTouchable(Touchable.disabled);
        setVisible(false);
    }

    public void show(TableType table, TableMood mood, String protagonist, boolean analytical) {
        int nextPriority = switch (mood) {
            case WIN, DRAW, LOSS, BUST, RETREAT -> 3;
            case BONUS, PRESSURE, TWENTY_ONE, ALL_IN -> 2;
            default -> 1;
        };
        if (remaining > 0 && (mood == last || nextPriority <= priority)) return;
        last = mood;
        priority = nextPriority;
        remaining = 4.8f;
        clearActions();
        setVisible(true);
        getColor().a = 1;
        text.setText(speaker(table) + " · «" + house(table, mood) + "»");
        String reply = protagonist + " · «" + reply(mood, analytical, (variation++ & 1) != 0) + "»";
        if (game.ambientMotion()) addAction(Actions.sequence(Actions.alpha(.88f), Actions.fadeIn(.18f),
                Actions.delay(2f), Actions.run(() -> text.setText(reply))));
        else text.setText(reply);
        addAction(Actions.sequence(Actions.delay(4.8f), Actions.visible(false)));
    }

    @Override public void act(float delta) {
        super.act(delta);
        remaining = Math.max(0, remaining - delta);
    }

    private static String speaker(TableType table) {
        return switch (table) {
            case POKER -> "Rival";
            case ORACLE -> "Oráculo";
            case SLOT -> "Mecánico";
            default -> "Crupier";
        };
    }

    private static String house(TableType table, TableMood mood) {
        return switch (mood) {
            case WIN, TWENTY_ONE -> table == TableType.ORACLE ? "Has encontrado la verdad." : "Bien jugado.";
            case LOSS, BUST -> "La mesa ha hablado.";
            case DRAW -> "La cuenta queda igualada.";
            case RETREAT -> "Recojo la mano.";
            case ALL_IN -> "Las fichas quedan sobre el fieltro.";
            case PRESSURE -> "¿Quieres seguir?";
            default -> switch (table) {
                case ROULETTE -> "Cierren las apuestas cuando estén listos.";
                case POKER -> "Las cartas sobre el fieltro, por favor.";
                case BLACKJACK -> "¿Otra carta o te plantas?";
                case ORACLE -> "Dale a cada incógnita su valor.";
                case SLOT -> "La máquina está lista.";
            };
        };
    }

    public static String reply(TableMood mood, boolean analytical, boolean alternative) {
        String[] lines = switch (mood) {
            case CONFIDENCE -> analytical ? new String[]{"El plan sigue en pie.", "Vamos a mantener el ritmo."}
                    : new String[]{"Tengo la mesa a mi favor.", "Que venga la siguiente."};
            case FOCUS -> analytical ? new String[]{"Voy a revisar mis opciones.", "Un paso a la vez."}
                    : new String[]{"Miremos bien antes de apostar.", "Tengo una idea."};
            case PRESSURE -> analytical ? new String[]{"Quedan pocas fichas.", "Hay poco margen de error."}
                    : new String[]{"Esto se pone cuesta arriba.", "Esa última ficha vale oro."};
            case EXPECTATION -> analytical ? new String[]{"Hay que esperar.", "Todavía puede cambiar."}
                    : new String[]{"Que aguante un poco más.", "Ahora viene lo bueno."};
            case TWENTY_ONE -> new String[]{"Veintiuno. Me planto.", "No necesito otra carta."};
            case BUST -> analytical ? new String[]{"Me excedí.", "La mano se pasó."}
                    : new String[]{"¡Una carta de más!", "Me ganó el impulso."};
            case BONUS -> analytical ? new String[]{"Veamos qué publican los rodillos.", "La entrada es gratis."}
                    : new String[]{"¡Un bonus! Dale, Tato.", "Que suene esa máquina."};
            case WIN -> analytical ? new String[]{"Esa decisión funcionó.", "Buen resultado."}
                    : new String[]{"¡Esta es nuestra!", "Te dije que podíamos."};
            case DRAW -> new String[]{"Seguimos en pie.", "La casa y yo quedamos a mano."};
            case RETREAT -> analytical ? new String[]{"Protejo el stack.", "Hasta aquí llega esta mano."}
                    : new String[]{"Me guardo las fichas para otra.", "Esta no me convence."};
            case ALL_IN -> analytical ? new String[]{"El bote ya está comprometido.", "Veamos la última carta."}
                    : new String[]{"Ahora sí, todo sobre la mesa.", "Que hablen esas cartas."};
            case LOSS -> analytical ? new String[]{"Revisaré esa decisión.", "Todavía puedo cambiar el plan."}
                    : new String[]{"Esa dolió.", "La próxima será distinta."};
        };
        return lines[alternative ? 1 : 0];
    }
}
