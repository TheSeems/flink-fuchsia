package me.theseems.fuchsia.server.endpoints;

import me.theseems.fuchsia.api.ClusterInfo;
import me.theseems.fuchsia.api.http.Endpoint;
import me.theseems.fuchsia.api.http.HttpResult;
import me.theseems.fuchsia.api.http.Request;
import me.theseems.fuchsia.api.http.RequestContext;
import me.theseems.fuchsia.server.LeaderTracker;
import me.theseems.fuchsia.server.util.Json;

/** GET /fuchsia/cluster — static host identity plus live leadership read per request from {@link LeaderTracker}. */
public final class ClusterEndpoint implements Endpoint {

    private final ClusterInfo base;
    private final LeaderTracker leader;

    public ClusterEndpoint(ClusterInfo base, LeaderTracker leader) {
        this.base = base;
        this.leader = leader;
    }

    @Override
    public boolean matches(Request request) {
        return request.path().equals("/fuchsia/cluster");
    }

    @Override
    public HttpResult handle(Request request, RequestContext context) {
        return Json.ok(new ClusterInfo(
                base.host(), base.hostname(), base.rpcEndpoint(), base.restEndpoint(),
                leader.leaderAddress(), leader.isLeader(), base.haMode()));
    }
}
