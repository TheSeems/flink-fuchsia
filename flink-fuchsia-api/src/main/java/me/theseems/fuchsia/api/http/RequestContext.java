package me.theseems.fuchsia.api.http;

import java.util.function.Supplier;
import lombok.Value;
import lombok.experimental.Accessors;
import me.theseems.fuchsia.api.security.Principal;

/**
 * Request-scoped data handed to every endpoint. {@code principal} is a lazy supplier, so endpoints
 * that don't need the caller's identity never trigger authentication.
 */
@Value
@Accessors(fluent = true)
public class RequestContext {

    Supplier<Principal> principal;
}
