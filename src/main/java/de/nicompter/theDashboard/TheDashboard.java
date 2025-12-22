package de.nicompter.theDashboard;

import de.nicompter.theDashboard.config.DashboardConfig;
import org.bukkit.plugin.java.JavaPlugin;

public class TheDashboard extends JavaPlugin {
    private WebServer webServer;

    @Override
    public void onEnable() {
        // Create config.yml if not present
        saveDefaultConfig();
        int pluginId = 27057; // <-- Replace with the id of your plugin!
        @SuppressWarnings("unused")
        Metrics metrics = new Metrics(this, pluginId);

        DashboardConfig config = new DashboardConfig(this);
        int port = config.getPort();
        getLogger().info("Starting web server on port " + port);
        webServer = new WebServer(this, config);
        webServer.start();
    }

    @Override
    public void onDisable() {
        if (webServer != null) {
            webServer.stop();
        }
    }
}
