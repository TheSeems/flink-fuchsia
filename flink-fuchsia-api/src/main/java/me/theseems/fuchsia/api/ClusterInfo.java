package me.theseems.fuchsia.api;

import lombok.Value;
import lombok.experimental.Accessors;
import org.apache.flink.shaded.jackson2.com.fasterxml.jackson.annotation.JsonProperty;

/** Cluster identity for this JobManager. Host fields are static; leaderAddress/isLeader are filled live
 *  per request by the host's leader tracker. */
@Value
@Accessors(fluent = true)
public class ClusterInfo {

    String host;
    String hostname;
    String rpcEndpoint;
    String restEndpoint;
    String leaderAddress;
    @JsonProperty("isLeader")
    boolean isLeader;
    String haMode;
}
