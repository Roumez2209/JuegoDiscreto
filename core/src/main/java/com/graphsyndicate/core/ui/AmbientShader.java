package com.graphsyndicate.core.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.utils.Disposable;

/** Single-draw light wash and optional scanlines. No framebuffer allocations. */
public final class AmbientShader implements Disposable {

    private static final String VERTEX = """
            attribute vec4 a_position;
            attribute vec4 a_color;
            attribute vec2 a_texCoord0;
            uniform mat4 u_projTrans;
            varying vec4 v_color;
            varying vec2 v_uv;
            varying vec2 v_position;
            void main() {
                v_color = a_color;
                v_uv = a_texCoord0;
                v_position = a_position.xy;
                gl_Position = u_projTrans * a_position;
            }
            """;
    private static final String FRAGMENT = """
            #ifdef GL_ES
            precision mediump float;
            #endif
            uniform sampler2D u_texture;
            uniform vec2 u_size;
            uniform float u_time;
            uniform float u_crt;
            uniform float u_front;
            uniform vec3 u_primary;
            uniform vec3 u_trim;
            uniform vec3 u_aperture;
            varying vec4 v_color;
            varying vec2 v_uv;
            varying vec2 v_position;
            void main() {
                vec2 p = v_position / u_size;
                vec2 center = vec2(.58 + .24 * sin(u_time * .46), .66 + .19 * cos(u_time * .58));
                float halo = max(0.0, 1.0 - distance(p, center) * 2.35);
                vec3 light = mix(vec3(.10,.42,1.0), vec3(1.,.36,.13), .5 + .5 * sin(u_time * .36));
                vec4 tex = texture2D(u_texture, v_uv) * v_color;
                if (u_aperture.z > 0.0) {
                    float d = distance(v_position, u_aperture.xy);
                    gl_FragColor = vec4(tex.rgb, tex.a * (1.0 - smoothstep(u_aperture.z - .7, u_aperture.z, d)));
                } else if (u_crt > .5) {
                    float scan = 1.0 - step(1.0, mod(floor(gl_FragCoord.y), 3.0));
                    gl_FragColor = vec4(vec3(.02,.03,.07), (.045 + scan * .115) * tex.a);
                } else if (u_front > 0.0) {
                    vec2 q = (p - vec2(.64,.51)) * vec2(u_size.x / u_size.y, 1.0);
                    float radius = length(q);
                    float angle = atan(q.y, q.x + .00001);
                    float ribbon = .5 + .5 * sin(5.0 * angle - 15.0 * radius + u_time * .42);
                    float rings = pow(.5 + .5 * cos(39.0 * radius + 2.0 * ribbon), 10.0);
                    vec3 ink = vec3(.025,.018,.05);
                    vec3 hue = mix(u_primary, u_trim, ribbon * .26);
                    float glow = .13 + .35 * exp(-radius * 1.8);
                    gl_FragColor = vec4(mix(ink, hue, glow * (.34 + .55 * ribbon) + rings * .09),
                                        1.0 - u_front);
                } else {
                    gl_FragColor = vec4(light, halo * halo * .14 * tex.a);
                }
            }
            """;

    private final ShaderProgram shader;

    public AmbientShader() {
        shader = new ShaderProgram(VERTEX, FRAGMENT);
        if (!shader.isCompiled()) {
            Gdx.app.error("Casino lighting", shader.getLog());
        }
    }

    public void draw(Batch batch, TextureRegion pixel, float width, float height, float time, boolean crt) {
        draw(batch, pixel, width, height, time, crt, null, null, 0f);
    }

    public void drawFront(Batch batch, TextureRegion pixel, float width, float height, float time,
                          Color primary, Color trim, float transparency) {
        draw(batch, pixel, width, height, time, false, primary, trim, transparency);
    }

    private void draw(Batch batch, TextureRegion pixel, float width, float height, float time,
                      boolean crt, Color primary, Color trim, float transparency) {
        if (!shader.isCompiled()) {
            return;
        }
        ShaderProgram previousShader = batch.getShader();
        float previousColor = batch.getPackedColor();
        batch.setShader(shader);
        shader.setUniformf("u_size", width, height);
        shader.setUniformf("u_time", time);
        shader.setUniformf("u_aperture", 0f, 0f, 0f);
        shader.setUniformf("u_crt", crt ? 1f : 0f);
        shader.setUniformf("u_front", transparency);
        if (primary != null) {
            shader.setUniformf("u_primary", primary.r, primary.g, primary.b);
            shader.setUniformf("u_trim", trim.r, trim.g, trim.b);
        }
        batch.setColor(1, 1, 1, 1);
        batch.draw(pixel, 0, 0, width, height);
        batch.setShader(previousShader);
        batch.setPackedColor(previousColor);
    }

    /** Clips the already tinted sprite in batch coordinates, including during a crossfade. */
    public void drawInCircle(Batch batch, TextureRegion region, float x, float y, float size,
                             float centerX, float centerY, float radius) {
        if (!shader.isCompiled()) {
            float safe = Math.min(size, radius * 1.414f);
            batch.draw(region, centerX - safe / 2, centerY - safe / 2, safe, safe);
            return;
        }
        ShaderProgram previous = batch.getShader();
        batch.flush();
        batch.setShader(shader);
        shader.setUniformf("u_aperture", centerX, centerY, radius);
        batch.draw(region, x, y, size, size);
        batch.flush();
        batch.setShader(previous);
    }

    @Override
    public void dispose() {
        shader.dispose();
    }
}
