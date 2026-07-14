package me.theseems.fuchsia.api.plugin;

import lombok.Value;
import lombok.experimental.Accessors;
import me.theseems.fuchsia.api.ClusterInfo;
import me.theseems.fuchsia.api.security.FuchsiaAuthorizer;
import org.apache.flink.configuration.Configuration;

/**
 * Shared services handed to a {@link FuchsiaServerPlugin}. Plugin endpoints run before the Flink-path
 * gate, so one needing authorization must consult {@link #authorizer()} with the request's principal.
 */
@Value
@Accessors(fluent = true)
public class PluginContext {

    FuchsiaAuthorizer authorizer;
    ClusterInfo cluster;
    Configuration configuration;
}
