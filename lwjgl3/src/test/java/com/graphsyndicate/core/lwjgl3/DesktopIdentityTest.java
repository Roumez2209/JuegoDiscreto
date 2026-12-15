package com.graphsyndicate.core.lwjgl3;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class DesktopIdentityTest {
    @Test
    void independentWindowsKeepTheirOwnIcons(@TempDir Path directory) throws IOException {
        Path jar = directory.resolve("Graph Syndicate 100%.jar");
        Runnable first = DesktopIdentity.register(directory, jar);
        Runnable second = DesktopIdentity.register(directory, jar);
        first.run();
        try (var files = Files.list(directory)) {
            var remaining = files.toList();
            assertEquals(2, remaining.size());
            Path entry = remaining.stream().filter(p -> p.toString().endsWith(".desktop")).findFirst().orElseThrow();
            String content = Files.readString(entry);
            assertTrue(content.contains("StartupWMClass=Graph Syndicate"));
            assertTrue(content.contains("Graph Syndicate 100%%.jar"));
            assertTrue(content.contains("NoDisplay=true"));
            assertTrue(remaining.stream().anyMatch(p -> content.contains("Icon=" + p)));
        }
        second.run();
        try (var files = Files.list(directory)) {
            assertEquals(0, files.count());
        }
    }
}
