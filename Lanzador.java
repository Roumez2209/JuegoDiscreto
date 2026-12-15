import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.awt.Desktop;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Sirve index.html en el equipo local y permite iniciar únicamente el JAR del juego. */
public class Lanzador {
    private static final Path JAR = Path.of("lwjgl3/build/libs/GraphSyndicate-1.0.0.jar");
    private static final String LOGO = "assets/casino/brand/emblema.png";

    public static void main(String[] args) throws Exception {
        if (!Files.isRegularFile(JAR)) {
            System.err.println("Falta " + JAR + ". Ejecuta primero la tarea Gradle :lwjgl3:jar.");
            return;
        }
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        String origin = "http://127.0.0.1:" + server.getAddress().getPort();
        String token = UUID.randomUUID().toString();
        var launched = new CountDownLatch(1);
        server.createContext("/", request -> {
            try (request) {
                String path = request.getRequestURI().getPath();
                if (path.equals("/index.html") || path.equals("/" + LOGO)) {
                    String type = path.equals("/index.html") ? "text/html; charset=utf-8" : "image/png";
                    send(request, 200, type, Files.readAllBytes(Path.of(path.substring(1))));
                    return;
                }
                // Solo la página de esta sesión puede solicitar el inicio. El cliente no elige el ejecutable.
                var headers = request.getRequestHeaders();
                if (!path.equals("/jugar") || !request.getRequestMethod().equals("POST")
                        || !origin.equals(headers.getFirst("Origin")) || !token.equals(headers.getFirst("X-Launcher"))
                        || launched.getCount() == 0) {
                    request.sendResponseHeaders(403, -1);
                    return;
                }
                String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
                try {
                    new ProcessBuilder(java, "-jar", JAR.toString()).inheritIO().start();
                } catch (IOException error) {
                    send(request, 500, "text/plain", "No se pudo iniciar Java.".getBytes(StandardCharsets.UTF_8));
                    return;
                }
                launched.countDown();
                send(request, 200, "text/plain", "Juego iniciado. Puedes cerrar esta pestaña.".getBytes(StandardCharsets.UTF_8));
            }
        });
        server.start();
        try {
            URI page = URI.create(origin + "/index.html#" + token);
            System.out.println(page);
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                try {
                    Desktop.getDesktop().browse(page);
                } catch (IOException error) {
                    System.err.println("Abre el enlace anterior en el navegador.");
                }
            }
            launched.await(5, TimeUnit.MINUTES);
        } finally {
            server.stop(2);
        }
    }

    private static void send(HttpExchange request, int status, String type, byte[] data) throws IOException {
        request.getResponseHeaders().set("Content-Type", type);
        request.getResponseHeaders().set("Content-Security-Policy", "frame-ancestors 'none'");
        request.sendResponseHeaders(status, data.length);
        request.getResponseBody().write(data);
    }
}
