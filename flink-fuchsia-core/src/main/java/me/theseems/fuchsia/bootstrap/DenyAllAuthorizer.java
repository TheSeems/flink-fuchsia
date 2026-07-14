package me.theseems.fuchsia.bootstrap;

import java.util.Map;
import me.theseems.fuchsia.api.security.Decision;
import me.theseems.fuchsia.api.operation.FlinkOperation;
import me.theseems.fuchsia.api.security.FuchsiaAuthorizer;
import me.theseems.fuchsia.api.security.Principal;

/** Fail-closed last resort when no {@link FuchsiaAuthorizer} is on the classpath: denies everything. */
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
