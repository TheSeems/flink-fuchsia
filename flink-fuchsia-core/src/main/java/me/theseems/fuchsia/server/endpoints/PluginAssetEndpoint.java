package me.theseems.fuchsia.server.endpoints;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import me.theseems.fuchsia.api.http.Endpoint;
import me.theseems.fuchsia.api.plugin.FuchsiaServerPlugin;
import me.theseems.fuchsia.api.http.HttpResult;
import me.theseems.fuchsia.api.http.Request;
import me.theseems.fuchsia.api.http.RequestContext;
import me.theseems.fuchsia.server.util.StaticFiles;

/**
 * Serves one plugin's static assets under {@code /fuchsia/ext/<id>/}, mapping the sub-path to a
 * resource under {@code assetRoot}. Reads through the plugin's own classloader for isolation.
 */
public final class PluginAssetEndpoint implements Endpoint {

    private final String prefix;
    private final String root;
    private final ClassLoader loader;

    public PluginAssetEndpoint(String id, String assetRoot, ClassLoader loader) {
        this.prefix = FuchsiaServerPlugin.EXT_PREFIX + id + "/";
        this.root = assetRoot.endsWith("/") ? assetRoot.substring(0, assetRoot.length() - 1) : assetRoot;
        this.loader = loader;
    }


    @Override
    public boolean matches(Request request) {
        return request.path().startsWith(prefix);
    }

    @Override
    public HttpResult handle(Request request, RequestContext context) {
        String sub = request.path().substring(prefix.length());
        if (sub.isEmpty() || sub.contains("..")) {
            return notFound();
        }
        byte[] body = read(root + "/" + sub);
        return body == null ? notFound() : HttpResult.of(200, StaticFiles.contentType(sub), body);
    }

    private byte[] read(String resource) {
        try (InputStream in = loader.getResourceAsStream(resource)) {
            return in == null ? null : in.readAllBytes();
        } catch (IOException e) {
            return null;
        }
    }

    private static HttpResult notFound() {
        return HttpResult.of(404, "text/plain", "not found".getBytes(StandardCharsets.UTF_8));
    }
}
