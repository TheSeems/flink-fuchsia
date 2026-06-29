package me.theseems.fuchsia.server;

import java.util.UUID;
import org.apache.flink.configuration.Configuration;
import org.apache.flink.runtime.highavailability.ClientHighAvailabilityServices;
import org.apache.flink.runtime.highavailability.HighAvailabilityServicesUtils;
import org.apache.flink.runtime.leaderretrieval.LeaderRetrievalListener;
import org.apache.flink.runtime.leaderretrieval.LeaderRetrievalService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Live leadership, read from Flink's HA backend (ZooKeeper / Kubernetes) rather than assumed.
 *
 * <p>Fuchsia's handler runs in <em>every</em> JobManager, so it can't just claim leadership. A
 * client-side leader retriever for the cluster REST endpoint pushes us the current leader's address
 * (and again on each failover); we compare it to this node's REST endpoint for {@link #isLeader()}.
 * Standalone (no HA) reports the configured address, so this node correctly reads as leader.
 *
 * <p>Started on a daemon thread since creating the HA client can touch ZK/K8s and must not block the
 * Netty event loop. Until the first notification — or if HA setup fails — we fall back to "this node
 * leads". {@code leaderAddress} is volatile so {@link ClusterEndpoint} can poll it without blocking.
 */
public final class LeaderInfo {

    private static final Logger log = LoggerFactory.getLogger(LeaderInfo.class);

    /** This JobManager's own REST endpoint, {@code host:port} — compared against the leader address. */
    private final String selfRestEndpoint;

    /** Latest leader REST address from Flink (URL-ish), or {@code null} until the first notification. */
    private volatile String leaderAddress;

    public LeaderInfo(Configuration configuration, String selfRestEndpoint) {
        this.selfRestEndpoint = selfRestEndpoint;
        Thread t = new Thread(() -> start(configuration), "fuchsia-leader-retrieval");
        t.setDaemon(true);
        t.start();
    }

    private void start(Configuration configuration) {
        try {
            ClientHighAvailabilityServices ha = HighAvailabilityServicesUtils.createClientHAService(
                    configuration, cause -> log.warn("[fuchsia] HA fatal error: {}", cause.getMessage()));
            LeaderRetrievalService retriever = ha.getClusterRestEndpointLeaderRetriever();
            retriever.start(new LeaderRetrievalListener() {
                @Override
                public void notifyLeaderAddress(String address, UUID leaderSessionId) {
                    leaderAddress = (address == null || address.isEmpty()) ? null : address;
                }

                @Override
                public void handleError(Exception exception) {
                    log.warn("[fuchsia] leader retrieval error: {}", exception.getMessage());
                }
            });
            log.info("[fuchsia] leader retrieval started; this node is {}", selfRestEndpoint);
        } catch (Throwable t) {
            // No HA, or it couldn't start: assume single-JM leadership.
            log.warn("[fuchsia] leader retrieval unavailable ({}); assuming this node leads", t.toString());
            leaderAddress = selfRestEndpoint;
        }
    }

    /** The leading JobManager's address as {@code host:port}, or {@code "unknown"} before it's known. */
    public String leaderAddress() {
        String a = leaderAddress;
        return a == null ? "unknown" : normalize(a);
    }

    /** True only when the resolved leader address is this node's own REST endpoint. */
    public boolean isLeader() {
        String a = leaderAddress;
        return a != null && normalize(a).equalsIgnoreCase(selfRestEndpoint);
    }

    /** Flink hands the REST leader as e.g. {@code http://host:port/...}; reduce it to {@code host:port}. */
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
