package com.graphsyndicate.core.ui;

import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.graphsyndicate.domain.table.TableType;
import com.graphsyndicate.domain.map.Vertex;

import java.util.Locale;

/** Original atlas silhouette shared by the map and the generic table header. */
public final class TableIcon extends Image {

    public TableIcon(Vertex vertex, Skin skin) {
        this(vertex.name(), skin);
    }

    public TableIcon(TableType table, Skin skin) {
        this(table.name(), skin);
    }

    private TableIcon(String name, Skin skin) {
        super(skin.getDrawable(name.toLowerCase(Locale.ROOT)));
        setName(name);
    }
}
