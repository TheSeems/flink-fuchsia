package me.theseems.fuchsia.auth.unrestricted;

import java.util.List;
import java.util.Map;
import me.theseems.fuchsia.api.security.Decision;
import me.theseems.fuchsia.api.operation.FlinkOperation;
import me.theseems.fuchsia.api.security.FuchsiaAuthorizer;
import me.theseems.fuchsia.api.security.Principal;

/**
 * Allows every request as a single admin identity — no token, no login. For trusted/single-tenant or
 * dev use. Being non-fallback, it takes precedence over the bundled token default. NOT for production.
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
