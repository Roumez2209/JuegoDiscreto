package com.graphsyndicate.web;

import com.github.xpenatan.gdx.teavm.backends.web.WebApplication;
import com.github.xpenatan.gdx.teavm.backends.web.WebApplicationConfiguration;
import com.graphsyndicate.core.GraphSyndicateGame;
import org.teavm.jso.browser.Window;

/** Arranca la misma partida de escritorio en el lienzo WebGL de la página. */
public final class WebLauncher {
    public static void main(String[] args) {
        var config = new WebApplicationConfiguration();
        config.width = 0;
        config.height = 0;
        new WebApplication(new GraphSyndicateGame() {
            @Override
            public void exitWithMusicFade() {
                // El navegador solo permite cerrar pestañas abiertas por el propio sitio.
                Window.current().getLocation().reload();
            }
        }, config);
    }
}
