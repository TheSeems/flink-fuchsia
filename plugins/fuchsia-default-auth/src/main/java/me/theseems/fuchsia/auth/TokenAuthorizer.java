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

/**
 * Zero-config default authorizer, à la Spring Security's generated password. When no
 * {@link FuchsiaAuthorizer} is supplied in lib/, Fuchsia falls back to this:
 *  - mints a random admin token at startup and prints it to the logs,
 *  - lets anonymous callers READ the cluster (every "view" endpoint; no logs, no mutations),
 *  - grants full admin to any caller presenting the token (Bearer header or X-Fuchsia-Token).
 *
 * It is a safe, useful default — drop the JAR in lib/ and you get a read-only dashboard plus a
 * token-gated admin — but replace it with a real authorizer (SSO/LDAP/OIDC) for production.
 */
public final class TokenAuthorizer implements FuchsiaAuthorizer, FallbackAuthorizer {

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
        System.out.println(
                "\n" + line + "\n"
                        + "[fuchsia] No FuchsiaAuthorizer found in lib/ — using the built-in token authorizer.\n"
                        + "[fuchsia] Anonymous users get READ-ONLY cluster access. To unlock admin actions,\n"
                        + "[fuchsia] sign in via the UI (it prompts for a token) with:\n"
                        + "[fuchsia]\n"
                        + "[fuchsia]     Security token: " + token + "\n"
                        + "[fuchsia]\n"
                        + "[fuchsia] Generated for this JobManager session. Provide your own FuchsiaAuthorizer\n"
                        + "[fuchsia] in lib/ for real authentication.\n"
                        + line + "\n");
    }
}
