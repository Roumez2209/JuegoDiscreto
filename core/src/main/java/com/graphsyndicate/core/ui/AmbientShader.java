package com.graphsyndicate.core.ui;

import com.badlogic.gdx.Gdx;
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
            void main() {
                v_color = a_color;
                v_uv = a_texCoord0;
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
            varying vec4 v_color;
            varying vec2 v_uv;
            void main() {
                vec2 p = gl_FragCoord.xy / u_size;
                vec2 center = vec2(.58 + .24 * sin(u_time * .46), .66 + .19 * cos(u_time * .58));
                float halo = max(0.0, 1.0 - distance(p, center) * 2.35);
                vec3 light = mix(vec3(.10,.42,1.0), vec3(1.,.36,.13), .5 + .5 * sin(u_time * .36));
                vec4 tex = texture2D(u_texture, v_uv) * v_color;
                if (u_crt > .5) {
                    float scan = 1.0 - step(1.0, mod(floor(gl_FragCoord.y), 3.0));
                    gl_FragColor = vec4(vec3(.02,.03,.07), (.045 + scan * .115) * tex.a);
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
        if (!shader.isCompiled()) {
            return;
        }
        ShaderProgram previousShader = batch.getShader();
        float previousColor = batch.getPackedColor();
        batch.setShader(shader);
        shader.setUniformf("u_size", Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        shader.setUniformf("u_time", time);
        shader.setUniformf("u_crt", crt ? 1f : 0f);
        batch.setColor(1, 1, 1, 1);
        batch.draw(pixel, 0, 0, width, height);
        batch.setShader(previousShader);
        batch.setPackedColor(previousColor);
    }

    @Override
    public void dispose() {
        shader.dispose();
    }
}
