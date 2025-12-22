package de.nicompter.theDashboard.web.http;

import fi.iki.elonen.NanoHTTPD.IHTTPSession;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class RequestUtils {
    private RequestUtils() {}

    public static String readBody(IHTTPSession session) {
        Map<String, String> files = new HashMap<>();
        try { session.parseBody(files); } catch (Exception ignored) {}
        return files.getOrDefault("postData", "");
    }

    public static String extractField(String body, IHTTPSession session, String key) {
        try {
            if (body != null && !body.isEmpty()) {
                try {
                    JSONObject json = new JSONObject(body);
                    if (json.has(key)) return json.optString(key, null);
                } catch (Exception ignored) {}
                if (body.contains("=")) {
                    String[] parts = body.split("&"); // auch wenn kein '&' vorhanden ist, liefert split ein einzelnes Element
                    for (String p : parts) {
                        String[] kv = p.split("=", 2);
                        if (kv.length == 2 && kv[0].equals(key)) {
                            return java.net.URLDecoder.decode(kv[1], StandardCharsets.UTF_8);
                        }
                    }
                }
            }
        } catch (Exception ignored) { }
        try {
            Map<String, List<String>> params = session.getParameters();
            if (params != null) {
                List<String> vals = params.get(key);
                if (vals != null && !vals.isEmpty()) return vals.getFirst();
            }
        } catch (Exception ignored) { }
        return null;
    }
}
