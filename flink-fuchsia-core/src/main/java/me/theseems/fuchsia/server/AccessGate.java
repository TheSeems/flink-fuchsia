package me.theseems.fuchsia.server;

import lombok.Value;
import lombok.experimental.Accessors;
import me.theseems.fuchsia.api.security.Decision;
import me.theseems.fuchsia.api.operation.FlinkOperation;
import me.theseems.fuchsia.api.security.FuchsiaAuthorizer;
import me.theseems.fuchsia.api.security.Principal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Inbound RBAC: resolve the request to an op, then authorize it (permissions are global). */
public final class AccessGate {

    /** Verdict: forward to Flink ({@link Forward}) or deny ({@link Reject}). */
    public interface GateDecision {
        @Value
        @Accessors(fluent = true)
        class Forward implements GateDecision {
            FlinkOperation op;
        }

        @Value
        @Accessors(fluent = true)
        class Reject implements GateDecision {
            int status;
            String reason;
        }
    }

    private static final Logger log = LoggerFactory.getLogger(AccessGate.class);

    private final FuchsiaAuthorizer authorizer;

    public AccessGate(FuchsiaAuthorizer authorizer) {
        this.authorizer = authorizer;
    }

    public GateDecision decide(Principal principal, String method, String path) {
        FlinkOperation op = OperationResolver.resolve(method, path);

        Decision decision = authorizer.authorize(principal, op);
        if (!decision.allowed()) {
            log.debug("deny {} {} for {}: {}", method, path, principal.user(), decision.reason());
            return new GateDecision.Reject(403, decision.reason());
        }
        return new GateDecision.Forward(op);
    }
}
