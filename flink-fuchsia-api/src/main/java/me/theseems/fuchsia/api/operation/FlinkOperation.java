package me.theseems.fuchsia.api.operation;

import lombok.Value;
import lombok.experimental.Accessors;

/** A normalized view of a Flink REST request. {@code jobId} is present for job-scoped operations. */
@Value
@Accessors(fluent = true)
public class FlinkOperation {

    OpType type;
    String method;
    String path;
    String jobId;
}
