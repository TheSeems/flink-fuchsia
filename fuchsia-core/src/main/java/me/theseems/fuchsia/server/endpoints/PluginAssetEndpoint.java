package me.theseems.fuchsia.server.endpoints;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import me.theseems.fuchsia.server.Endpoint;
import me.theseems.fuchsia.server.FuchsiaServerPlugin;
import me.theseems.fuchsia.server.HttpResult;
import me.theseems.fuchsia.server.Request;
import me.theseems.fuchsia.server.RequestContext;
import me.theseems.fuchsia.server.StaticFiles;

/**
 * Serves one plugin's bundled static assets under {@code /fuchsia/ext/<id>/}, mapping the URL sub-path
 * to a classpath resource under the plugin's {@code assetRoot}. Reads through the plugin's own
 * classloader, so each plugin's resources are isolated. Content-type by extension; path-traversal safe.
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
        return body == null ? notFound() : new HttpResult(200, StaticFiles.contentType(sub), body);
    }

    private byte[] read(String resource) {
        try (InputStream in = loader.getResourceAsStream(resource)) {
            return in == null ? null : in.readAllBytes();
        } catch (IOException e) {
            return null;
        }
    }

    private static HttpResult notFound() {
        return new HttpResult(404, "text/plain", "not found".getBytes(StandardCharsets.UTF_8));
    }
}
