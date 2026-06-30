package me.theseems.fuchsia.server;

import java.util.function.Supplier;
import lombok.Value;
import lombok.experimental.Accessors;
import me.theseems.fuchsia.spi.Principal;

/**
 * Per-request, request-scoped data handed to every endpoint. New request-scoped values can be added
 * later without touching endpoint signatures. {@code principal} is a lazy supplier — endpoints that
 * don't need the caller's identity never trigger authentication.
 */
@Value
@Accessors(fluent = true)
public class RequestContext {

    Supplier<Principal> principal;
}
