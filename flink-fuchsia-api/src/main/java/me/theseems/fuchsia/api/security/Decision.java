package me.theseems.fuchsia.api.security;

import lombok.Value;
import lombok.experimental.Accessors;

/** Allow or deny, with a human-readable reason surfaced to the caller on denial. */
@Value
@Accessors(fluent = true)
public class Decision {

    public static final Decision ALLOW = new Decision(true, "");

    boolean allowed;
    String reason;

    public static Decision deny(String reason) {
        return new Decision(false, reason);
    }
}
