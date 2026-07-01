package me.theseems.fuchsia.server;

import lombok.Value;
import lombok.experimental.Accessors;
import org.apache.flink.shaded.jackson2.com.fasterxml.jackson.annotation.JsonProperty;

/** Cluster identity for this JobManager. Host fields are static; leaderAddress/isLeader are filled live
 *  per request from {@link LeaderInfo}. */
@Value
@Accessors(fluent = true)
public class ClusterInfoDto {

    String host;
    String hostname;
    String rpcEndpoint;
    String restEndpoint;
    String leaderAddress;
    @JsonProperty("isLeader")
    boolean isLeader;
    String haMode;
}
