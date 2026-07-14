package me.theseems.fuchsia.server.endpoints;

import me.theseems.fuchsia.api.http.Endpoint;
import me.theseems.fuchsia.api.http.HttpResult;
import me.theseems.fuchsia.api.http.Request;
import me.theseems.fuchsia.api.http.RequestContext;
import me.theseems.fuchsia.server.dto.IdentityDto;
import me.theseems.fuchsia.server.util.Json;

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
