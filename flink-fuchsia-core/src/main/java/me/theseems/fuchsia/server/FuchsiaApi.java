package me.theseems.fuchsia.server;

import java.util.List;
import java.util.function.Supplier;
import me.theseems.fuchsia.api.http.Endpoint;
import me.theseems.fuchsia.api.http.HttpResult;
import me.theseems.fuchsia.api.security.Principal;
import me.theseems.fuchsia.api.http.Request;
import me.theseems.fuchsia.api.http.RequestContext;

/** Dispatches a Fuchsia-owned request to the first matching {@link Endpoint}. */
public final class FuchsiaApi {

    private final List<Endpoint> endpoints;

    public FuchsiaApi(List<Endpoint> endpoints) {
        this.endpoints = List.copyOf(endpoints);
    }

    /** The response for a Fuchsia-owned request, or {@code null} if no endpoint matches (caller forwards). */
    public HttpResult serve(Request request, Supplier<Principal> principal) {
        RequestContext context = new RequestContext(principal);
        for (Endpoint endpoint : endpoints) {
            if (endpoint.matches(request)) {
                return endpoint.handle(request, context);
            }
        }
        return null;
    }
}
