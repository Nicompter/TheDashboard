package de.nicompter.theDashboard.http;

/**
 * Fehler, der als JSON {"error": code, "message": text} an den Client geht.
 * Der Code ist stabil und wird im Frontend übersetzt.
 */
public final class HttpError extends Exception {
    private final int status;
    private final String code;
    private final Integer retryAfterSeconds;

    public HttpError(int status, String code, String message) {
        this(status, code, message, null);
    }

    public HttpError(int status, String code, String message, Integer retryAfterSeconds) {
        super(message, null, false, false);
        this.status = status;
        this.code = code;
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public int status() { return status; }
    public String code() { return code; }
    public Integer retryAfterSeconds() { return retryAfterSeconds; }

    public static HttpError badRequest(String msg) { return new HttpError(400, "bad_request", msg); }
    public static HttpError notFound(String code, String msg) { return new HttpError(404, code, msg); }
}
