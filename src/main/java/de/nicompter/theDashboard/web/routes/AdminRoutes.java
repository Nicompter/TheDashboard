package de.nicompter.theDashboard.web.routes;

import com.destroystokyo.paper.profile.PlayerProfile;
import de.nicompter.theDashboard.TheDashboard;
import de.nicompter.theDashboard.web.PlayerService;
import de.nicompter.theDashboard.web.http.RequestUtils;
import de.nicompter.theDashboard.web.http.RouteHandler;
import de.nicompter.theDashboard.web.http.RouteRegistry;
import fi.iki.elonen.NanoHTTPD;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.logging.Level;

public final class AdminRoutes {
    private AdminRoutes() {
    }

    public static void register(RouteRegistry routes, TheDashboard plugin, AuthState auth) {
        routes.put("/kick", nameReasonPostRoute(plugin, "Kick", (name, reason) -> {
            Player p = Bukkit.getPlayerExact(name);
            if (p != null) {
                String r;
                if (reason == null || reason.isEmpty()) {
                    r = "en".equals(auth.getLanguage()) ? "You were kicked." : "Du wurdest gekickt.";
                } else {
                    r = reason;
                }
                p.kick(Component.text(r));
            }
        }));

        routes.put("/ban", nameReasonPostRoute(plugin, "Ban", (name, reason) -> {
            @SuppressWarnings("deprecation")
            org.bukkit.BanList<PlayerProfile> bl = Bukkit.getBanList(org.bukkit.BanList.Type.PROFILE);
            PlayerProfile profile = PlayerService.resolveProfile(name);
            if (profile == null)
                return;

            String defaultReason = "en".equals(auth.getLanguage()) ? "Banned via Dashboard" : "Gebannt über Dashboard";
            bl.addBan(profile, (reason == null || reason.isEmpty()) ? defaultReason : reason, (java.time.Instant) null,
                    "Dashboard");
            Player p = Bukkit.getPlayerExact(name);
            if (p != null) {
                String msg = "en".equals(auth.getLanguage()) ? "You were banned." : "Du wurdest gebannt.";
                p.kick(Component.text(msg));
            }
        }));

        routes.put("/unban", namePostRoute(plugin, "Unban", name -> {
            @SuppressWarnings("deprecation")
            org.bukkit.BanList<PlayerProfile> bl = Bukkit.getBanList(org.bukkit.BanList.Type.PROFILE);
            PlayerProfile profile = PlayerService.resolveProfile(name);
            if (profile == null)
                return;
            bl.pardon(profile);
        }));

        routes.put("/op", namePostRoute(plugin, "Op", name -> Bukkit.getOfflinePlayer(name).setOp(true)));
        routes.put("/deop", namePostRoute(plugin, "Deop", name -> Bukkit.getOfflinePlayer(name).setOp(false)));

        routes.put("/command", session -> {
            if (session.getMethod() != NanoHTTPD.Method.POST) {
                return new RouteHandler.HandlerResult(NanoHTTPD.Response.Status.METHOD_NOT_ALLOWED, "text/plain",
                        "Method Not Allowed");
            }
            try {
                String body = RequestUtils.readBody(session);
                String cmd = RequestUtils.extractField(body, session, "cmd");
                if ((cmd == null || cmd.isEmpty()) && body != null) {
                    cmd = body.trim();
                }
                if (cmd == null || cmd.isEmpty()) {
                    return new RouteHandler.HandlerResult(NanoHTTPD.Response.Status.BAD_REQUEST, "text/plain",
                            "Missing cmd");
                }
                final String toRun = cmd;
                Bukkit.getScheduler().runTask(plugin, () -> {
                    try {
                        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), toRun);
                    } catch (Exception ex) {
                        plugin.getLogger().log(Level.SEVERE, "Error while executing command: " + toRun, ex);
                    }
                });
                return RouteHandler.HandlerResult.ok("text/plain", "OK");
            } catch (Exception ex) {
                return new RouteHandler.HandlerResult(NanoHTTPD.Response.Status.INTERNAL_ERROR, "text/plain",
                        "Error: " + ex.getMessage());
            }
        });
    }

    private static void scheduleSafe(TheDashboard plugin, String actionName, String target, Runnable task) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            try {
                task.run();
            } catch (Exception ex) {
                plugin.getLogger().log(Level.WARNING, actionName + " failed for " + target, ex);
            }
        });
    }

    private static RouteHandler namePostRoute(TheDashboard plugin, String actionName, Consumer<String> action) {
        return session -> {
            if (session.getMethod() != NanoHTTPD.Method.POST) {
                return new RouteHandler.HandlerResult(NanoHTTPD.Response.Status.METHOD_NOT_ALLOWED, "text/plain",
                        "Method Not Allowed");
            }
            String body = RequestUtils.readBody(session);
            String name = RequestUtils.extractField(body, session, "name");
            if (name == null || name.isEmpty()) {
                return new RouteHandler.HandlerResult(NanoHTTPD.Response.Status.BAD_REQUEST, "text/plain",
                        "Missing name");
            }
            scheduleSafe(plugin, actionName, name, () -> action.accept(name));
            return RouteHandler.HandlerResult.ok("text/plain", "OK");
        };
    }

    private static RouteHandler nameReasonPostRoute(TheDashboard plugin, String actionName,
            BiConsumer<String, String> action) {
        return session -> {
            if (session.getMethod() != NanoHTTPD.Method.POST) {
                return new RouteHandler.HandlerResult(NanoHTTPD.Response.Status.METHOD_NOT_ALLOWED, "text/plain",
                        "Method Not Allowed");
            }
            String body = RequestUtils.readBody(session);
            String name = RequestUtils.extractField(body, session, "name");
            String reason = RequestUtils.extractField(body, session, "reason");
            if (name == null || name.isEmpty()) {
                return new RouteHandler.HandlerResult(NanoHTTPD.Response.Status.BAD_REQUEST, "text/plain",
                        "Missing name");
            }
            scheduleSafe(plugin, actionName, name, () -> action.accept(name, reason));
            return RouteHandler.HandlerResult.ok("text/plain", "OK");
        };
    }
}
