package me.theseems.fuchsia.server;

/**
 * One Fuchsia HTTP endpoint, Spring-controller style: each lives in its own class, declares what it
 * matches, and handles the request. To add an endpoint, implement this and register it in the
 * composition root ({@code FuchsiaComponents}). Return value is the response; a non-matching request
 * is never passed to {@link #handle}.
 */
public interface Endpoint {

    /** Does this endpoint own the request? */
    boolean matches(Request request);

    /** Produce the response. Called only when {@link #matches} returned true. */
    HttpResult handle(Request request, RequestContext context);
}
