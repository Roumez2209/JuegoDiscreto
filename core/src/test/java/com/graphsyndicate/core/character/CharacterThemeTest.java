package com.graphsyndicate.core.character;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CharacterThemeTest {
    @Test
    void keepsTheSelectionColorsAndReturnsToANeutralThemeWithoutSession() {
        var sexpeda = CharacterCatalog.ALL.getFirst();
        var humo = CharacterCatalog.ALL.getLast();
        var warm = CharacterTheme.of(sexpeda);
        var cool = CharacterTheme.of(humo);
        assertEquals(sexpeda.primary(), warm.primary());
        assertEquals(humo.trim(), cool.trim());
        assertNotEquals(warm.ambient(), cool.ambient());
        assertNotEquals(warm.route(), cool.route());
        assertNotEquals(cool, CharacterTheme.of(null));
        assertEquals(warm, CharacterTheme.of(sexpeda));
    }
}
