package me.theseems.fuchsia.server;

import lombok.Value;
import lombok.experimental.Accessors;
import me.theseems.fuchsia.spi.FuchsiaAuthorizer;
import org.apache.flink.configuration.Configuration;

/**
 * Shared services handed to a {@link FuchsiaServerPlugin} so its endpoints can be wired with real
 * dependencies. A plugin endpoint is served on the Fuchsia surface (before the Flink-path gate), so
 * if it needs authorization it should consult {@link #authorizer()} with the request's principal.
 */
@Value
@Accessors(fluent = true)
public class PluginContext {

    FuchsiaAuthorizer authorizer;
    ClusterInfoDto cluster;
    Configuration configuration;
}
