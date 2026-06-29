package me.theseems.fuchsia.server;

import java.util.List;
import java.util.function.Supplier;
import me.theseems.fuchsia.spi.Principal;

/**
 * Dispatches a Fuchsia-owned request to the first matching {@link Endpoint}. Just the registry plus
 * match-picking; no Netty coupling.
 */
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
