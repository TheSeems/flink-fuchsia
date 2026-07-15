package me.theseems.fuchsia.server;

import java.net.InetAddress;
import java.util.*;

import me.theseems.fuchsia.server.endpoints.ClusterEndpoint;
import me.theseems.fuchsia.server.endpoints.MeEndpoint;
import me.theseems.fuchsia.server.endpoints.PluginAssetEndpoint;
import me.theseems.fuchsia.server.endpoints.PluginsEndpoint;
import me.theseems.fuchsia.server.endpoints.StaticAssetsEndpoint;
import me.theseems.fuchsia.api.ClusterInfo;
import me.theseems.fuchsia.api.http.Endpoint;
import me.theseems.fuchsia.api.security.FuchsiaAuthorizer;
import me.theseems.fuchsia.api.plugin.FuchsiaServerPlugin;
import me.theseems.fuchsia.api.plugin.PluginContext;
import org.apache.flink.configuration.Configuration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Composition root: wires the object graph once per JobManager; singletons shared across connections.
 */
public final class FuchsiaComponents {

    private static final Logger LOG = LoggerFactory.getLogger(FuchsiaComponents.class);

    private final FuchsiaAuthorizer authorizer;
    private final FuchsiaApi api;
    private final AccessGate gate;

    private FuchsiaComponents(FuchsiaAuthorizer authorizer, FuchsiaApi api, AccessGate gate) {
        this.authorizer = authorizer;
        this.api = api;
        this.gate = gate;
    }

    public FuchsiaAuthorizer authorizer() {
        return authorizer;
    }

    public FuchsiaApi api() {
        return api;
    }

    public AccessGate gate() {
        return gate;
    }

    public static FuchsiaComponents create(Configuration configuration, FuchsiaAuthorizer authorizer) {
        ClusterInfo clusterInfo = resolveClusterInfo(configuration);
        LeaderTracker leaderTracker = LeaderTracker.getInstance(configuration, clusterInfo.restEndpoint());

        // Built-ins plus FuchsiaServerPlugin contributions. First match wins, so static assets stay last.
        List<Endpoint> endpoints = new ArrayList<>();
        endpoints.add(new MeEndpoint());
        endpoints.add(new ClusterEndpoint(clusterInfo, leaderTracker));

        PluginContext pluginContext = new PluginContext(authorizer, clusterInfo, configuration);
        List<String> frontendModules = new ArrayList<>();
        List<String> frontendStyles = new ArrayList<>();
        List<PluginInfo> pluginInfos = new ArrayList<>();

        ServiceLoader<FuchsiaServerPlugin> serverPlugins = ServiceLoader.load(
            FuchsiaServerPlugin.class,
            FuchsiaComponents.class.getClassLoader());

        for (FuchsiaServerPlugin plugin : serverPlugins) {
            String base = FuchsiaServerPlugin.EXT_PREFIX + plugin.id() + "/";

            String assetRoot = plugin.assetRoot();
            if (assetRoot != null && !assetRoot.isBlank()) {
                endpoints.add(new PluginAssetEndpoint(plugin.id(), assetRoot, plugin.getClass().getClassLoader()));
            }
            endpoints.addAll(plugin.endpoints(pluginContext));

            plugin.frontendModules().stream()
                .map(module -> module.startsWith("/") ? module : base + module)
                .forEach(frontendModules::add);
            plugin.frontendStyles().stream()
                .map(style -> style.startsWith("/") ? style : base + style)
                .forEach(frontendStyles::add);

            pluginInfos.add(new PluginInfo(
                plugin.id(),
                plugin.name(),
                !plugin.frontendModules().isEmpty()
            ));

            LOG.info("Plugin: {} [{}]{} ui-modules={} styles={}", plugin.name(), plugin.id(),
                assetRoot != null ? " assets=" + assetRoot : "", plugin.frontendModules().size(),
                plugin.frontendStyles().size());
        }

        endpoints.add(new PluginsEndpoint(authorizer.name(), pluginInfos, frontendModules, frontendStyles));
        endpoints.add(new StaticAssetsEndpoint());

        return new FuchsiaComponents(authorizer, new FuchsiaApi(endpoints), new AccessGate(authorizer));
    }

    private static ClusterInfo resolveClusterInfo(Configuration configuration) {
        Map<String, String> cfg = configuration.toMap();

        String hostname;
        try {
            hostname = InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            hostname = "unknown";
        }

        String host = pickFirstPresent(cfg, "jobmanager.rpc.address");
        if (host == null) {
            host = hostname;
        }

        String rpcPort = Objects.requireNonNullElse(pickFirstPresent(cfg, "jobmanager.rpc.port"), "6123");
        String restHost = pickFirstPresent(cfg, "rest.address", "rest.bind-address");
        if (restHost == null) {
            restHost = host;
        }

        String restPort = Objects.requireNonNullElse(
            pickFirstPresent(cfg, "rest.port"),
            "8081");
        String haRaw = Objects.requireNonNullElse(
            pickFirstPresent(cfg, "high-availability.type", "high-availability"),
            "NONE");

        String ha = haRaw.equalsIgnoreCase("NONE")
            ? "none (standalone)"
            : haRaw;

        return new ClusterInfo(
            host,
            hostname,
            host + ":" + rpcPort,
            restHost + ":" + restPort,
            host + ":" + rpcPort,
            true,
            ha);
    }

    private static String pickFirstPresent(Map<String, String> cfg, String... keys) {
        for (String k : keys) {
            String v = cfg.get(k);
            if (v != null && !v.isBlank()) {
                return v;
            }
        }
        return null;
    }
}
