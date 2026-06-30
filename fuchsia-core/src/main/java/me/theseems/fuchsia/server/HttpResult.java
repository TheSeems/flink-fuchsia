package me.theseems.fuchsia.server;

import java.util.Map;
import lombok.Value;
import lombok.experimental.Accessors;

/**
 * A ready-to-write HTTP result, transport-agnostic. {@code headers} are extra response headers beyond
 * content-type/length — e.g. a proxied upstream's {@code Set-Cookie} / {@code Cache-Control} — and are
 * usually empty; use {@link #of} for that common case.
 */
@Value
@Accessors(fluent = true)
public class HttpResult {

    int status;
    String contentType;
    byte[] body;
    Map<String, String> headers;

    /** Result with no extra headers — the common case. */
    public static HttpResult of(int status, String contentType, byte[] body) {
        return new HttpResult(status, contentType, body, Map.of());
    }
}
