package me.theseems.fuchsia.server;

import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;
import me.theseems.fuchsia.server.endpoints.ClusterEndpoint;
import me.theseems.fuchsia.server.endpoints.MeEndpoint;
import me.theseems.fuchsia.server.endpoints.PluginAssetEndpoint;
import me.theseems.fuchsia.server.endpoints.PluginsEndpoint;
import me.theseems.fuchsia.server.endpoints.StaticAssetsEndpoint;
import me.theseems.fuchsia.spi.FuchsiaAuthorizer;
import org.apache.flink.configuration.Configuration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The composition root — the one place the gate's object graph is wired. Built once per JobManager;
 * these singletons are shared across all connections.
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
        ClusterInfoDto clusterInfo = resolveClusterInfo(configuration);
        // Live leadership from Flink's HA backend, overlaid onto the static clusterInfo by ClusterEndpoint.
        LeaderInfo leaderInfo = new LeaderInfo(configuration, clusterInfo.restEndpoint());

        // The Fuchsia HTTP surface. Built-ins are registered here; external modules contribute via
        // FuchsiaServerPlugin (discovered from lib/). First match wins, so static assets stay last.
        List<Endpoint> endpoints = new ArrayList<>();
        endpoints.add(new MeEndpoint());
        endpoints.add(new ClusterEndpoint(clusterInfo, leaderInfo));

        PluginContext pluginContext = new PluginContext(authorizer, clusterInfo, configuration);
        List<String> frontendModules = new ArrayList<>();
        List<PluginInfo> pluginInfos = new ArrayList<>();
        for (FuchsiaServerPlugin plugin : ServiceLoader.load(FuchsiaServerPlugin.class, FuchsiaComponents.class.getClassLoader())) {
            String base = FuchsiaServerPlugin.EXT_PREFIX + plugin.id() + "/";
            pluginInfos.add(new PluginInfo(plugin.id(), plugin.name(), !plugin.frontendModules().isEmpty()));

            // Static assets: the host serves them under /fuchsia/ext/<id>/, no plugin handler needed.
            String assetRoot = plugin.assetRoot();
            if (assetRoot != null && !assetRoot.isBlank()) {
                endpoints.add(new PluginAssetEndpoint(plugin.id(), assetRoot, plugin.getClass().getClassLoader()));
            }
            // Any dynamic endpoints the plugin adds beyond static assets.
            endpoints.addAll(plugin.endpoints(pluginContext));
            // Frontend module URLs, resolved under the plugin's namespace unless already absolute.
            for (String module : plugin.frontendModules()) {
                frontendModules.add(module.startsWith("/") ? module : base + module);
            }
            LOG.info("Plugin: {} [{}]{} ui-modules={}", plugin.name(), plugin.id(),
                    assetRoot != null ? " assets=" + assetRoot : "", plugin.frontendModules().size());
        }

        // The manifest the SPA fetches at startup to discover + import runtime plugin UI, plus
        // metadata for the in-app Plugins page.
        endpoints.add(new PluginsEndpoint(authorizer.name(), pluginInfos, frontendModules));
        endpoints.add(new StaticAssetsEndpoint());

        return new FuchsiaComponents(authorizer, new FuchsiaApi(endpoints), new AccessGate(authorizer));
    }

    private static ClusterInfoDto resolveClusterInfo(Configuration configuration) {
        Map<String, String> cfg = configuration.toMap();
        String hostname;
        try {
            hostname = InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            hostname = "unknown";
        }
        String host = pick(cfg, "jobmanager.rpc.address");
        if (host == null) {
            host = hostname;
        }
        String rpcPort = orDefault(pick(cfg, "jobmanager.rpc.port"), "6123");
        String restHost = pick(cfg, "rest.address", "rest.bind-address");
        if (restHost == null) {
            restHost = host;
        }
        String restPort = orDefault(pick(cfg, "rest.port"), "8081");
        String haRaw = orDefault(pick(cfg, "high-availability.type", "high-availability"), "NONE");
        String ha = haRaw.equalsIgnoreCase("NONE") ? "none (standalone)" : haRaw;
        return new ClusterInfoDto(
                host, hostname, host + ":" + rpcPort, restHost + ":" + restPort, host + ":" + rpcPort, true, ha);
    }

    private static String pick(Map<String, String> cfg, String... keys) {
        for (String k : keys) {
            String v = cfg.get(k);
            if (v != null && !v.isBlank()) {
                return v;
            }
        }
        return null;
    }

    private static String orDefault(String v, String fallback) {
        return v == null ? fallback : v;
    }
}
