package me.theseems.fuchsia.server;

import lombok.Value;
import lombok.experimental.Accessors;

/** An incoming request reduced to what routing needs. */
@Value
@Accessors(fluent = true)
public class Request {

    String method;
    String path;
}
