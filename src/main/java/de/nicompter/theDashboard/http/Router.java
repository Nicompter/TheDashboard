package de.nicompter.theDashboard.http;

import java.util.HashMap;
import java.util.Map;

public final class Router {
    @FunctionalInterface
    public interface Handler {
        Response handle(Request req) throws Exception;
    }

    /** @param authRequired false nur für Login/Status */
    public record Route(String method, boolean authRequired, Handler handler) {}

    private final Map<String, Route> routes = new HashMap<>();

    public Router get(String path, Handler h) { return add(path, new Route("GET", true, h)); }
    public Router post(String path, Handler h) { return add(path, new Route("POST", true, h)); }
    public Router publicGet(String path, Handler h) { return add(path, new Route("GET", false, h)); }
    public Router publicPost(String path, Handler h) { return add(path, new Route("POST", false, h)); }

    private Router add(String path, Route r) {
        if (routes.putIfAbsent(path, r) != null) throw new IllegalStateException("Route doppelt: " + path);
        return this;
    }

    public Route find(String path) {
        return routes.get(path);
    }
}
