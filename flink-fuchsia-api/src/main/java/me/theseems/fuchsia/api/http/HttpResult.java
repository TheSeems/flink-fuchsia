package me.theseems.fuchsia.api.http;

import java.util.Map;
import lombok.Value;
import lombok.experimental.Accessors;

/**
 * A transport-agnostic HTTP result. {@code headers} are extra response headers beyond
 * content-type/length, usually empty; use {@link #of} for that case.
 */
@Value
@Accessors(fluent = true)
public class HttpResult {

    int status;
    String contentType;
    byte[] body;
    Map<String, String> headers;

    public static HttpResult of(int status, String contentType, byte[] body) {
        return new HttpResult(status, contentType, body, Map.of());
    }
}
