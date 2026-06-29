package me.theseems.fuchsia.bootstrap;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.ServiceLoader;
import me.theseems.fuchsia.server.FuchsiaComponents;
import me.theseems.fuchsia.spi.FallbackAuthorizer;
import me.theseems.fuchsia.spi.FuchsiaAuthorizer;
import org.apache.flink.configuration.Configuration;
import org.apache.flink.runtime.io.network.netty.InboundChannelHandlerFactory;
import org.apache.flink.shaded.netty4.io.netty.channel.ChannelHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Zero-config auto-start hook. Flink's REST server discovers this factory via ServiceLoader and calls
 * {@link #createHandler} per connection; we return a {@link FuchsiaGateHandler} that reskins the
 * dashboard and gates every REST request. Drop the JAR in lib/ and the UI becomes Fuchsia, RBAC
 * included. The active {@link FuchsiaAuthorizer} is itself chosen via ServiceLoader (see below).
 *
 * Registered in META-INF/services/org.apache.flink.runtime.io.network.netty.InboundChannelHandlerFactory.
 */
public final class FuchsiaChannelHandlerFactory implements InboundChannelHandlerFactory {

    private static final Logger LOG = LoggerFactory.getLogger(FuchsiaChannelHandlerFactory.class);

    private static volatile FuchsiaComponents components;

    @Override
    public int priority() {
        return 0;
    }

    @Override
    public Optional<ChannelHandler> createHandler(Configuration configuration, Map<String, String> responseHeaders) {
        return Optional.of(new FuchsiaGateHandler(components(configuration)));
    }

    private static synchronized FuchsiaComponents components(Configuration configuration) {
        if (components != null) {
            return components;
        }
        components = FuchsiaComponents.create(configuration, discoverAuthorizer());
        return components;
    }

    private static FuchsiaAuthorizer discoverAuthorizer() {
        List<ServiceLoader.Provider<FuchsiaAuthorizer>> providers =
                ServiceLoader.load(FuchsiaAuthorizer.class, FuchsiaChannelHandlerFactory.class.getClassLoader())
                        .stream().collect(java.util.stream.Collectors.toList());

        // Prefer a real authorizer; fall back to a marked fallback (e.g. the default token authorizer).
        // We pick by the provider's type so an unused fallback is never instantiated (its constructor
        // may log a generated token).
        Optional<ServiceLoader.Provider<FuchsiaAuthorizer>> chosen =
                providers.stream().filter(p -> !isFallback(p.type())).findFirst()
                        .or(() -> providers.stream().filter(p -> isFallback(p.type())).findFirst());

        if (chosen.isEmpty()) {
            LOG.warn("No FuchsiaAuthorizer on the classpath — denying all requests. "
                    + "Bundle the default-auth module or provide your own FuchsiaAuthorizer in lib/.");
            return new DenyAllAuthorizer();
        }
        FuchsiaAuthorizer authorizer = chosen.get().get();
        boolean fallback = authorizer instanceof FallbackAuthorizer;
        LOG.info("Authorizer: {}{}", authorizer.name(), fallback ? " (default fallback)" : "");
        return authorizer;
    }

    private static boolean isFallback(Class<?> type) {
        return FallbackAuthorizer.class.isAssignableFrom(type);
    }
}
