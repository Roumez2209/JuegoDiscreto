package com.graphsyndicate.core.screens.table;

import com.graphsyndicate.domain.demo.DemoAction;
import com.graphsyndicate.domain.demo.DemoTableFactory;
import com.graphsyndicate.domain.games.slot.SlotRules;
import com.graphsyndicate.domain.table.RoundOutcome;
import com.graphsyndicate.domain.table.TableType;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SlotRendererTest {
    @Test
    void preservesThePublishedSymbolsInReelOrder() {
        var table = new DemoTableFactory().create(TableType.SLOT);
        table.start(0, 17);
        assertEquals(List.of("?", "?", "?"), SlotRenderer.symbols(table.view()));
        assertTrue(table.act(DemoAction.SPIN).finished());
        assertEquals(List.of("7", "BAR", "CHERRY"), SlotRenderer.symbols(table.view()));
        assertEquals(0, table.payout());
    }

    @Test
    void coversTheBackendSymbolSetWithTransparentPixelArt() throws Exception {
        assertEquals(Set.copyOf(SlotRules.SYMBOLS), SlotArtwork.SYMBOL_FILES.keySet());
        for (String file : SlotArtwork.SYMBOL_FILES.values()) {
            var path = Path.of("..", "assets", "casino", "slot", "symbols", file + ".png");
            var sprite = ImageIO.read(path.toFile());
            assertEquals(128, sprite.getWidth());
            assertEquals(128, sprite.getHeight());
            assertEquals(0, sprite.getRGB(0, 0) >>> 24);
            int coveredPixels = 0;
            for (int y = 0; y < sprite.getHeight(); y++) {
                for (int x = 0; x < sprite.getWidth(); x++) {
                    if ((sprite.getRGB(x, y) >>> 24) >= 225) coveredPixels++;
                }
            }
            assertTrue(coveredPixels > 2400 && coveredPixels < 11000, file);
        }
    }

    @Test
    void allReelsStopAtExactlyThePublishedSymbolsAfterTheirBounce() {
        assertEquals(2.4f, SlotMotion.stopTime(0));
        assertEquals(3.55f, SlotMotion.stopTime(1));
        assertEquals(5.25f, SlotMotion.stopTime(2));
        assertTrue(SlotMotion.stopTime(2) - SlotMotion.stopTime(1)
                > SlotMotion.stopTime(1) - SlotMotion.stopTime(0));
        int count = SlotRules.SYMBOLS.size();
        for (int reel = 0; reel < SlotMotion.REELS; reel++) {
            for (int published = 0; published < count; published++) {
                int start = (reel + 2) % count;
                int end = SlotMotion.stopAt(start, published, reel);
                assertEquals(published, Math.floorMod(end, count));
                assertEquals(start, SlotMotion.position(start, end, reel, 0f));
                assertTrue(SlotMotion.position(start, end, reel, 1f) > start);
                assertTrue(SlotMotion.position(start, end, reel, SlotMotion.stopTime(reel) + .07f) > end);
                assertEquals(end, SlotMotion.position(start, end, reel, SlotMotion.endTime()));
            }
        }
    }

    @Test
    void celebratesOnlyOfficialWinsAndOnlyHighlightsMatchingReels() {
        var pair = new SlotCelebration(RoundOutcome.WON, List.of("7", "BAR", "7"), SlotRules.PAIR_PAYOUT, true);
        assertTrue(pair.winningReel(0));
        assertFalse(pair.winningReel(1));
        assertTrue(pair.winningReel(2));
        assertFalse(pair.jackpot);
        assertEquals(0, pair.counter());
        pair.advance(1f);
        assertEquals(SlotRules.PAIR_PAYOUT, pair.counter());

        var jackpot = new SlotCelebration(RoundOutcome.WON, List.of("BELL", "BELL", "BELL"),
                SlotRules.JACKPOT_PAYOUT, false);
        assertTrue(jackpot.jackpot);
        assertTrue(jackpot.winningReel(1));
        assertEquals(SlotRules.JACKPOT_PAYOUT, jackpot.counter());

        var loss = new SlotCelebration(RoundOutcome.LOST, List.of("7", "STAR", "CHERRY"), 0, true);
        assertFalse(loss.winningReel(0));
        assertFalse(loss.lamp(3));
        assertEquals(0, loss.counter());
    }

}
