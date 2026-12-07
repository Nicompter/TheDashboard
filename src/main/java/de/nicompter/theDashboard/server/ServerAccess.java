package de.nicompter.theDashboard.server;

import com.destroystokyo.paper.profile.PlayerProfile;
import de.nicompter.theDashboard.http.HttpError;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Pattern;

/**
 * Bündelt alle Zugriffe auf die Bukkit-API aus den HTTP-Threads.
 * Bukkit ist nicht threadsicher: Alles läuft über den Main-Thread, Mojang-Abfragen dagegen
 * auf dem aufrufenden HTTP-Thread, damit der Server dabei nicht hängt.
 */
public final class ServerAccess {
    /** Java-Namen, Offline-Mode-Namen und Bedrock-Präfixe (z. B. Floodgate ".") */
    private static final Pattern NAME = Pattern.compile("^[A-Za-z0-9_.*\\-]{1,32}$");
    private static final long TIMEOUT_SECONDS = 10;

    private final Plugin plugin;

    public ServerAccess(Plugin plugin) {
        this.plugin = plugin;
    }

    @FunctionalInterface
    public interface SyncAction<T> {
        T call() throws Exception;
    }

    /** Führt die Aktion auf dem Main-Thread aus und wartet auf das Ergebnis. */
    public <T> T sync(SyncAction<T> action) throws Exception {
        if (Bukkit.isPrimaryThread()) return action.call();
        if (!plugin.isEnabled()) throw new HttpError(503, "server_busy", "Plugin wird gerade deaktiviert");
        Callable<T> c = action::call;
        try {
            return Bukkit.getScheduler().callSyncMethod(plugin, c).get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (TimeoutException e) {
            throw new HttpError(503, "server_busy", "Server antwortet nicht (überlastet?)");
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof Exception ex) throw ex;
            throw e;
        }
    }

    /** Für Aktionen ohne Rückgabewert, z. B. Stop/Restart: nur einplanen, nicht warten. */
    public void later(Runnable r) {
        Bukkit.getScheduler().runTask(plugin, r);
    }

    public static String validateName(String name) throws HttpError {
        if (name == null || !NAME.matcher(name).matches()) {
            throw new HttpError(400, "invalid_name", "Ungültiger Spielername");
        }
        return name;
    }

    /**
     * Findet einen Spieler über den Namen, auch wenn er nie auf dem Server war.
     * Unbekannte Namen werden im Online-Mode bei Mojang nachgeschlagen, und zwar auf diesem Thread,
     * nicht auf dem Main-Thread.
     */
    public OfflinePlayer resolvePlayer(String rawName) throws Exception {
        String name = validateName(rawName);
        OfflinePlayer known = sync(() -> {
            Player online = Bukkit.getPlayerExact(name);
            return online != null ? online : Bukkit.getOfflinePlayerIfCached(name);
        });
        if (known != null) return known;

        boolean onlineMode = sync(Bukkit::getOnlineMode);
        if (!onlineMode) {
            // Offline-Mode: UUID wird lokal aus dem Namen berechnet, kein Netzwerkzugriff
            return sync(() -> Bukkit.getOfflinePlayer(name));
        }

        PlayerProfile profile = Bukkit.createProfile(name);
        boolean found;
        try {
            found = profile.complete(false);
        } catch (Exception e) {
            found = false;
        }
        if (!found || profile.getId() == null) {
            throw HttpError.notFound("player_not_found", "Spieler \"" + name + "\" existiert nicht");
        }
        // complete() legt das Profil im User-Cache ab; danach ist der Zugriff per Name auch auf dem Main-Thread schnell
        return sync(() -> {
            OfflinePlayer cached = Bukkit.getOfflinePlayerIfCached(name);
            return cached != null ? cached : Bukkit.getOfflinePlayer(profile.getId());
        });
    }

    public static PlayerProfile profileOf(OfflinePlayer p) {
        if (p instanceof Player online) return online.getPlayerProfile();
        return Bukkit.createProfile(p.getUniqueId(), p.getName());
    }
}
