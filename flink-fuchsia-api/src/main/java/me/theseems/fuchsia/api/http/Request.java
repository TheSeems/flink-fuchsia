package me.theseems.fuchsia.api.http;

import java.util.Map;
import lombok.Value;
import lombok.experimental.Accessors;

/** An incoming request reduced to what routing needs. */
@Value
@Accessors(fluent = true)
public class Request {

    String method;
    String path;
    /** Raw query string without the leading {@code ?}, or {@code null} when there is none. */
    String query;
    /** Headers, keys lower-cased. Never null. */
    Map<String, String> headers;
    /** Body bytes. Never null (zero-length when there is no body). */
    byte[] body;
}
