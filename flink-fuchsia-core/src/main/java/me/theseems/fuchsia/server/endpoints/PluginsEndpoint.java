package me.theseems.fuchsia.server.endpoints;

import java.util.List;
import java.util.Map;
import me.theseems.fuchsia.api.http.Endpoint;
import me.theseems.fuchsia.api.http.HttpResult;
import me.theseems.fuchsia.api.http.Request;
import me.theseems.fuchsia.api.http.RequestContext;
import me.theseems.fuchsia.server.util.Json;
import me.theseems.fuchsia.server.PluginInfo;

/**
 * GET /fuchsia/plugins — `{ authorizer, plugins: [{id,name,ui}], modules: [url], styles: [url] }`:
 * the active authorizer name, server-plugin metadata, and the modules + stylesheets the SPA loads
 * at startup.
 */
public final class PluginsEndpoint implements Endpoint {

    private final String authorizer;
    private final List<PluginInfo> plugins;
    private final List<String> modules;
    private final List<String> styles;

    public PluginsEndpoint(String authorizer, List<PluginInfo> plugins, List<String> modules, List<String> styles) {
        this.authorizer = authorizer;
        this.plugins = List.copyOf(plugins);
        this.modules = List.copyOf(modules);
        this.styles = List.copyOf(styles);
    }

    @Override
    public boolean matches(Request request) {
        return request.path().equals("/fuchsia/plugins");
    }

    @Override
    public HttpResult handle(Request request, RequestContext context) {
        return Json.ok(Map.of("authorizer", authorizer, "plugins", plugins, "modules", modules, "styles", styles));
    }
}
