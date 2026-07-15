package me.theseems.fuchsia.api.plugin;

import me.theseems.fuchsia.api.http.Endpoint;

import java.util.List;

/**
 * Server-side extension point: a JAR in lib/, discovered via ServiceLoader (register in
 * {@code META-INF/services/me.theseems.fuchsia.api.plugin.FuchsiaServerPlugin}). Gets a URL namespace at
 * {@code /fuchsia/ext/<id>/}; serve assets via {@link #assetRoot()}, import modules via
 * {@link #frontendModules()}, add dynamic behaviour via {@link #endpoints}.
 */
public interface FuchsiaServerPlugin {

    String EXT_PREFIX = "/fuchsia/ext/";

    /** Stable id; the URL namespace is {@code /fuchsia/ext/<id>/}. Keep it unique and path-safe. */
    String id();

    /** Display name (logs/UI). Defaults to the class name. */
    default String name() {
        return getClass().getSimpleName();
    }

    /**
     * A classpath directory whose files the host serves under {@code /fuchsia/ext/<id>/}. e.g. return
     * {@code "web-ext/example"} and ship {@code web-ext/example/plugin.js}. {@code null} for none.
     */
    default String assetRoot() {
        return null;
    }

    /**
     * ES modules the SPA imports at startup. Paths resolve under this plugin's namespace unless
     * absolute — {@code "plugin.js"} becomes {@code /fuchsia/ext/<id>/plugin.js}.
     */
    default List<String> frontendModules() {
        return List.of();
    }

    /**
     * Stylesheets the SPA links at startup, before any plugin module runs (so views never render
     * unstyled). Same path resolution as {@link #frontendModules()}. Loaded into the host document —
     * scope selectors under a plugin-specific class to avoid collisions.
     */
    default List<String> frontendStyles() {
        return List.of();
    }

    /** Dynamic endpoints (beyond static assets), e.g. a {@code /login} that issues a token. */
    default List<Endpoint> endpoints(PluginContext context) {
        return List.of();
    }
}
