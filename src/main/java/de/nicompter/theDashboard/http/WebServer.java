package de.nicompter.theDashboard.http;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import de.nicompter.theDashboard.auth.AuthManager;
import de.nicompter.theDashboard.config.DashboardConfig;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Eingebetteter HTTP-Server auf Basis von com.sun.net.httpserver (im JDK enthalten, keine Fremdbibliothek).
 * Statische Dateien werden beim Start einmal geladen; API-Routen kommen aus dem {@link Router}.
 */
public final class WebServer {
    private static final int MAX_BODY_BYTES = 64 * 1024;
    private static final int THREADS = 4;

    private static final String CSP = String.join("; ",
            "default-src 'self'",
            "script-src 'self'",
            "style-src 'self' 'unsafe-inline'",
            "img-src 'self' data: https://mineskin.eu",
            "connect-src 'self'",
            "frame-ancestors 'none'",
            "base-uri 'none'",
            "form-action 'none'");

    private final DashboardConfig config;
    private final AuthManager auth;
    private final Router router;
    private final Logger log;
    private final Map<String, Response> assets = new HashMap<>();
    private final String htmlTemplate;

    private HttpServer server;
    private ExecutorService pool;

    public WebServer(DashboardConfig config, AuthManager auth, Router router, Logger log) {
        this.config = config;
        this.auth = auth;
        this.router = router;
        this.log = log;
        this.htmlTemplate = new String(resource("frontend.html"), StandardCharsets.UTF_8);
        assets.put("/frontend.css", Response.asset("text/css; charset=utf-8", resource("frontend.css")));
        assets.put("/frontend.js", Response.asset("text/javascript; charset=utf-8", resource("frontend.js")));
        assets.put("/i18n.js", Response.asset("text/javascript; charset=utf-8", resource("i18n.js")));
        assets.put("/favicon.ico", Response.asset("image/x-icon", resource("favicon.ico")));
    }

    public void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(config.getBindAddress(), config.getPort()), 0);
        AtomicInteger n = new AtomicInteger();
        pool = Executors.newFixedThreadPool(THREADS, r -> {
            Thread t = new Thread(r, "TheDashboard-HTTP-" + n.incrementAndGet());
            t.setDaemon(true);
            return t;
        });
        server.setExecutor(pool);
        server.createContext("/", this::dispatch);
        server.start();
    }

    public void stop() {
        if (server != null) server.stop(0);
        if (pool != null) pool.shutdownNow();
    }

    public InetSocketAddress address() {
        return server == null ? null : server.getAddress();
    }

    private void dispatch(HttpExchange ex) {
        Response res;
        String path = ex.getRequestURI().getPath();
        try {
            res = handle(ex, path);
        } catch (HttpError e) {
            res = Response.error(e);
        } catch (Exception e) {
            log.log(Level.SEVERE, "Fehler bei " + ex.getRequestMethod() + " " + path, e);
            res = Response.error(new HttpError(500, "internal", "Interner Fehler, Details in der Serverkonsole"));
        }
        send(ex, res);
    }

    private Response handle(HttpExchange ex, String path) throws Exception {
        String method = ex.getRequestMethod();

        if ("/".equals(path) || "/frontend".equals(path)) {
            requireGet(method);
            String html = htmlTemplate.replace("__LANG__", config.getLanguage());
            return new Response(200, "text/html; charset=utf-8", html.getBytes(StandardCharsets.UTF_8), false);
        }
        Response asset = assets.get(path);
        if (asset != null) {
            requireGet(method);
            return asset;
        }

        Router.Route route = router.find(path);
        if (route == null) throw HttpError.notFound("not_found", "Nicht gefunden");
        if (!route.method().equals(method)) {
            throw new HttpError(405, "method_not_allowed", "Nur " + route.method() + " erlaubt");
        }

        Request req = new Request(method, path, ex.getRequestURI().getRawQuery(), readBody(ex),
                clientIp(ex), ex.getRequestHeaders().getFirst("Authorization"));
        if (route.authRequired()) {
            AuthManager.Session s = auth.authenticate(req.authorization());
            if (s == null) throw new HttpError(401, "unauthorized", "Nicht angemeldet oder Sitzung abgelaufen");
            if (s.mustChangePassword() && !path.startsWith("/auth/")) {
                throw new HttpError(403, "must_change_password", "Bitte zuerst das Passwort ändern");
            }
            req.setSession(s);
        }
        return route.handler().handle(req);
    }

    private static void requireGet(String method) throws HttpError {
        if (!"GET".equals(method) && !"HEAD".equals(method)) {
            throw new HttpError(405, "method_not_allowed", "Nur GET erlaubt");
        }
    }

    private String clientIp(HttpExchange ex) {
        if (config.isTrustProxy()) {
            String xff = ex.getRequestHeaders().getFirst("X-Forwarded-For");
            if (xff != null && !xff.isBlank()) return xff.split(",")[0].trim();
        }
        return ex.getRemoteAddress().getAddress().getHostAddress();
    }

    private static String readBody(HttpExchange ex) throws IOException, HttpError {
        String cl = ex.getRequestHeaders().getFirst("Content-Length");
        if (cl != null) {
            try {
                if (Long.parseLong(cl.trim()) > MAX_BODY_BYTES) throw tooLarge();
            } catch (NumberFormatException ignored) {
                // Länge wird unten trotzdem begrenzt
            }
        }
        try (InputStream in = ex.getRequestBody()) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int r;
            while ((r = in.read(buf)) != -1) {
                out.write(buf, 0, r);
                if (out.size() > MAX_BODY_BYTES) throw tooLarge();
            }
            return out.toString(StandardCharsets.UTF_8);
        }
    }

    private static HttpError tooLarge() {
        return new HttpError(413, "too_large", "Anfrage zu groß");
    }

    private void send(HttpExchange ex, Response res) {
        try (ex) {
            Headers h = ex.getResponseHeaders();
            h.set("Content-Type", res.contentType());
            h.set("X-Content-Type-Options", "nosniff");
            h.set("X-Frame-Options", "DENY");
            h.set("Referrer-Policy", "no-referrer");
            h.set("Content-Security-Policy", CSP);
            h.set("Cache-Control", res.cacheable() ? "public, max-age=300" : "no-store");
            boolean head = "HEAD".equals(ex.getRequestMethod());
            byte[] body = res.body();
            ex.sendResponseHeaders(res.status(), head || body.length == 0 ? -1 : body.length);
            if (!head && body.length > 0) {
                try (OutputStream os = ex.getResponseBody()) {
                    os.write(body);
                }
            }
        } catch (IOException e) {
            // Client hat die Verbindung geschlossen – nicht weiter tragisch
        }
    }

    private static byte[] resource(String name) {
        try (InputStream in = WebServer.class.getResourceAsStream("/" + name)) {
            if (in == null) throw new IllegalStateException("Ressource fehlt: " + name);
            return in.readAllBytes();
        } catch (IOException e) {
            throw new IllegalStateException("Ressource nicht lesbar: " + name, e);
        }
    }
}
