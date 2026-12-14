package com.graphsyndicate.core.lwjgl3;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.character.CharacterCatalog;
import com.graphsyndicate.core.session.GameApiFactories;
import com.graphsyndicate.core.session.SessionController;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.domain.DevelopmentSession;
import com.graphsyndicate.domain.table.TableType;

import java.util.Locale;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

/** Gradle run entry point available only on the development classpath. */
public final class DevelopmentLauncher {
    private DevelopmentLauncher() {
    }

    public static void main(String[] args) {
        TableType table;
        long seed;
        try {
            table = TableType.valueOf(args[0].strip().toUpperCase(Locale.ROOT));
            seed = args.length > 1 ? Long.parseLong(args[1]) : ThreadLocalRandom.current().nextLong();
        } catch (IllegalArgumentException | IndexOutOfBoundsException invalid) {
            throw new IllegalArgumentException(
                    "Usa -PdebugTable=ORACLE|POKER|BLACKJACK|ROULETTE|SLOT y opcionalmente -Pseed=<entero de 64 bits>",
                    invalid);
        }
        if (StartupHelper.startNewJvmIfRequired()) return;
        new Lwjgl3Application(new DevelopmentGame(table, seed), Lwjgl3Launcher.getDefaultConfiguration());
    }

    private static final class DevelopmentGame extends GraphSyndicateGame {
        private final TableType table;
        private final Random challenges;
        private long seed;
        private Stage indicator;
        private SessionController challenge;

        DevelopmentGame(TableType table, long seed) {
            this.table = table;
            this.seed = seed;
            challenges = new Random(seed);
        }

        @Override
        public void create() {
            super.create();
            indicator = new Stage(new ScreenViewport(), batch());
            Table corner = new Table();
            corner.setFillParent(true);
            corner.bottom().left().pad(8);
            var label = UiText.accent("DEBUG", skin());
            label.setFontScale(.9f);
            corner.add(label);
            corner.setTouchable(Touchable.disabled);
            indicator.addActor(corner);
        }

        @Override
        protected Preferences rouletteHistoryStorage() {
            return null;
        }

        @Override
        protected void openInitialScreen() {
            resetChallenge();
        }

        private void resetChallenge() {
            challenge = DevelopmentSession.prepare(graph(), GameApiFactories.casinoTables(), table, seed,
                    table == TableType.SLOT ? CharacterCatalog.ALL.getFirst() : null);
            openTableSession(challenge);
            Gdx.app.log("DEBUG", table + " seed=" + seed);
        }

        @Override
        public void render() {
            boolean development = session() == null || session() == challenge;
            if (development && Gdx.input.isKeyJustPressed(Input.Keys.F6)) {
                long next = challenges.nextLong();
                while (next == seed) next = challenges.nextLong();
                seed = next;
                resetChallenge();
            } else if (development && Gdx.input.isKeyJustPressed(Input.Keys.F5)) {
                resetChallenge();
            }
            super.render();
            if (development) {
                indicator.getViewport().apply();
                indicator.draw();
            }
        }

        @Override
        public void resize(int width, int height) {
            super.resize(width, height);
            indicator.getViewport().update(width, height, true);
        }

        @Override
        public void dispose() {
            if (indicator != null) indicator.dispose();
            super.dispose();
        }
    }
}
