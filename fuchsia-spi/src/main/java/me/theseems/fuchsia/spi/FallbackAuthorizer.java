package me.theseems.fuchsia.spi;

/**
 * Marker for a {@link FuchsiaAuthorizer} that should be used ONLY when no other (non-fallback)
 * authorizer is present — e.g. the bundled default token authorizer. When several authorizers are on
 * the classpath, Fuchsia prefers a non-fallback one; a fallback is the last resort before deny-all.
 * The marker is checked without instantiating the authorizer, so a fallback's constructor (which may
 * log a generated token) does not run when a real authorizer wins.
 */
public interface FallbackAuthorizer {
}
