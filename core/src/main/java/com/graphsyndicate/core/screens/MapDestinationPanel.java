package com.graphsyndicate.core.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.DisplayText;
import com.graphsyndicate.core.ui.Hud;
import com.graphsyndicate.core.ui.Panel;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.core.ui.theme.Styles;
import com.graphsyndicate.core.ui.theme.Theme;
import com.graphsyndicate.domain.GameState;
import com.graphsyndicate.domain.MoveOption;
import com.graphsyndicate.domain.MoveStatus;
import com.graphsyndicate.domain.map.Vertex;

import java.util.function.Consumer;

/** Current selection, with domain-provided access information and one place to confirm travel. */
final class MapDestinationPanel extends Panel {
    static final float WIDTH = 310;
    private final MapMedallion emblem;
    private final Label title;
    private final Label status;
    private final Label origin;
    private final Label cost;
    private final Label funds;
    private final Label hint;
    private final Image lock;
    private final Cell<Image> lockCell;
    private final CasinoButton action;
    private final Cell<?> medallion;
    private final Skin skin;
    private MoveOption option;
    private boolean returnToTable;

    MapDestinationPanel(Skin skin, MapMedallion.Art art, Hud hud, boolean hasCharacter,
                        Consumer<MoveOption> travel, Runnable backToTable) {
        super(skin, Look.DARK);
        this.skin = skin;
        pad(10, 14, 8, 14);
        top();
        defaults().growX();

        Label header = UiText.small("NAVEGACIÓN", skin);
        header.setColor(Theme.GOLD);
        header.setAlignment(Align.center);
        add(header).padBottom(2).row();
        emblem = new MapMedallion(art, skin, Vertex.START);
        emblem.setTouchable(Touchable.disabled);
        add(emblem).size(68).center().row();
        title = UiText.heading("", skin);
        title.setAlignment(Align.center);
        add(title).row();

        Table access = new Table();
        lock = new Image(skin.getDrawable("lock"));
        status = UiText.small("", skin);
        lockCell = access.add(lock).size(16).padRight(5);
        access.add(status).center();
        add(access).height(20).padBottom(4).row();

        Table details = new Table();
        details.setBackground(skin.getDrawable(Styles.BADGE));
        origin = stat(details, "Origen");
        cost = stat(details, "Entrada");
        funds = stat(details, "Saldo");
        add(details).padBottom(4).row();

        hint = UiText.wrap(UiText.small("", skin));
        hint.setAlignment(Align.center);
        add(hint).width(WIDTH - 38).height(27).row();

        action = new CasinoButton("", CasinoButton.Variant.PRIMARY, skin, () -> {
            if (returnToTable) {
                backToTable.run();
            } else if (option != null && option.enabled()) {
                travel.accept(option);
            }
        });
        add(action).height(41).padTop(2).row();

        add().expandY().minHeight(3).row();
        medallion = hasCharacter ? add(hud.medallion()).size(Theme.MEDALLION_WIDTH, Theme.MEDALLION_HEIGHT)
                .padTop(5) : null;
    }

    private Label stat(Table table, String caption) {
        Label value = UiText.small("", skin);
        table.add(UiText.muted(caption, skin)).expandX().left().height(19);
        table.add(value).right().row();
        return value;
    }

    void tall(boolean tall) {
        if (medallion != null) {
            medallion.height(tall ? Theme.MEDALLION_TALL_HEIGHT : Theme.MEDALLION_HEIGHT);
            invalidateHierarchy();
        }
    }

    void update(GameState state, Vertex destination, MoveOption move, boolean pending) {
        option = move;
        returnToTable = pending;
        boolean available = move != null && move.enabled();
        boolean locked = move != null && move.reason() == MoveStatus.ORACLE_LOCKED;
        String name = destination == Vertex.SLOT ? "SLOT" : DisplayText.vertex(destination);
        String stateText = move != null ? DisplayText.moveReason(move.reason())
                : destination == state.currentVertex() ? "Ubicación actual"
                : destination == Vertex.SLOT ? "Solo como bonus" : "Sin acceso desde aquí";
        showDestination(destination, name, stateText, available ? Theme.SUCCESS : locked ? Theme.WARNING : Theme.CREAM);
        setLockedIcon(locked);
        origin.setText(DisplayText.vertex(state.currentVertex()));
        cost.setText(move != null ? move.cost() + " fichas" : "—");
        funds.setText(state.tokens() + " fichas");
        hint.setText(pending ? "Completa la ronda pagada." : locked ? "Faltan mesas requeridas."
                : available ? "Cargo único de la ruta." : "Selecciona otra localización.");
        action.setText(pending ? "Volver a la mesa"
                : available ? "Viajar a " + name : locked ? "Acceso bloqueado" : "Viaje no disponible");
        action.enabled(pending || available);
    }

    void travelling(MapTravel.Arrival arrival, boolean finished) {
        Vertex destination = arrival.confirmed().currentVertex();
        option = null;
        returnToTable = false;
        showDestination(destination, DisplayText.vertex(destination), finished ? "Llegaste" : "En camino", Theme.GOLD);
        setLockedIcon(false);
        origin.setText(DisplayText.vertex(arrival.before().currentVertex()));
        cost.setText(arrival.charged() + " fichas");
        funds.setText(arrival.confirmed().tokens() + " fichas");
        hint.setText("Entrada confirmada.");
        action.setText("Entrada pagada");
        action.enabled(false);
    }

    private void setLockedIcon(boolean locked) {
        lock.setVisible(locked);
        lockCell.width(locked ? 16 : 0).padRight(locked ? 5 : 0);
        lockCell.getTable().invalidateHierarchy();
    }

    private void showDestination(Vertex vertex, String name, String description, Color tint) {
        emblem.setVertex(skin, vertex);
        emblem.appearance(tint, 1, .82f, false, false, 0);
        title.setText(name);
        status.setText(description);
        status.setColor(tint);
    }
}
