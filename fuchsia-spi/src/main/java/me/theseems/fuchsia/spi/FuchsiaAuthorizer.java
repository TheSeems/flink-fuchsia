package me.theseems.fuchsia.spi;

import java.util.Map;

/**
 * The Fuchsia authorization SPI — the permission model Flink lacks. Ship an implementation (LDAP,
 * OIDC/JWT, OPA) as a JAR in lib/; it's discovered via ServiceLoader. Dependency-free, so implementer
 * JARs depend only on this.
 * <p>
 * CONTRACT: {@link #authenticate} and {@link #authorize} run on Flink's Netty event loop, so they MUST
 * be fast and non-blocking (validate locally, refresh remote state in the background). Results are
 * cached per connection — the cost is per credential-set, not per request.
 */
public interface FuchsiaAuthorizer {

    /** A short name shown in logs / the UI footer (e.g. "ldap", "demo"). */
    default String name() {
        return getClass().getSimpleName();
    }

    /**
     * Resolve the caller from request headers; return {@link Principal#ANONYMOUS} if none. Headers are
     * lower-cased and include {@code cookie} and {@code authorization} — validate a session cookie,
     * bearer token, or SSO assertion and map it to a {@link Principal}. This is the seam where custom
     * auth plugs in.
     */
    Principal authenticate(Map<String, String> headers, String path);

    /** Allow or deny a single operation. */
    Decision authorize(Principal principal, FlinkOperation operation);
}
