package me.theseems.fuchsia.example;

import java.util.List;
import me.theseems.fuchsia.server.FuchsiaServerPlugin;

/**
 * Reference runtime plugin. Declares an id, a classpath asset dir, and one frontend module — the host
 * serves the assets under /fuchsia/ext/example/ and advertises the module in the manifest. The SPA
 * imports it at startup and it registers a UI view via {@code window.Fuchsia}. No handler code, no
 * SPA rebuild — drop the jar in lib/.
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
