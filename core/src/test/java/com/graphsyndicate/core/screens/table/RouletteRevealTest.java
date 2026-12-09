package com.graphsyndicate.core.screens.table;

import com.graphsyndicate.domain.games.roulette.RouletteBetType;
import com.graphsyndicate.domain.games.roulette.RouletteRules;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RouletteRevealTest {
    @Test
    void europeanOrderAndColorsMatchTheDomain() {
        List<Integer> order = RouletteWheelGeometry.CLOCKWISE;
        assertEquals(List.of(0, 32, 15, 19, 4, 21, 2, 25, 17, 34, 6, 27, 13, 36, 11, 30, 8, 23,
                10, 5, 24, 16, 33, 1, 20, 14, 31, 9, 22, 18, 29, 7, 28, 12, 35, 3, 26), order);
        assertEquals(37, new HashSet<>(order).size());
        for (var bet : new RouletteRules(0).getAllBets()) {
            if (bet.type() != RouletteBetType.COLOR) continue;
            var expected = bet.name().equals("Red") ? RouletteWheelGeometry.PocketColor.RED : RouletteWheelGeometry.PocketColor.BLACK;
            for (int number : bet.favorableNumbers()) assertEquals(expected, RouletteWheelGeometry.color(number));
        }
        assertEquals(RouletteWheelGeometry.PocketColor.ZERO, RouletteWheelGeometry.color(0));
    }

    @Test
    void allConfirmedNumbersLandInTheirRotatedPocket() {
        for (int number : RouletteWheelGeometry.CLOCKWISE) {
            float rotor = RouletteWheelGeometry.rotorAngle(number, 1);
            float ball = RouletteWheelGeometry.ballAngle(number, 1);
            assertEquals(number, RouletteWheelGeometry.pocketAt(ball, rotor));
            assertEquals(number, RouletteWheelGeometry.pocketAt(ball, RouletteWheelGeometry.finalRotor(number)));
            assertEquals(number, RouletteWheelGeometry.pocketAt(RouletteWheelGeometry.center(number, -296), -296));
            assertEquals(90, RouletteWheelGeometry.center(number, rotor) % 360, .001);
        }
        assertEquals(RouletteWheelGeometry.POCKET_RADIUS, RouletteWheelGeometry.ballRadius(1), .001);
        assertTrue(RouletteWheelGeometry.ballRadius(0) > RouletteWheelGeometry.ballRadius(1));
    }

    @Test
    void motionAcceleratesThenDeceleratesAndClampsAtTheEnd() {
        assertEquals(0, RouletteWheelGeometry.progress(-1));
        assertEquals(1, RouletteWheelGeometry.progress(2));
        float first = RouletteWheelGeometry.progress(.1f);
        float drive = RouletteWheelGeometry.progress(.3f) - RouletteWheelGeometry.progress(.2f);
        float braking = RouletteWheelGeometry.progress(.9f) - RouletteWheelGeometry.progress(.8f);
        assertTrue(drive > first && drive > braking && braking > 0);
    }
}
