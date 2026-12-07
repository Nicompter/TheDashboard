package de.nicompter.theDashboard.http;

import org.json.JSONObject;

import java.nio.charset.StandardCharsets;

public record Response(int status, String contentType, byte[] body, boolean cacheable) {

    public static Response json(Object jsonValue) {
        return new Response(200, "application/json; charset=utf-8",
                String.valueOf(jsonValue).getBytes(StandardCharsets.UTF_8), false);
    }

    public static Response ok() {
        return json(new JSONObject().put("ok", true));
    }

    public static Response error(HttpError e) {
        JSONObject o = new JSONObject().put("error", e.code()).put("message", e.getMessage());
        if (e.retryAfterSeconds() != null) o.put("retryAfter", e.retryAfterSeconds());
        return new Response(e.status(), "application/json; charset=utf-8",
                o.toString().getBytes(StandardCharsets.UTF_8), false);
    }

    public static Response asset(String contentType, byte[] data) {
        return new Response(200, contentType, data, true);
    }
}
