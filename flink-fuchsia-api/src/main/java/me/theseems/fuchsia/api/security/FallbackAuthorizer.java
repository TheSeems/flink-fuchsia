package me.theseems.fuchsia.api.security;

/**
 * Marks a {@link FuchsiaAuthorizer} used only when no non-fallback authorizer exists (last resort
 * before deny-all). Checked without instantiating, so the fallback's constructor never runs when a
 * real authorizer wins.
 */
public interface FallbackAuthorizer {
}
