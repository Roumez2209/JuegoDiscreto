package com.graphsyndicate.core.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.utils.Disposable;
import com.graphsyndicate.core.ui.ArtLayout;
import com.graphsyndicate.core.ui.theme.Theme;
import com.graphsyndicate.core.ui.theme.Styles;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.math.Rectangle;
import com.graphsyndicate.domain.map.Vertex;

import java.util.Locale;

/** Brass mount and an original casino sprite. The board and details panel share the same art. */
final class MapMedallion extends Actor {
    static final int SIZE = 96;

    static final class Art implements Disposable {
        private static final int TILE = 128;
        private final Texture texture;
        final TextureRegion mount;
        final TextureRegion rings;
        final TextureRegion glow;

        Art() {
            Pixmap pixels = new Pixmap(TILE * 3, TILE, Pixmap.Format.RGBA8888);
            pixels.setBlending(Pixmap.Blending.None);
            Color bronze = Color.valueOf("533820");
            Color brass = Color.valueOf("e3b873");
            Color enamel = Color.valueOf("102a27");
            Color tint = new Color();
            for (int y = 0; y < TILE; y++) {
                for (int x = 0; x < TILE; x++) {
                    float dx = x + .5f - TILE / 2f;
                    float dy = y + .5f - TILE / 2f;
                    float r = Vector2.len(dx, dy);
                    float shadow = .42f * MathUtils.clamp((63 - Vector2.len(dx, dy - 4)) / 9, 0, 1);
                    tint.set(.018f, .024f, .019f, shadow);
                    if (r < 57) {
                        float light = MathUtils.clamp(.66f - dy / 135f - dx / 290f, .15f, 1);
                        float patina = ((x * 73 + y * 13 + x * y * 7) & 15) / 100f;
                        if (r > 49 || (r > 44 && r < 46)) {
                            tint.set(bronze).lerp(brass, light - patina);
                        } else {
                            tint.set(enamel).lerp(brass, .10f * light);
                        }
                        if (r > 55 || (r > 47 && r < 49)) {
                            tint.mul(.58f, .58f, .58f, 1);
                        }
                        tint.a = MathUtils.clamp(57.4f - r, 0, 1);
                    }
                    pixels.drawPixel(x, y, Color.rgba8888(tint));
                    float ring = Math.max(ring(r, 54, 2.4f), .72f * ring(r, 59, 1.5f));
                    pixels.drawPixel(x + TILE, y, Color.rgba8888(1, 1, 1, ring));
                    float falloff = MathUtils.clamp(1 - r / 63, 0, 1);
                    pixels.drawPixel(x + 2 * TILE, y, Color.rgba8888(1, 1, 1, falloff * falloff));
                }
            }
            texture = new Texture(pixels);
            pixels.dispose();
            texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            mount = new TextureRegion(texture, 0, 0, TILE, TILE);
            rings = new TextureRegion(texture, TILE, 0, TILE, TILE);
            glow = new TextureRegion(texture, TILE * 2, 0, TILE, TILE);
        }

        private static float ring(float radius, float target, float width) {
            return MathUtils.clamp(width - Math.abs(radius - target), 0, 1);
        }

        @Override
        public void dispose() {
            texture.dispose();
        }
    }

    private final Art art;
    private final TextureRegion pixel;
    private final Rectangle fitted = new Rectangle();
    private TextureRegion sprite;
    private Color trim = Theme.GOLD_DARK;
    private float brightness = 1;
    private float halo;
    private float targetFocus;
    private float focus;
    private float clock;
    private float particles;
    private boolean motion;
    private boolean current;

    MapMedallion(Art art, Skin skin, Vertex vertex) {
        this.art = art;
        pixel = skin.getRegion(Styles.WHITE);
        setVertex(skin, vertex);
        setSize(SIZE, SIZE);
    }

    void setVertex(Skin skin, Vertex vertex) {
        sprite = skin.getRegion(vertex.name().toLowerCase(Locale.ROOT));
        setName(vertex.name());
    }

    void appearance(Color trim, float brightness, float halo, boolean current,
                    boolean motion, float particles) {
        this.trim = trim;
        this.brightness = brightness;
        this.halo = halo;
        this.current = current;
        this.motion = motion;
        this.particles = particles;
    }

    void highlight(boolean hover) {
        targetFocus = hover ? 1 : 0;
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        focus = motion ? MathUtils.lerp(focus, targetFocus, Math.min(1, delta * 13)) : targetFocus;
        if (motion) {
            clock += delta;
        }
    }

    @Override
    public Actor hit(float x, float y, boolean touchable) {
        float radius = Math.min(getWidth(), getHeight()) / 2;
        return Vector2.dst2(x, y, getWidth() / 2, getHeight() / 2) <= radius * radius
                ? super.hit(x, y, touchable) : null;
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        float previous = batch.getPackedColor();
        float size = Math.min(getWidth(), getHeight());
        float x = getX() + (getWidth() - size) / 2;
        float y = getY() + (getHeight() - size) / 2;
        float alpha = parentAlpha * getColor().a;
        float pulse = current && motion ? .1f * MathUtils.sin(clock * 3) : 0;
        batch.setColor(1, 1, 1, alpha);
        batch.draw(art.mount, x, y, size, size);
        batch.setColor(trim.r, trim.g, trim.b, alpha * MathUtils.clamp(halo + focus * .42f + pulse, 0, 1));
        batch.draw(art.rings, x, y, size, size);
        float inner = size * (.65f + .035f * focus);
        ArtLayout.fit(sprite, x + (size - inner) / 2, y + (size - inner) / 2 + size * .055f, inner, inner, fitted);
        float light = Math.min(1, brightness + focus * .22f);
        batch.setColor(light, light, light, alpha * MathUtils.lerp(.42f, 1, light));
        batch.draw(sprite, fitted.x, fitted.y, fitted.width, fitted.height);
        if (current && motion && particles > 0) {
            for (int i = 0; i < 3; i++) {
                float angle = clock * .64f + i * MathUtils.PI2 / 3;
                float radius = size * .46f;
                batch.setColor(Theme.GOLD.r, Theme.GOLD.g, Theme.GOLD.b, alpha * particles * .72f);
                batch.draw(pixel, x + size / 2 + radius * MathUtils.cos(angle),
                        y + size / 2 + radius * MathUtils.sin(angle), 2, 2);
            }
        }
        batch.setPackedColor(previous);
    }
}
