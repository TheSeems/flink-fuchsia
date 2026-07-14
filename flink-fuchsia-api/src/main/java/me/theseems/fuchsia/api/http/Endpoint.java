package me.theseems.fuchsia.api.http;

import me.theseems.fuchsia.api.plugin.FuchsiaServerPlugin;

/**
 * One Fuchsia HTTP endpoint: declares what it matches and handles the request. The host wires
 * built-ins in its composition root; plugins contribute theirs via
 * {@link FuchsiaServerPlugin#endpoints}.
 */
public interface Endpoint {

    /** Does this endpoint own the request? */
    boolean matches(Request request);

    /** Called only when {@link #matches} returned true. */
    HttpResult handle(Request request, RequestContext context);
}
