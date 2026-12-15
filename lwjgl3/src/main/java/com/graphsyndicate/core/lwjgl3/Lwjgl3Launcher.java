package com.graphsyndicate.core.lwjgl3;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.ui.theme.Theme;
import org.lwjgl.glfw.GLFW;

/** Launches the desktop (LWJGL3) application. */
public class Lwjgl3Launcher {
    /**
     * Starts the desktop game after applying platform-specific JVM startup requirements.
     *
     * @param args launcher arguments, currently unused
     */
    public static void main(String[] args) {
        if (StartupHelper.startNewJvmIfRequired()) return; // This handles macOS support and helps on Windows.
        DesktopIdentity.prepare();
        var display = System.getenv("DISPLAY");
        if (System.getProperty("os.name").equals("Linux") && display != null && !display.isBlank()) {
            // X11 y XWayland permiten asociar la ventana con el lanzador mediante WM_CLASS.
            GLFW.glfwInitHint(GLFW.GLFW_PLATFORM, GLFW.GLFW_PLATFORM_X11);
        }
        createApplication();
    }

    /** Creates the desktop backend and enters its application loop. */
    private static Lwjgl3Application createApplication() {
        return new Lwjgl3Application(new GraphSyndicateGame(), getDefaultConfiguration());
    }

    /** Returns a monitor-aware window configuration shared with the development launcher. */
    static Lwjgl3ApplicationConfiguration getDefaultConfiguration() {
        Lwjgl3ApplicationConfiguration configuration = new Lwjgl3ApplicationConfiguration();
        configuration.setTitle("Graph Syndicate");
        // Match the display refresh rate and retain a software cap for drivers that ignore VSync.
        configuration.useVsync(true);
        configuration.setForegroundFPS(Lwjgl3ApplicationConfiguration.getDisplayMode().refreshRate + 1);

        // Fit the initial 16:9 window within both the monitor and the reference canvas.
        var desktop = Lwjgl3ApplicationConfiguration.getDisplayMode();
        int width = Math.min(Theme.REFERENCE_WIDTH, desktop.width);
        int height = Math.min(Theme.REFERENCE_HEIGHT, desktop.height);
        configuration.setWindowedMode(Math.min(width, height * 16 / 9), Math.min(height, width * 9 / 16));
        configuration.setWindowSizeLimits(960, 540, -1, -1);
        configuration.setWindowIcon("casino/brand/icon-16.png", "casino/brand/icon-32.png",
                "casino/brand/icon-48.png", "casino/brand/icon-64.png", "casino/brand/icon-128.png",
                "casino/brand/icon-256.png", "casino/brand/icon-512.png");

        return configuration;
    }
}