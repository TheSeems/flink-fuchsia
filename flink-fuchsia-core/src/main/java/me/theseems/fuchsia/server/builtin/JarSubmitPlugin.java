package me.theseems.fuchsia.server.builtin;

import java.util.List;
import me.theseems.fuchsia.api.plugin.FuchsiaServerPlugin;

/**
 * Built-in "Submit Job" plugin: ships a runtime UI for uploading and running a jar. The work goes
 * through Flink's own gated {@code /jars} API, so there's no server code — just the served assets.
 * Bundled in the core jar (registered via ServiceLoader) so it's available out of the box.
 */
public final class JarSubmitPlugin implements FuchsiaServerPlugin {

    @Override
    public String id() {
        return "jar-submit";
    }

    @Override
    public String name() {
        return "Submit Job";
    }

    @Override
    public String assetRoot() {
        return "web-ext/jar-submit";
    }

    @Override
    public List<String> frontendModules() {
        return List.of("plugin.js");
    }

    @Override
    public List<String> frontendStyles() {
        return List.of("style.css");
    }
}
