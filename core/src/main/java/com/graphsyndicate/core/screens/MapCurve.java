package com.graphsyndicate.core.screens;

import com.badlogic.gdx.math.Bezier;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;

/** One directed cubic. Drawing, arrow placement and movement all sample this same curve. */
final class MapCurve {
    private static final int SEGMENTS = 28;
    private final Bezier<Vector2> bezier;
    private final Vector2[] visible = new Vector2[SEGMENTS + 1];
    private final Vector2 heading = new Vector2();
    private final Vector2 badge = new Vector2();
    private final Vector2 badgeAnchor = new Vector2();

    MapCurve(Vector2 from, Vector2 control1, Vector2 control2, Vector2 to,
             float badgeAlong, float badgeAcross) {
        bezier = new Bezier<>(from, control1, control2, to);
        float first = clip(from, false);
        float last = clip(to, true);
        for (int i = 0; i <= SEGMENTS; i++) {
            visible[i] = at(new Vector2(), MathUtils.lerp(first, last, (float) i / SEGMENTS));
        }
        bezier.derivativeAt(heading, last).nor();
        float labelParameter = MathUtils.lerp(first, last, badgeAlong);
        at(badgeAnchor, labelParameter);
        bezier.derivativeAt(badge, labelParameter).nor().rotate90(1).scl(badgeAcross).add(badgeAnchor);
    }

    private float clip(Vector2 center, boolean reverse) {
        Vector2 sample = new Vector2();
        for (int i = 1; i < 100; i++) {
            float t = reverse ? 1f - i / 100f : i / 100f;
            if (at(sample, t).dst2(center) >= MapLayout.ROUTE_CLEARANCE * MapLayout.ROUTE_CLEARANCE) {
                return t;
            }
        }
        return .5f;
    }

    Vector2 at(Vector2 out, float progress) {
        return bezier.valueAt(out, progress);
    }

    Vector2[] visible() {
        return visible;
    }

    Vector2 heading() {
        return heading;
    }

    Vector2 badgeAnchor() {
        return badgeAnchor;
    }

    Vector2 badge() {
        return badge;
    }
}
