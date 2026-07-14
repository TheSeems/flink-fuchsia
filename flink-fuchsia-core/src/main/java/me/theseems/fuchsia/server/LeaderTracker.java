package me.theseems.fuchsia.server;

import java.util.UUID;

import me.theseems.fuchsia.server.endpoints.ClusterEndpoint;
import org.apache.flink.configuration.Configuration;
import org.apache.flink.runtime.highavailability.ClientHighAvailabilityServices;
import org.apache.flink.runtime.highavailability.HighAvailabilityServicesUtils;
import org.apache.flink.runtime.leaderretrieval.LeaderRetrievalListener;
import org.apache.flink.runtime.leaderretrieval.LeaderRetrievalService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Tracks the actual leader using real Flink configuration.
 * <p>
 * Singleton: each instance costs a thread plus its own HA observer, because as of
 * Flink 1.20 the JobManager's HA services aren't exposed via Flink API/SPI/etc.
 */
public final class LeaderTracker {

    private static final Logger log = LoggerFactory.getLogger(LeaderTracker.class);

    private static LeaderTracker instance;

    private final String selfRestEndpoint;

    /**
     * volatile so {@link ClusterEndpoint} polls it without blocking;
     * {@code null} until first notification.
     */
    private volatile String leaderAddress;

    /** First call wires the tracker; later calls return it, ignoring their arguments. */
    public static synchronized LeaderTracker getInstance(Configuration configuration, String selfRestEndpoint) {
        if (instance == null) {
            instance = new LeaderTracker(configuration, selfRestEndpoint);
        }
        return instance;
    }

    private LeaderTracker(Configuration configuration, String selfRestEndpoint) {
        this.selfRestEndpoint = selfRestEndpoint;
        Thread t = new Thread(() -> start(configuration), "fuchsia-leader-retrieval");
        t.setDaemon(true);
        t.start();
    }

    private void start(Configuration configuration) {
        try {
            // Fuchsia's lifetime is tied to JM lifetime
            //noinspection resource
            ClientHighAvailabilityServices ha = HighAvailabilityServicesUtils.createClientHAService(
                configuration, cause -> log.warn("HA fatal error: {}", cause.getMessage()));

            LeaderRetrievalService retriever = ha.getClusterRestEndpointLeaderRetriever();
            retriever.start(new LeaderRetrievalListener() {
                @Override
                public void notifyLeaderAddress(String address, UUID leaderSessionId) {
                    leaderAddress = (address == null || address.isEmpty()) ? null : address;
                }

                @Override
                public void handleError(Exception exception) {
                    log.warn("Leader retrieval error: {}", exception.getMessage());
                }
            });

            log.info("Leader retrieval started; this node is {}", selfRestEndpoint);
        } catch (Throwable t) {
            log.warn("Leader retrieval unavailable ({}); assuming this node leads", t.toString());
            leaderAddress = selfRestEndpoint;
        }
    }

    /**
     * The leading JobManager's address as {@code host:port}, or {@code "unknown"} before it's known.
     */
    public String leaderAddress() {
        String a = leaderAddress;
        return a == null ? "unknown" : normalize(a);
    }

    /**
     * True only when the resolved leader address is this node's own REST endpoint.
     */
    public boolean isLeader() {
        String a = leaderAddress;
        return a != null && normalize(a).equalsIgnoreCase(selfRestEndpoint);
    }

    /**
     * Flink hands the leader as {@code http://host:port/...}; reduce to {@code host:port}.
     */
    private static String normalize(String address) {
        String s = address;
        int scheme = s.indexOf("://");
        if (scheme >= 0) {
            s = s.substring(scheme + 3);
        }
        int slash = s.indexOf('/');
        if (slash >= 0) {
            s = s.substring(0, slash);
        }
        return s;
    }
}
