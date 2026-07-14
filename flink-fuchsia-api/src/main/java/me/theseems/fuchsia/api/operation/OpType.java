package me.theseems.fuchsia.api.operation;

/** Normalized class of a Flink REST request, derived from its method + path. */
public enum OpType {
    VIEW_CLUSTER,
    VIEW_LOGS,
    LIST_JOBS,
    VIEW_JOB,
    CANCEL_JOB,
    STOP_JOB,
    SAVEPOINT_JOB,
    RESCALE_JOB,
    SUBMIT_JOB,
    ADMIN,
    OTHER,
}
