package de.nicompter.theDashboard;

import fi.iki.elonen.NanoHTTPD;
import de.nicompter.theDashboard.config.DashboardConfig;
import de.nicompter.theDashboard.web.FrontendPage;
import de.nicompter.theDashboard.web.LogService;
import de.nicompter.theDashboard.web.http.RouteHandler;
import de.nicompter.theDashboard.web.http.RouteRegistry;
import de.nicompter.theDashboard.web.routes.AuthState;
import de.nicompter.theDashboard.web.routes.DashboardRoutes;

import java.io.IOException;
import java.io.InputStream;
import java.net.SocketException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class WebServer extends NanoHTTPD {
    private final TheDashboard plugin;
    private final LogService logService;
    private final AuthState auth;
    private final RouteRegistry routes = new RouteRegistry();

    public WebServer(TheDashboard plugin, DashboardConfig config) {
        super(config.getPort());
        this.plugin = plugin;
        this.logService = new LogService(plugin);
        this.auth = new AuthState(config);
        DashboardRoutes.registerAll(plugin, routes, auth, logService);
    }

    public void start() {
        Logger nanoLogger = Logger.getLogger("fi.iki.elonen.NanoHTTPD");
        nanoLogger.setFilter(record -> {
            // Ignore SocketException: broken pipe
            if (record.getThrown() instanceof SocketException se) {
                return !(se.getMessage() != null && se.getMessage().contains("Broken pipe"));
            }
            return true; // log everything else
        });

        try {
            super.start(SOCKET_READ_TIMEOUT, false);
            logService.start();
            plugin.getLogger().info("Web server listening on port " + getListeningPort());
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to start web server: " + e.getMessage());
        }
    }

    @Override
    public void stop() {
        try {
            logService.stop();
        } finally {
            super.stop();
        }
    }

    // Zentrale Handler-Ausführung mit Fehlerbehandlung (entfernt Duplikate)
    private Response handleRouteSafe(String uri, IHTTPSession session) {
        RouteHandler handler = routes.get(uri);
        if (handler == null) {
            return newFixedLengthResponse("404 - Not found");
        }
        try {
            RouteHandler.HandlerResult result = handler.handle(session);
            if (result == null)
                return newFixedLengthResponse("404 - Not found");
            return newFixedLengthResponse(result.status(), result.mimeType(), result.body());
        } catch (Exception ex) {
            plugin.getLogger().log(Level.SEVERE, "Error handling route " + uri, ex);
            return newFixedLengthResponse(Response.Status.INTERNAL_ERROR, "text/plain", "Error: " + ex.getMessage());
        }
    }

    @Override
    public Response serve(IHTTPSession session) {
        String uri = session.getUri();

        // Serve favicon without auth
        if ("/favicon.ico".equals(uri)) {
            try {
                InputStream ico = plugin.getResource("favicon.ico");
                if (ico == null) {
                    return newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "Not found");
                }
                return newChunkedResponse(Response.Status.OK, "image/x-icon", ico);
            } catch (Exception ex) {
                plugin.getLogger().log(Level.WARNING, "Error while serving /favicon.ico", ex);
                return newFixedLengthResponse(Response.Status.INTERNAL_ERROR, "text/plain", "Error");
            }
        }

        // Serve i18n script without auth
        if ("/i18n.js".equals(uri)) {
            try {
                InputStream js = plugin.getResource("i18n.js");
                if (js == null) {
                    return newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "Not found");
                }
                return newChunkedResponse(Response.Status.OK, "application/javascript", js);
            } catch (Exception ex) {
                plugin.getLogger().log(Level.WARNING, "Error while serving /i18n.js", ex);
                return newFixedLengthResponse(Response.Status.INTERNAL_ERROR, "text/plain", "Error");
            }
        }

        // Serve frontend assets without auth
        if ("/frontend.css".equals(uri)) {
            try {
                InputStream css = plugin.getResource("frontend.css");
                if (css == null) {
                    return newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "Not found");
                }
                return newChunkedResponse(Response.Status.OK, "text/css", css);
            } catch (Exception ex) {
                plugin.getLogger().log(Level.WARNING, "Error while serving /frontend.css", ex);
                return newFixedLengthResponse(Response.Status.INTERNAL_ERROR, "text/plain", "Error");
            }
        }

        if ("/frontend.js".equals(uri)) {
            try {
                InputStream js = plugin.getResource("frontend.js");
                if (js == null) {
                    return newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "Not found");
                }
                return newChunkedResponse(Response.Status.OK, "application/javascript", js);
            } catch (Exception ex) {
                plugin.getLogger().log(Level.WARNING, "Error while serving /frontend.js", ex);
                return newFixedLengthResponse(Response.Status.INTERNAL_ERROR, "text/plain", "Error");
            }
        }

        // Root page without auth
        if (uri.equals("/") || uri.equals("/frontend")) {
            return newFixedLengthResponse(Response.Status.OK, "text/html", FrontendPage.get(auth.getLanguage()));
        }

        // Auth/setup endpoints accessible without auth (protected inside route)
        if (uri.equals("/auth/status") || uri.equals("/auth/set-password")) {
            return handleRouteSafe(uri, session);
        }

        // Auth for all other endpoints
        if (!auth.isAuthorized(session)) {
            return newFixedLengthResponse(Response.Status.UNAUTHORIZED, "text/plain", "Unauthorized");
        }

        return handleRouteSafe(uri, session);
    }
}
