package com.graphsyndicate.core.character;

import java.util.List;

/** Presentation-only identity retained for the lifetime of a session. */
public record CharacterDefinition(String id, String name, String title, String description,
                                  String primary, String trim, String companionName, List<String> lines) {
    public boolean hasCat() {
        return "humo".equals(id);
    }

    public CharacterDefinition {
        lines = List.copyOf(lines);
    }
}
