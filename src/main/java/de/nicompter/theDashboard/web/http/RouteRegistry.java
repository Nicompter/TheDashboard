package de.nicompter.theDashboard.web.http;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public final class RouteRegistry {
    private final Map<String, RouteHandler> routes = new HashMap<>();

    public void put(String path, RouteHandler handler) {
        routes.put(path, handler);
    }

    public RouteHandler get(String path) {
        return routes.get(path);
    }

    public Map<String, RouteHandler> snapshot() {
        return Collections.unmodifiableMap(new HashMap<>(routes));
    }
}
