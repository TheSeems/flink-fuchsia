package me.theseems.fuchsia.server.endpoints;

import me.theseems.fuchsia.server.ClusterInfoDto;
import me.theseems.fuchsia.server.Endpoint;
import me.theseems.fuchsia.server.HttpResult;
import me.theseems.fuchsia.server.Json;
import me.theseems.fuchsia.server.LeaderInfo;
import me.theseems.fuchsia.server.Request;
import me.theseems.fuchsia.server.RequestContext;

/**
 * GET /fuchsia/cluster — static host identity plus <b>live</b> leadership read per request from
 * {@link LeaderInfo}, so under HA each JobManager reports the real leader and tracks failovers.
 */
public final class ClusterEndpoint implements Endpoint {

    private final ClusterInfoDto base;
    private final LeaderInfo leader;

    public ClusterEndpoint(ClusterInfoDto base, LeaderInfo leader) {
        this.base = base;
        this.leader = leader;
    }

    @Override
    public boolean matches(Request request) {
        return request.path().equals("/fuchsia/cluster");
    }

    @Override
    public HttpResult handle(Request request, RequestContext context) {
        // Overlay live leader address / isLeader onto the static host identity.
        return Json.ok(new ClusterInfoDto(
                base.host(), base.hostname(), base.rpcEndpoint(), base.restEndpoint(),
                leader.leaderAddress(), leader.isLeader(), base.haMode()));
    }
}
