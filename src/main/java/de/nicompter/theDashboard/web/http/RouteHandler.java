package de.nicompter.theDashboard.web.http;

import fi.iki.elonen.NanoHTTPD.IHTTPSession;
import fi.iki.elonen.NanoHTTPD.Response;

public interface RouteHandler {
    HandlerResult handle(IHTTPSession session) throws Exception;

    record HandlerResult(Response.Status status, String mimeType, String body) {
        public static HandlerResult ok(String mime, String body) {
                return new HandlerResult(Response.Status.OK, mime, body);
            }
        }
}
