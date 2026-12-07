package de.nicompter.theDashboard.routes;

import de.nicompter.theDashboard.config.DashboardConfig;
import de.nicompter.theDashboard.http.HttpError;
import de.nicompter.theDashboard.http.Request;
import de.nicompter.theDashboard.http.Response;
import de.nicompter.theDashboard.http.Router;
import de.nicompter.theDashboard.server.ServerAccess;
import io.papermc.paper.ban.BanListType;
import net.kyori.adventure.text.Component;
import org.bukkit.BanEntry;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.ban.ProfileBanList;
import org.bukkit.entity.Player;

import java.util.logging.Logger;

/**
 * Schreibende Endpunkte. Jede Aktion läuft auf dem Main-Thread; der Client bekommt das echte
 * Ergebnis zurück (z. B. 404, wenn der Spieler nicht existiert) statt eines pauschalen "OK".
 */
public final class ActionRoutes {
    private static final int MAX_REASON = 256;
    private static final int MAX_COMMAND = 1000;

    private ActionRoutes() {}

    public static void register(Router router, ServerAccess server, DashboardConfig config, Logger log) {
        router.post("/kick", req -> {
            String name = ServerAccess.validateName(req.requireString("name"));
            String reason = reason(req, config, "Du wurdest gekickt.", "You were kicked.");
            boolean kicked = server.sync(() -> {
                Player p = Bukkit.getPlayerExact(name);
                if (p == null) return false;
                p.kick(Component.text(reason));
                return true;
            });
            if (!kicked) throw HttpError.notFound("player_offline", name + " ist nicht online");
            audit(log, req, "Kick " + name);
            return Response.ok();
        });

        router.post("/ban", req -> {
            OfflinePlayer target = server.resolvePlayer(req.requireString("name"));
            String reason = reason(req, config, "Gebannt über Dashboard", "Banned via Dashboard");
            server.sync(() -> {
                ProfileBanList bans = Bukkit.getBanList(BanListType.PROFILE);
                bans.addBan(ServerAccess.profileOf(target), reason, (java.time.Instant) null, "Dashboard");
                Player online = target.getPlayer();
                if (online != null) online.kick(Component.text(en(config) ? "You were banned." : "Du wurdest gebannt."));
                return null;
            });
            audit(log, req, "Ban " + target.getName());
            return Response.ok();
        });

        router.post("/unban", req -> {
            String name = ServerAccess.validateName(req.requireString("name"));
            boolean found = server.sync(() -> {
                ProfileBanList bans = Bukkit.getBanList(BanListType.PROFILE);
                for (BanEntry<?> e : bans.getEntries()) {
                    if (e.getBanTarget() instanceof com.destroystokyo.paper.profile.PlayerProfile p
                            && name.equalsIgnoreCase(p.getName())) {
                        bans.pardon(p);
                        return true;
                    }
                }
                return false;
            });
            if (!found) throw HttpError.notFound("not_banned", name + " ist nicht gebannt");
            audit(log, req, "Unban " + name);
            return Response.ok();
        });

        router.post("/op", req -> playerAction(req, server, log, "Op", p -> p.setOp(true)));
        router.post("/deop", req -> playerAction(req, server, log, "Deop", p -> p.setOp(false)));
        router.post("/whitelist/add", req -> playerAction(req, server, log, "Whitelist +", p -> p.setWhitelisted(true)));
        router.post("/whitelist/remove", req -> playerAction(req, server, log, "Whitelist -", p -> p.setWhitelisted(false)));

        router.post("/whitelist/enable", req -> {
            Object v = req.json().opt("enabled");
            if (!(v instanceof Boolean enabled)) throw HttpError.badRequest("Feld 'enabled' (true/false) fehlt");
            server.sync(() -> {
                Bukkit.setWhitelist(enabled);
                return null;
            });
            audit(log, req, "Whitelist " + (enabled ? "an" : "aus"));
            return Response.ok();
        });

        router.post("/command", req -> {
            String cmd = req.requireString("cmd");
            if (cmd.startsWith("/")) cmd = cmd.substring(1);
            if (cmd.length() > MAX_COMMAND) throw HttpError.badRequest("Befehl zu lang");
            String toRun = cmd;
            audit(log, req, "Befehl: " + toRun);
            boolean known = server.sync(() -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), toRun));
            return Response.json(new org.json.JSONObject().put("ok", true).put("known", known));
        });

        router.post("/stop", req -> {
            audit(log, req, "Server stoppen");
            server.later(Bukkit::shutdown);
            return Response.ok();
        });

        router.post("/restart", req -> {
            audit(log, req, "Server neustarten");
            server.later(Bukkit::restart);
            return Response.ok();
        });
    }

    @FunctionalInterface
    private interface PlayerChange {
        void apply(OfflinePlayer p);
    }

    private static Response playerAction(Request req, ServerAccess server, Logger log, String label, PlayerChange change)
            throws Exception {
        OfflinePlayer target = server.resolvePlayer(req.requireString("name"));
        server.sync(() -> {
            change.apply(target);
            return null;
        });
        audit(log, req, label + " " + target.getName());
        return Response.ok();
    }

    private static String reason(Request req, DashboardConfig config, String de, String en) throws HttpError {
        String r = req.optString("reason");
        if (r == null || r.isBlank()) return en(config) ? en : de;
        return r.length() > MAX_REASON ? r.substring(0, MAX_REASON) : r;
    }

    private static boolean en(DashboardConfig config) {
        return "en".equals(config.getLanguage());
    }

    /** Protokolliert Aktionen in der Serverkonsole, damit nachvollziehbar ist, was über das Panel passiert ist. */
    private static void audit(Logger log, Request req, String what) {
        log.info("[Dashboard " + req.clientIp() + "] " + what);
    }
}
