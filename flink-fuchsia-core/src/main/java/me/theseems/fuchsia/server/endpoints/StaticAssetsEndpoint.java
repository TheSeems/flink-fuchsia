package me.theseems.fuchsia.server.endpoints;

import me.theseems.fuchsia.server.Endpoint;
import me.theseems.fuchsia.server.HttpResult;
import me.theseems.fuchsia.server.Request;
import me.theseems.fuchsia.server.RequestContext;
import me.theseems.fuchsia.server.StaticFiles;

/** Serves the bundled SPA (index.html, /assets/*, favicon) with SPA fallback. */
public final class StaticAssetsEndpoint implements Endpoint {

    @Override
    public boolean matches(Request request) {
        return StaticFiles.owns(request.path());
    }

    @Override
    public HttpResult handle(Request request, RequestContext context) {
        return StaticFiles.serve(request.path());
    }
}
