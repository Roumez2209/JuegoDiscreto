package com.graphsyndicate.core.lwjgl3;

import org.lwjgl.system.JNI;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.windows.WindowsLibrary;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static java.nio.file.StandardOpenOption.CREATE_NEW;
import static org.lwjgl.system.MemoryUtil.memAddress;

/** Publica la identidad antes de que el escritorio reciba la primera ventana. */
final class DesktopIdentity {
    private DesktopIdentity() {}

    static void prepare() {
        String os = System.getProperty("os.name");
        try {
            if (os.startsWith("Windows")) {
                configureWindows();
            } else if (os.equals("Linux")) {
                Path jar = Path.of(DesktopIdentity.class.getProtectionDomain().getCodeSource().getLocation().toURI());
                if (!Files.isRegularFile(jar)) return;
                String data = System.getenv("XDG_DATA_HOME");
                Path home = data != null && Path.of(data).isAbsolute()
                        ? Path.of(data) : Path.of(System.getProperty("user.home"), ".local", "share");
                var registration = register(home.resolve("applications"), jar);
                Runtime.getRuntime().addShutdownHook(new Thread(registration, "graph-syndicate-cleanup"));
            }
        } catch (Exception | LinkageError error) {
            System.err.println("No se pudo registrar el icono del juego: " + error);
        }
    }

    static Runnable register(Path applications, Path jar) throws IOException {
        Files.createDirectories(applications);
        // Cada proceso elimina únicamente sus propios archivos al salir.
        String id = "graph-syndicate-" + UUID.randomUUID();
        Path icon = applications.resolve(id + ".png");
        Path entry = applications.resolve(id + ".desktop");
        Runnable cleanup = () -> {
            for (Path file : new Path[]{entry, icon}) {
                try {
                    Files.deleteIfExists(file);
                } catch (IOException error) {
                    System.err.println("No se pudo retirar " + file + ": " + error);
                }
            }
        };
        try (var stream = DesktopIdentity.class.getResourceAsStream("/casino/brand/icon-256.png")) {
            if (stream == null) throw new IOException("Falta el icono del JAR");
            Files.copy(stream, icon);
            String path = jar.toString();
            if (path.contains("\n") || path.contains("\r") || applications.toString().matches("(?s).*[\\r\\n].*")) {
                throw new IOException("Ruta incompatible con el formato de escritorio");
            }
            String escaped = path.replace("\\", "\\\\").replace("\"", "\\\"")
                    .replace("$", "\\$").replace("`", "\\`").replace("%", "%%").replace("\\", "\\\\");
            Files.writeString(entry, """
                    [Desktop Entry]
                    Type=Application
                    Name=Graph Syndicate
                    NoDisplay=true
                    StartupWMClass=Graph Syndicate
                    Icon=%s
                    Exec=java -jar "%s"
                    """.formatted(icon.toString().replace("\\", "\\\\"), escaped), CREATE_NEW);
            return cleanup;
        } catch (IOException error) {
            cleanup.run();
            throw error;
        }
    }

    private static void configureWindows() {
        // Windows agrupa las ventanas Java por proceso si el juego carece de identidad propia.
        String shell = Path.of(System.getenv("SystemRoot"), "System32", "shell32.dll").toString();
        try (var library = new WindowsLibrary(shell); var stack = MemoryStack.stackPush()) {
            long function = library.getFunctionAddress("SetCurrentProcessExplicitAppUserModelID");
            if (function == 0) throw new IllegalStateException("AppUserModelID no disponible");
            int result = JNI.callPI(memAddress(stack.UTF16("GraphSyndicate.Game")), function);
            if (result < 0) throw new IllegalStateException("HRESULT " + result);
        }
    }
}
