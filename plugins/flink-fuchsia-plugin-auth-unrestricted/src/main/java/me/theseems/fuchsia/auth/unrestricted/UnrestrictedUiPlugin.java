package me.theseems.fuchsia.auth.unrestricted;

import java.util.List;
import me.theseems.fuchsia.api.plugin.FuchsiaServerPlugin;

/**
 * UI companion to {@link UnrestrictedAuthorizer}: ships a module that replaces the SPA's account chip
 * with an "Unrestricted access" badge — there is no per-user identity, and the default token prompt
 * would be misleading (the server ignores credentials entirely).
 */
public final class UnrestrictedUiPlugin implements FuchsiaServerPlugin {

    @Override
    public String id() {
        return "auth-unrestricted";
    }

    @Override
    public String name() {
        return "Unrestricted Auth";
    }

    @Override
    public String assetRoot() {
        return "web-ext/auth-unrestricted";
    }

    @Override
    public List<String> frontendModules() {
        return List.of("plugin.js");
    }
}
