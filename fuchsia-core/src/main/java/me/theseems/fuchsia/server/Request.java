package me.theseems.fuchsia.server;

import java.util.Map;
import lombok.Value;
import lombok.experimental.Accessors;

/**
 * An incoming request reduced to what routing needs. Most endpoints read only
 * {@link #method()}/{@link #path()}; the rest let a proxying endpoint forward upstream verbatim.
 */
@Value
@Accessors(fluent = true)
public class Request {

    String method;
    String path;
    /** Raw query string without the leading {@code ?}, or {@code null} when there is none. */
    String query;
    /** Request headers, keys lower-cased. Never null (empty when there are none). */
    Map<String, String> headers;
    /** Request body bytes. Never null (zero-length when there is no body). */
    byte[] body;
}
