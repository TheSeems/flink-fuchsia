package me.theseems.fuchsia.server;

import java.util.List;

/**
 * Server-side extension point: a plugin shipped as a JAR in lib/, discovered via ServiceLoader
 * (register in {@code META-INF/services/me.theseems.fuchsia.server.FuchsiaServerPlugin}) — the same
 * drop-in model as {@link me.theseems.fuchsia.spi.FuchsiaAuthorizer}.
 *
 * A plugin gets a URL namespace at <b>{@code /fuchsia/ext/<id>/}</b> (mirrors Jenkins'
 * {@code /plugin/<name>/} and Grafana's {@code /public/plugins/<id>/}). Bundle your frontend under a
 * classpath dir and point {@link #assetRoot()} at it — the host serves the files; you don't write a
 * handler. List the ES modules the SPA should import via {@link #frontendModules()} (each registers
 * itself through {@code window.Fuchsia}). For dynamic server behaviour, add {@link #endpoints}.
 */
public interface FuchsiaServerPlugin {

    /** URL namespace under which this plugin's assets are served: {@code /fuchsia/ext/<EXT_PREFIX>}. */
    String EXT_PREFIX = "/fuchsia/ext/";

    /** Stable id; the URL namespace is {@code /fuchsia/ext/<id>/}. Keep it unique and path-safe. */
    String id();

    /** Display name (logs/UI). Defaults to the class name. */
    default String name() {
        return getClass().getSimpleName();
    }

    /**
     * A classpath directory whose files the host serves under {@code /fuchsia/ext/<id>/} (content-type
     * by extension, path-traversal safe). e.g. return {@code "web-ext/example"} and ship
     * {@code web-ext/example/plugin.js} in the jar. Return {@code null} for no static assets.
     */
    default String assetRoot() {
        return null;
    }

    /**
     * ES modules the SPA imports at startup (advertised in {@code /fuchsia/plugins}). Paths are
     * resolved under this plugin's namespace unless absolute — e.g. {@code "plugin.js"} becomes
     * {@code /fuchsia/ext/<id>/plugin.js}. Each module self-registers via {@code window.Fuchsia}.
     */
    default List<String> frontendModules() {
        return List.of();
    }

    /** Dynamic endpoints (beyond static assets), e.g. a {@code /login} that issues a token. */
    default List<Endpoint> endpoints(PluginContext context) {
        return List.of();
    }
}
