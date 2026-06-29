package me.theseems.fuchsia.auth.unrestricted;

import java.util.List;
import java.util.Map;
import me.theseems.fuchsia.spi.Decision;
import me.theseems.fuchsia.spi.FlinkOperation;
import me.theseems.fuchsia.spi.FuchsiaAuthorizer;
import me.theseems.fuchsia.spi.Principal;

/**
 * Grants unrestricted access to everything: every request allowed, as a single admin identity — no
 * token, no login. For trusted/single-tenant deployments or local dev where you
 * want the full Flink UI with zero auth friction. Drop the jar in lib/; being a non-fallback authorizer
 * it takes precedence over the bundled token default. NOT for multi-tenant / production use.
 */
public final class UnrestrictedAuthorizer implements FuchsiaAuthorizer {

    private static final Principal ADMIN = new Principal(
            "admin",
            "Administrator",
            List.of("admin"),
            Map.of("permissions", "view,logs,cancel,stop,savepoint,rescale,admin"),
            false);

    @Override
    public String name() {
        return "unrestricted";
    }

    @Override
    public Principal authenticate(Map<String, String> headers, String path) {
        return ADMIN;
    }

    @Override
    public Decision authorize(Principal principal, FlinkOperation operation) {
        return Decision.ALLOW;
    }
}
