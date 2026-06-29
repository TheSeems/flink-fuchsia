package me.theseems.fuchsia.spi;

import java.util.Map;

/**
 * The Fuchsia authorization SPI — the extension point that gives Flink the permission model it lacks.
 * Operators ship their own implementation (LDAP, OIDC/JWT, OPA) as a JAR in lib/, discovered via
 * ServiceLoader. Dependency-free (no Flink/Netty types) so implementer JARs depend only on this.
 * <p>
 * CONTRACT: {@link #authenticate} / {@link #authorize} run on Flink's Netty event loop — they MUST be
 * fast and non-blocking (validate locally, refresh remote state in the background). Fuchsia caches the
 * result per connection, so the cost is per credential-set, not per request.
 */
public interface FuchsiaAuthorizer {

    /** A short name shown in logs / the UI footer (e.g. "ldap", "demo"). */
    default String name() {
        return getClass().getSimpleName();
    }

    /**
     * Resolve the caller from request headers; return {@link Principal#ANONYMOUS} if none. Headers are
     * lower-cased and include {@code cookie} and {@code authorization} — so this is where custom auth
     * plugs in: validate a same-domain session cookie, a bearer token (e.g. one a frontend intranet
     * module derived from a cookie and sent on every request), or an SSO assertion, and map it to a
     * {@link Principal}. Gated requests are then forwarded to Flink's own REST API unchanged, so the
     * full Flink API stays available behind whatever auth you implement here.
     */
    Principal authenticate(Map<String, String> headers, String path);

    /** Allow or deny a single operation. */
    Decision authorize(Principal principal, FlinkOperation operation);
}
