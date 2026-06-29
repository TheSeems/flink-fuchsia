package me.theseems.fuchsia.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import me.theseems.fuchsia.spi.Decision;
import me.theseems.fuchsia.spi.FallbackAuthorizer;
import me.theseems.fuchsia.spi.FlinkOperation;
import me.theseems.fuchsia.spi.FuchsiaAuthorizer;
import me.theseems.fuchsia.spi.Principal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Zero-config default authorizer, à la Spring Security's generated password — used when no other
 * {@link FuchsiaAuthorizer} is in lib/. It mints a random admin token at startup and logs it, lets
 * anonymous callers read the cluster (no logs, no mutations), and grants admin to anyone presenting
 * the token (Bearer header or X-Fuchsia-Token). A safe starting point; swap in a real authorizer
 * (SSO/LDAP/OIDC) for production.
 */
public final class TokenAuthorizer implements FuchsiaAuthorizer, FallbackAuthorizer {

    private static final Logger LOG = LoggerFactory.getLogger(TokenAuthorizer.class);

    private static final Set<String> ANON_PERMS = Set.of("view");
    private static final Set<String> ADMIN_PERMS =
            Set.of("view", "logs", "cancel", "stop", "savepoint", "rescale", "admin");

    private final String token;

    public TokenAuthorizer() {
        this(UUID.randomUUID().toString(), true);
    }

    /** Explicit token (e.g. from config or a test); does not print the banner. */
    public TokenAuthorizer(String token) {
        this(token, false);
    }

    private TokenAuthorizer(String token, boolean announce) {
        this.token = token;
        if (announce) {
            banner(token);
        }
    }

    @Override
    public String name() {
        return "token (built-in default)";
    }

    @Override
    public Principal authenticate(Map<String, String> headers, String path) {
        return tokenMatches(presentedToken(headers)) ? admin() : anonymous();
    }

    @Override
    public Decision authorize(Principal principal, FlinkOperation operation) {
        Set<String> perms = principal.anonymous() ? ANON_PERMS : ADMIN_PERMS;
        String need;
        switch (operation.type()) {
            case VIEW_CLUSTER:
            case LIST_JOBS:
            case VIEW_JOB:
                need = "view";
                break;
            case VIEW_LOGS:
                need = "logs";
                break;
            case CANCEL_JOB:
                need = "cancel";
                break;
            case STOP_JOB:
                need = "stop";
                break;
            case SAVEPOINT_JOB:
                need = "savepoint";
                break;
            case RESCALE_JOB:
                need = "rescale";
                break;
            case SUBMIT_JOB:
            case ADMIN:
                need = "admin";
                break;
            default: // OTHER
                need = operation.method().equals("GET") ? "view" : "admin";
                break;
        }
        if (perms.contains("admin") || perms.contains(need)) {
            return Decision.ALLOW;
        }
        return Decision.deny(principal.anonymous()
                ? "read-only — sign in with the security token to '" + need + "'"
                : "requires '" + need + "' permission");
    }

    private boolean tokenMatches(String presented) {
        return MessageDigest.isEqual(
                presented.getBytes(StandardCharsets.UTF_8), token.getBytes(StandardCharsets.UTF_8));
    }

    private static String presentedToken(Map<String, String> headers) {
        String auth = headers.get("authorization");
        if (auth != null && auth.regionMatches(true, 0, "bearer ", 0, 7)) {
            return auth.substring(7).trim();
        }
        String x = headers.get("x-fuchsia-token");
        return x != null ? x.trim() : "";
    }

    private static Principal admin() {
        return new Principal("admin", "Administrator", List.of("admin"),
                Map.of("permissions", String.join(",", ADMIN_PERMS)), false);
    }

    private static Principal anonymous() {
        return new Principal("anonymous", "Anonymous (read-only)", List.of("anonymous"),
                Map.of("permissions", String.join(",", ANON_PERMS)), true);
    }

    private static void banner(String token) {
        String line = "=".repeat(72);
        // WARN: this only fires when no real authorizer is installed, so the cluster is running on the
        // insecure built-in default — worth surfacing prominently. The token is the credential the
        // operator needs to unlock admin, à la Spring Security's generated password.
        LOG.warn(
                "\n" + line + "\n"
                        + "No FuchsiaAuthorizer found in lib/ — using the built-in token authorizer.\n"
                        + "Anonymous users get READ-ONLY cluster access. To unlock admin actions,\n"
                        + "sign in via the UI (it prompts for a token) with:\n"
                        + "\n"
                        + "    Security token: {}\n"
                        + "\n"
                        + "Generated for this JobManager session. Provide your own FuchsiaAuthorizer\n"
                        + "in lib/ for real authentication.\n"
                        + line,
                token);
    }
}
