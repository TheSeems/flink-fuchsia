package me.theseems.fuchsia.server;

import lombok.Value;
import lombok.experimental.Accessors;
import org.apache.flink.shaded.jackson2.com.fasterxml.jackson.annotation.JsonProperty;

/** Runtime cluster identity, resolved server-side inside the leading JobManager JVM. */
@Value
@Accessors(fluent = true)
public class ClusterInfoDto {

    String host;
    String hostname;
    String rpcEndpoint;
    String restEndpoint;
    String leaderAddress;
    // Pin the JSON key so it serializes as "isLeader".
    @JsonProperty("isLeader")
    boolean isLeader;
    String haMode;
}
