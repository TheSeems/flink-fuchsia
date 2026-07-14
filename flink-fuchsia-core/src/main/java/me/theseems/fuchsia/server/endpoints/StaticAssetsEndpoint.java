package me.theseems.fuchsia.server.endpoints;

import me.theseems.fuchsia.api.http.Endpoint;
import me.theseems.fuchsia.api.http.HttpResult;
import me.theseems.fuchsia.api.http.Request;
import me.theseems.fuchsia.api.http.RequestContext;
import me.theseems.fuchsia.server.util.StaticFiles;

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
