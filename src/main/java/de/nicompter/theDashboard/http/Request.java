package de.nicompter.theDashboard.http;

import de.nicompter.theDashboard.auth.AuthManager;
import org.json.JSONException;
import org.json.JSONObject;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** Eingehende Anfrage, bereits ausgelesen (Body mit Größenlimit). */
public final class Request {
    private final String method;
    private final String path;
    private final String rawQuery;
    private final String body;
    private final String clientIp;
    private final String authorization;
    private AuthManager.Session session;
    private JSONObject json;

    public Request(String method, String path, String rawQuery, String body, String clientIp, String authorization) {
        this.method = method;
        this.path = path;
        this.rawQuery = rawQuery;
        this.body = body == null ? "" : body;
        this.clientIp = clientIp;
        this.authorization = authorization;
    }

    public String method() { return method; }
    public String path() { return path; }
    public String clientIp() { return clientIp; }
    public String authorization() { return authorization; }
    public AuthManager.Session session() { return session; }
    void setSession(AuthManager.Session s) { this.session = s; }

    public Map<String, String> query() {
        Map<String, String> m = new HashMap<>();
        if (rawQuery == null || rawQuery.isEmpty()) return m;
        for (String part : rawQuery.split("&")) {
            String[] kv = part.split("=", 2);
            String k = URLDecoder.decode(kv[0], StandardCharsets.UTF_8);
            String v = kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "";
            m.putIfAbsent(k, v);
        }
        return m;
    }

    /** Body als JSON-Objekt; leerer Body ergibt ein leeres Objekt. */
    public JSONObject json() throws HttpError {
        if (json != null) return json;
        String b = body.trim();
        if (b.isEmpty()) return json = new JSONObject();
        try {
            return json = new JSONObject(b);
        } catch (JSONException e) {
            throw HttpError.badRequest("Body ist kein gültiges JSON");
        }
    }

    public String requireString(String key) throws HttpError {
        String v = json().optString(key, "").trim();
        if (v.isEmpty()) throw HttpError.badRequest("Feld fehlt: " + key);
        return v;
    }

    public String optString(String key) throws HttpError {
        Object v = json().opt(key);
        return v == null || v == JSONObject.NULL ? null : String.valueOf(v).trim();
    }
}
