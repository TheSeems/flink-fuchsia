package me.theseems.fuchsia.server.endpoints;

import java.util.List;
import java.util.Map;
import me.theseems.fuchsia.server.Endpoint;
import me.theseems.fuchsia.server.HttpResult;
import me.theseems.fuchsia.server.Json;
import me.theseems.fuchsia.server.PluginInfo;
import me.theseems.fuchsia.server.Request;
import me.theseems.fuchsia.server.RequestContext;

/**
 * GET /fuchsia/plugins — `{ authorizer, plugins: [{id,name,ui}], modules: [url] }`. `authorizer` is the
 * active backend {@code FuchsiaAuthorizer} name; `modules` is what the SPA imports at startup;
 * `plugins` is server-plugin metadata for the in-app Plugins page.
 */
public final class PluginsEndpoint implements Endpoint {

    private final String authorizer;
    private final List<PluginInfo> plugins;
    private final List<String> modules;

    public PluginsEndpoint(String authorizer, List<PluginInfo> plugins, List<String> modules) {
        this.authorizer = authorizer;
        this.plugins = List.copyOf(plugins);
        this.modules = List.copyOf(modules);
    }

    @Override
    public boolean matches(Request request) {
        return request.path().equals("/fuchsia/plugins");
    }

    @Override
    public HttpResult handle(Request request, RequestContext context) {
        return Json.ok(Map.of("authorizer", authorizer, "plugins", plugins, "modules", modules));
    }
}
