package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.TextTooltip;
import com.badlogic.gdx.scenes.scene2d.ui.WidgetGroup;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.core.ui.theme.Styles;
import com.graphsyndicate.core.ui.theme.Theme;
import com.graphsyndicate.domain.games.roulette.RouletteBet;
import com.graphsyndicate.domain.games.roulette.RouletteBetType;
import com.graphsyndicate.domain.table.ActionOption;
import com.graphsyndicate.domain.table.RoundOutcome;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** A European layout populated by bets published by the table. */
final class RouletteBetBoard extends WidgetGroup {
    private static final Color RED = Color.valueOf("792936");
    private static final Color BLACK = Color.valueOf("252831");
    private static final Color GREEN = Color.valueOf("205b46");
    private static final Color OUTSIDE = Color.valueOf("173e36");
    private static final Color GRID = Color.valueOf("ad8851");
    private final List<BetCell> cells = new ArrayList<>();
    private final TextureRegion pixel;
    private final TextureRegion chip;
    private final TextureRegion corner;
    private RouletteBet selected;
    private RouletteBet hover;
    private boolean interactive;
    private int result = -1;
    private RoundOutcome outcome = RoundOutcome.PENDING;

    RouletteBetBoard(Skin skin, List<ActionOption> actions, List<RouletteBet> archive,
                     Consumer<ActionOption> choose) {
        setName("Tapete de apuestas");
        pixel = skin.getRegion(Styles.WHITE);
        chip = skin.getRegion(Styles.CHIP);
        corner = skin.getRegion("corner");
        for (ActionOption action : actions) {
            addCell(new BetCell(skin, RouletteBets.bet(action), action, choose));
        }
        if (actions.isEmpty()) {
            for (RouletteBet bet : archive) addCell(new BetCell(skin, bet, null, choose));
        }
        setInteractive(!actions.isEmpty());
    }

    private void addCell(BetCell cell) {
        cells.add(cell);
        addActor(cell);
    }

    void setInteractive(boolean enabled) {
        interactive = enabled;
        for (BetCell cell : cells) cell.setDisabled(!enabled);
    }

    void select(RouletteBet bet) { selected = bet; }

    void reveal(int winner, RoundOutcome finalOutcome) {
        result = winner;
        outcome = finalOutcome;
        setInteractive(false);
    }

    @Override
    public void layout() {
        float column = (getWidth() - 16) / 14f;
        for (BetCell cell : cells) {
            RouletteBets.Place place = cell.place;
            float groupGap = switch (place.row()) {
                case 0 -> 0;
                case 1 -> 4;
                default -> 8;
            };
            float cellHeight = (getHeight() - 24) / 5f;
            float sideGap = place.column() == 0 || place.column() == 13 ? 4 : 0;
            float x = 8 + place.column() * column + (place.column() == 13 ? sideGap : 0);
            cell.setBounds(x, 8 + place.row() * cellHeight + groupGap,
                    place.columns() * column - sideGap, place.rows() * cellHeight);
        }
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        hover = null;
        if (interactive) {
            for (BetCell cell : cells) {
                if (cell.isOver()) { hover = cell.bet; break; }
            }
        }
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        float old = batch.getPackedColor();
        batch.setColor(.10f, .061f, .035f, parentAlpha);
        batch.draw(pixel, getX(), getY() - 3, getWidth(), getHeight() + 3);
        batch.setColor(.57f, .36f, .17f, parentAlpha);
        batch.draw(pixel, getX() + 2, getY() + 2, getWidth() - 4, getHeight() - 4);
        batch.setColor(.06f, .15f, .12f, parentAlpha);
        batch.draw(pixel, getX() + 5, getY() + 5, getWidth() - 10, getHeight() - 10);
        batch.setColor(1, 1, 1, parentAlpha);
        batch.draw(corner, getX(), getY() + getHeight() - 27, 27, 27);
        batch.draw(corner, getX() + getWidth(), getY() + getHeight() - 27, -27, 27);
        batch.setPackedColor(old);
        super.draw(batch, parentAlpha);
    }

    private final class BetCell extends Button {
        final RouletteBet bet;
        final RouletteBets.Place place;
        final Color fill;

        BetCell(Skin skin, RouletteBet bet, ActionOption option, Consumer<ActionOption> choose) {
            super(new ButtonStyle());
            this.bet = bet;
            place = RouletteBets.place(bet);
            setName(bet.name());
            fill = bet.type() == RouletteBetType.NUMBER
                    ? switch (RouletteWheelGeometry.color(Integer.parseInt(place.label()))) {
                        case RED -> RED;
                        case BLACK -> BLACK;
                        case ZERO -> GREEN;
                    }
                    : bet.name().equals("Red") ? RED : bet.name().equals("Black") ? BLACK : OUTSIDE;
            String caption = bet.type() == RouletteBetType.DOZEN
                    ? ((place.column() - 1) / 4 + 1) + "ª docena  ·  " + place.label() : place.label();
            var label = UiText.body(caption, skin);
            if (bet.type() == RouletteBetType.NUMBER) label.setFontScale(1.23f);
            if (bet.type() == RouletteBetType.COLUMN) {
                addListener(new TextTooltip(RouletteBets.description(bet), skin));
            }
            label.setTouchable(Touchable.disabled);
            add(label).expand().center();
            addListener(new ChangeListener() {
                @Override public void changed(ChangeEvent event, Actor actor) {
                    if (option != null && !isDisabled() && interactive) choose.accept(option);
                }
            });
        }

        @Override public void draw(Batch batch, float parentAlpha) {
            float old = batch.getPackedColor();
            boolean chosen = bet.equals(selected);
            boolean winner = result >= 0 && bet.type() == RouletteBetType.NUMBER
                    && bet.favorableNumbers().contains(result);
            RouletteBet coverage = hover == null ? selected : hover;
            boolean covered = interactive && coverage != null && bet.type() == RouletteBetType.NUMBER
                    && coverage.favorableNumbers().containsAll(bet.favorableNumbers());
            Color frame = winner || chosen ? (chosen && outcome == RoundOutcome.LOST && !winner ? Theme.RED_HOVER : Theme.GOLD)
                    : covered ? Theme.SUCCESS : GRID;
            float border = winner || chosen || covered || interactive && isOver() ? 3 : 1;
            batch.setColor(frame.r, frame.g, frame.b, parentAlpha);
            batch.draw(pixel, getX(), getY(), getWidth(), getHeight());
            float dim = interactive ? isOver() ? 1.25f : covered ? 1.14f : 1 : winner || chosen ? 1 : .64f;
            batch.setColor(Math.min(1, fill.r * dim), Math.min(1, fill.g * dim), Math.min(1, fill.b * dim), parentAlpha);
            batch.draw(pixel, getX() + border, getY() + border, getWidth() - border * 2, getHeight() - border * 2);
            if (chosen) {
                batch.setColor(1, 1, 1, parentAlpha);
                batch.draw(chip, getX() + getWidth() - 17, getY() + getHeight() - 17, 15, 15);
            }
            batch.setPackedColor(old);
            super.draw(batch, parentAlpha);
        }
    }
}
