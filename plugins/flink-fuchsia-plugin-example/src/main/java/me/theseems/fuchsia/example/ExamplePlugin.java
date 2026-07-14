package me.theseems.fuchsia.example;

import java.util.List;
import me.theseems.fuchsia.api.plugin.FuchsiaServerPlugin;

/**
 * Reference runtime plugin: declares an id, asset dir, and frontend module. The host serves the assets
 * under /fuchsia/ext/example/ and advertises the module; the SPA imports it at startup. No SPA rebuild.
 */
public final class ExamplePlugin implements FuchsiaServerPlugin {

    @Override
    public String id() {
        return "example";
    }

    @Override
    public String name() {
        return "Example";
    }

    @Override
    public String assetRoot() {
        return "web-ext/example";
    }

    @Override
    public List<String> frontendModules() {
        return List.of("plugin.js");
    }
}
