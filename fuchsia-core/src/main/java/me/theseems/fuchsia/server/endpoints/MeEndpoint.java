package me.theseems.fuchsia.server.endpoints;

import me.theseems.fuchsia.server.Endpoint;
import me.theseems.fuchsia.server.HttpResult;
import me.theseems.fuchsia.server.IdentityDto;
import me.theseems.fuchsia.server.Json;
import me.theseems.fuchsia.server.Request;
import me.theseems.fuchsia.server.RequestContext;

/** GET /fuchsia/me — the authenticated caller's identity. */
public final class MeEndpoint implements Endpoint {

    @Override
    public boolean matches(Request request) {
        return request.path().equals("/fuchsia/me");
    }

    @Override
    public HttpResult handle(Request request, RequestContext context) {
        return Json.ok(IdentityDto.from(context.principal().get()));
    }
}
