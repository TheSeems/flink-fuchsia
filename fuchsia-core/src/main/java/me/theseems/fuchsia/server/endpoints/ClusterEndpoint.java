package me.theseems.fuchsia.server.endpoints;

import me.theseems.fuchsia.server.ClusterInfoDto;
import me.theseems.fuchsia.server.Endpoint;
import me.theseems.fuchsia.server.HttpResult;
import me.theseems.fuchsia.server.Json;
import me.theseems.fuchsia.server.Request;
import me.theseems.fuchsia.server.RequestContext;

/** GET /fuchsia/cluster — runtime host/leader identity, resolved server-side at startup. */
public final class ClusterEndpoint implements Endpoint {

    private final ClusterInfoDto clusterInfo;

    public ClusterEndpoint(ClusterInfoDto clusterInfo) {
        this.clusterInfo = clusterInfo;
    }

    @Override
    public boolean matches(Request request) {
        return request.path().equals("/fuchsia/cluster");
    }

    @Override
    public HttpResult handle(Request request, RequestContext context) {
        return Json.ok(clusterInfo);
    }
}
