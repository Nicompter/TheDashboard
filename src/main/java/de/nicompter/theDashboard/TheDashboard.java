package de.nicompter.theDashboard;

import de.nicompter.theDashboard.auth.AuthManager;
import de.nicompter.theDashboard.config.DashboardConfig;
import de.nicompter.theDashboard.http.Router;
import de.nicompter.theDashboard.http.WebServer;
import de.nicompter.theDashboard.logs.LogService;
import de.nicompter.theDashboard.routes.ActionRoutes;
import de.nicompter.theDashboard.routes.AuthRoutes;
import de.nicompter.theDashboard.routes.StateRoutes;
import de.nicompter.theDashboard.server.ServerAccess;
import org.bstats.bukkit.Metrics;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.net.BindException;
import java.nio.file.Path;
import java.util.List;

public class TheDashboard extends JavaPlugin {
    private static final int BSTATS_ID = 27057;

    private WebServer webServer;
    private LogService logService;
    private AuthManager auth;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        // Neue Optionen (z. B. bind, trust-proxy) in bestehende Configs älterer Versionen übernehmen
        getConfig().options().copyDefaults(true);
        saveConfig();
        new Metrics(this, BSTATS_ID);

        DashboardConfig config = new DashboardConfig(this);
        ServerAccess server = new ServerAccess(this);
        auth = new AuthManager(config, server, getLogger());
        String generated = auth.initialize();

        Path serverRoot = getServer().getWorldContainer().toPath().toAbsolutePath();
        logService = new LogService(LogService.resolveLogFile(config.getLogFileOverride(), serverRoot), getLogger());
        logService.start();

        Router router = new Router();
        AuthRoutes.register(router, auth, config, server);
        StateRoutes.register(router, server, logService);
        ActionRoutes.register(router, server, config, getLogger());

        webServer = new WebServer(config, auth, router, getLogger());
        try {
            webServer.start();
            getLogger().info("Dashboard erreichbar auf http://" + config.getBindAddress() + ":" + config.getPort());
        } catch (BindException e) {
            getLogger().severe("Port " + config.getPort() + " ist bereits belegt – Dashboard nicht gestartet. "
                    + "Ändere webserver.port in der config.yml.");
        } catch (Exception e) {
            getLogger().severe("Dashboard konnte nicht gestartet werden: " + e);
        }

        if (generated != null) printPasswordBanner(generated, "Erster Start: Es wurde ein Passwort für das Dashboard erzeugt.");
        if ("0.0.0.0".equals(config.getBindAddress())) {
            getLogger().info("Tipp: Für Zugriff von außen einen Reverse-Proxy mit HTTPS nutzen und webserver.bind auf 127.0.0.1 setzen.");
        }
    }

    @Override
    public void onDisable() {
        if (webServer != null) webServer.stop();
        if (logService != null) logService.stop();
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label,
                             @NotNull String[] args) {
        if (args.length == 1 && args[0].equalsIgnoreCase("resetpassword")) {
            String pw = auth.resetPassword();
            if (sender instanceof ConsoleCommandSender) {
                printPasswordBanner(pw, "Neues Dashboard-Passwort erzeugt. Alle Sitzungen wurden abgemeldet.");
            } else {
                // Nur dem Spieler zeigen, nicht ins Log schreiben
                sender.sendMessage("§a[TheDashboard] Neues Passwort: §f" + pw);
                sender.sendMessage("§7Bitte nach dem Login direkt ändern. Alle Sitzungen wurden abgemeldet.");
                getLogger().info(sender.getName() + " hat das Dashboard-Passwort zurückgesetzt.");
            }
            return true;
        }
        sender.sendMessage("§7Verwendung: /" + label + " resetpassword");
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias,
                                      @NotNull String[] args) {
        if (args.length == 1 && "resetpassword".startsWith(args[0].toLowerCase())) return List.of("resetpassword");
        return List.of();
    }

    private void printPasswordBanner(String password, String headline) {
        getLogger().warning("============================================================");
        getLogger().warning(headline);
        getLogger().warning("  Passwort: " + password);
        getLogger().warning("Nach dem ersten Login musst du es im Dashboard ändern.");
        getLogger().warning("============================================================");
    }
}
