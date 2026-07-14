package me.theseems.fuchsia.api.security;

import me.theseems.fuchsia.api.operation.FlinkOperation;

import java.util.Map;

/**
 * The Fuchsia authorization SPI. Ship an implementation as a JAR in lib/; discovered via ServiceLoader.
 * <p>
 * CONTRACT: both methods run on Flink's Netty event loop, so they MUST be fast and non-blocking.
 * Results are cached per connection.
 */
public interface FuchsiaAuthorizer {

    /** A short name shown in logs / the UI footer (e.g. "ldap", "demo"). */
    default String name() {
        return getClass().getSimpleName();
    }

    /**
     * Resolve the caller from request headers (lower-cased, include {@code cookie}/{@code authorization});
     * return {@link Principal#ANONYMOUS} if none.
     */
    Principal authenticate(Map<String, String> headers, String path);

    /** Allow or deny a single operation. */
    Decision authorize(Principal principal, FlinkOperation operation);
}
