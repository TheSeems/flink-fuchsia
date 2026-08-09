package me.theseems.fuchsia.server.dto;

import java.util.List;
import lombok.Value;
import lombok.experimental.Accessors;

/**
 * Flink's own {@code ErrorResponseBody} shape. Any other shape is mis-deserialized as a success by
 * Flink's REST clients (the CLI, RestClusterClient), which try the expected response type first.
 */
@Value
@Accessors(fluent = true)
public class ErrorBody {

    List<String> errors;
}
