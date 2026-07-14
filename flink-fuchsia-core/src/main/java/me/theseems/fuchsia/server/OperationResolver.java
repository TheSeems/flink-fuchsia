package me.theseems.fuchsia.server;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import me.theseems.fuchsia.api.operation.FlinkOperation;
import me.theseems.fuchsia.api.operation.OpType;

import javax.annotation.Nonnull;

/** Maps a Flink REST request (method + path) onto a normalized {@link FlinkOperation}. */
public final class OperationResolver {

    private static final Pattern JOB = Pattern.compile("^/jobs/([^/]+)(/.*)?$");

    private OperationResolver() {
    }

    public static FlinkOperation resolve(String method, String path) {
        String p = stripTrailingSlashes(path);
        if (p.isEmpty()) {
            p = "/";
        }

        if (isLogPath(p)) {
            return new FlinkOperation(OpType.VIEW_LOGS, method, p, null);
        }
        if (p.equals("/overview") || p.equals("/config") || p.startsWith("/jobmanager") || p.startsWith("/taskmanagers")) {
            return new FlinkOperation(OpType.VIEW_CLUSTER, method, p, null);
        }
        if (p.equals("/jobs") || p.equals("/jobs/overview") || p.equals("/jobs/metrics")) {
            return new FlinkOperation(OpType.LIST_JOBS, method, p, null);
        }
        if (p.startsWith("/jars")) {
            OpType t = method.equals("POST") ? OpType.SUBMIT_JOB : OpType.VIEW_CLUSTER;
            return new FlinkOperation(t, method, p, null);
        }

        Matcher m = JOB.matcher(p);
        if (m.find()) {
            String jobId = m.group(1);
            OpType t = getOpType(method, m);
            return new FlinkOperation(t, method, p, jobId);
        }

        return method.equals("GET")
                ? new FlinkOperation(OpType.OTHER, method, p, null)
                : new FlinkOperation(OpType.ADMIN, method, p, null);
    }

    @Nonnull
    private static OpType getOpType(String method, Matcher m) {
        String sub = m.group(2) == null ? "" : m.group(2);
        OpType t;
        if (method.equals("GET")) {
            t = OpType.VIEW_JOB;
        } else if ((method.equals("PATCH") || method.equals("PUT")) && sub.contains("resource-requirements")) {
            t = OpType.RESCALE_JOB;
        } else if (method.equals("PATCH") && sub.isEmpty()) {
            t = OpType.CANCEL_JOB;
        } else if (method.equals("POST") && sub.startsWith("/stop")) {
            t = OpType.STOP_JOB;
        } else if (method.equals("POST") && sub.startsWith("/savepoints")) {
            t = OpType.SAVEPOINT_JOB;
        } else {
            t = OpType.OTHER;
        }
        return t;
    }

    private static boolean isLogPath(String p) {
        return p.equals("/jobmanager/log") || p.equals("/jobmanager/stdout") || p.startsWith("/jobmanager/logs")
                || (p.startsWith("/taskmanagers/") && (p.contains("/log") || p.endsWith("/stdout")));
    }

    private static String stripTrailingSlashes(String p) {
        int end = p.length();
        while (end > 0 && p.charAt(end - 1) == '/') {
            end--;
        }
        return p.substring(0, end);
    }
}
