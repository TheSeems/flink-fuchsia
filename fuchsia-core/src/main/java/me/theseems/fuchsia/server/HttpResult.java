package me.theseems.fuchsia.server;

import lombok.Value;
import lombok.experimental.Accessors;

/** A ready-to-write HTTP result, transport-agnostic. */
@Value
@Accessors(fluent = true)
public class HttpResult {

    int status;
    String contentType;
    byte[] body;
}
