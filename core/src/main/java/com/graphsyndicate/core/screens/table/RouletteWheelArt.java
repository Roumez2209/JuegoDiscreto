package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;

/** Original procedural wood, enamel and brass. Textures are registered once in the shared skin. */
final class RouletteWheelArt {
    private static final int SIZE = 768;

    private RouletteWheelArt() {}

    static Texture texture(Skin skin, boolean rotor) {
        String key = rotor ? "european-roulette-rotor" : "european-roulette-rim";
        if (skin.has(key, Texture.class)) return skin.get(key, Texture.class);
        Pixmap pixels = new Pixmap(SIZE, SIZE, Pixmap.Format.RGBA8888);
        pixels.setBlending(Pixmap.Blending.None);
        Color color = new Color();
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                float px = (x + .5f) * 2 / SIZE - 1;
                float py = 1 - (y + .5f) * 2 / SIZE;
                float r = (float) Math.sqrt(px * px + py * py);
                if (r > (rotor ? .793f : .998f)) continue;
                float angle = MathUtils.atan2(py, px) * MathUtils.radiansToDegrees;
                float grain = ((x / 2 * 73 + y / 2 * 17 + x / 2 * (y / 2) * 3) & 15) / 255f;
                float light = .78f + .23f * (py * .8f - px * .6f) - grain;
                if (rotor) paintRotor(color, r, angle, light);
                else paintRim(color, r, angle, light);
                pixels.drawPixel(x, y, Color.rgba8888(color));
            }
        }
        Texture texture = new Texture(pixels);
        pixels.dispose();
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        skin.add(key, texture, Texture.class);
        return texture;
    }

    private static void paintRim(Color paint, float r, float angle, float light) {
        float band = .85f + .15f * MathUtils.sin(r * 265 + MathUtils.sinDeg(angle * 3) * 2);
        if (r > .984f || r > .949f && r < .965f || r > .864f && r < .882f
                || r > .794f && r < .807f) {
            brass(paint, light * (.8f + .2f * MathUtils.sin(r * 450)));
        } else if (r > .88f) {
            paint.set(.39f, .133f, .065f, 1).mul(light * band);
        } else {
            paint.set(.18f, .093f, .043f, 1).mul(light * (.8f + .18f * MathUtils.sin(r * 62)));
        }
        paint.a = 1;
    }

    private static void paintRotor(Color paint, float r, float angle, float light) {
        if (r > .781f || Math.abs(r - .697f) < .005f || Math.abs(r - .604f) < .008f
                || Math.abs(r - .53f) < .006f || Math.abs(r - .41f) < .008f) {
            brass(paint, light);
        } else if (r > .605f) {
            int number = RouletteWheelGeometry.pocketAt(angle, 0);
            float center = RouletteWheelGeometry.center(number, 0);
            float distance = Math.abs(Math.floorMod(Math.round((angle - center) * 100 + 18000), 36000) / 100f - 180);
            if (distance > RouletteWheelGeometry.SECTOR / 2 - .38f) {
                brass(paint, light * .8f);
            } else {
                switch (RouletteWheelGeometry.color(number)) {
                    case ZERO -> paint.set(.095f, .52f, .31f, 1);
                    case RED -> paint.set(.71f, .13f, .18f, 1);
                    case BLACK -> paint.set(.175f, .18f, .215f, 1);
                }
                paint.mul(light * (r < .69f ? .68f : 1.12f));
            }
        } else if (r < .14f || r < .37f && Math.abs(MathUtils.sinDeg(angle * 2)) < .12f) {
            brass(paint, light * (1.2f - r));
        } else {
            float slope = .68f + .31f * MathUtils.sin(r * 7.6f);
            paint.set(.41f, .19f, .083f, 1).mul(light * slope);
        }
        paint.a = 1;
    }

    private static void brass(Color paint, float light) {
        paint.set(.95f, .72f, .38f, 1).mul(light);
    }
}
