package me.theseems.fuchsia.bootstrap;

import java.util.Map;
import me.theseems.fuchsia.spi.Decision;
import me.theseems.fuchsia.spi.FlinkOperation;
import me.theseems.fuchsia.spi.FuchsiaAuthorizer;
import me.theseems.fuchsia.spi.Principal;

/**
 * Fail-closed last resort, used only if NO {@link FuchsiaAuthorizer} is on the classpath at all (e.g.
 * the bundled default-auth module was stripped and nothing replaced it). Denies every gated request.
 */
final class DenyAllAuthorizer implements FuchsiaAuthorizer {

    @Override
    public String name() {
        return "deny-all";
    }

    @Override
    public Principal authenticate(Map<String, String> headers, String path) {
        return Principal.ANONYMOUS;
    }

    @Override
    public Decision authorize(Principal principal, FlinkOperation operation) {
        return Decision.deny("no authorizer configured");
    }
}
