package me.theseems.fuchsia.server;

import lombok.Value;
import lombok.experimental.Accessors;

@Value
@Accessors(fluent = true)
public class ErrorBody {

    int status;
    String error;
}
