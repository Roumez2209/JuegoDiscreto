package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.math.MathUtils;
import com.graphsyndicate.domain.games.roulette.RouletteBetType;
import com.graphsyndicate.domain.games.roulette.RouletteRules;

import java.util.List;
import java.util.Set;

/** Physical layout in degrees, counterclockwise from the positive x axis. */
final class RouletteWheelGeometry {
    static final List<Integer> CLOCKWISE = List.of(
            0, 32, 15, 19, 4, 21, 2, 25, 17, 34, 6, 27, 13, 36, 11, 30, 8, 23,
            10, 5, 24, 16, 33, 1, 20, 14, 31, 9, 22, 18, 29, 7, 28, 12, 35, 3, 26);
    static final float SECTOR = 360f / CLOCKWISE.size();
    static final float POCKET_RADIUS = .66f;
    private static final Set<Integer> RED = new RouletteRules(0).getAllBets().stream()
            .filter(bet -> bet.type() == RouletteBetType.COLOR && bet.name().equals("Red"))
            .findFirst().orElseThrow().favorableNumbers();

    private RouletteWheelGeometry() {}

    enum PocketColor { ZERO, RED, BLACK }

    static PocketColor color(int number) {
        return number == 0 ? PocketColor.ZERO : RED.contains(number) ? PocketColor.RED : PocketColor.BLACK;
    }

    static float center(int number, float rotorAngle) {
        return 90f - index(number) * SECTOR + rotorAngle;
    }

    static int pocketAt(float angle, float rotorAngle) {
        int sector = Math.floorMod(Math.round((90f + rotorAngle - angle) / SECTOR), CLOCKWISE.size());
        return CLOCKWISE.get(sector);
    }

    static float finalRotor(int number) {
        return 3 * 360f + index(number) * SECTOR;
    }

    static float progress(float fraction) {
        float p = MathUtils.clamp(fraction, 0, 1);
        float rest = 1 - p;
        return 1 - rest * rest * rest * rest * (1 + 4 * p);
    }

    static float rotorAngle(int number, float fraction) {
        return finalRotor(number) * progress(fraction);
    }

    static float ballAngle(int number, float fraction) {
        float goal = center(number, finalRotor(number));
        return MathUtils.lerp(90, goal - 11 * 360f, progress(fraction));
    }

    static float ballRadius(float fraction) {
        float drop = MathUtils.clamp((fraction - .57f) / .39f, 0, 1);
        float bounce = .022f * MathUtils.sin(drop * MathUtils.PI2 * 2) * drop * (1 - drop) * 4;
        return MathUtils.lerp(.815f, POCKET_RADIUS, drop * drop * (3 - 2 * drop)) + bounce;
    }

    private static int index(int number) {
        int index = CLOCKWISE.indexOf(number);
        if (index < 0) throw new IllegalArgumentException("Pocket outside the European wheel: " + number);
        return index;
    }
}
