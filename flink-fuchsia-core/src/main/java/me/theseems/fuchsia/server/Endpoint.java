package me.theseems.fuchsia.server;

/**
 * One Fuchsia HTTP endpoint: declares what it matches and handles the request. Implement this and
 * register it in the composition root ({@code FuchsiaComponents}).
 */
public interface Endpoint {

    /** Does this endpoint own the request? */
    boolean matches(Request request);

    /** Called only when {@link #matches} returned true. */
    HttpResult handle(Request request, RequestContext context);
}
