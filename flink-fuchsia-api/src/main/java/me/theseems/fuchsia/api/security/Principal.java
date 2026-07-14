package me.theseems.fuchsia.api.security;

import java.util.List;
import java.util.Map;
import lombok.Value;
import lombok.experimental.Accessors;

/** Resolved caller identity. {@code attributes} carries impl-specific claims (groups, tenant, …). */
@Value
@Accessors(fluent = true)
public class Principal {

    public static final Principal ANONYMOUS = new Principal("anonymous", "Anonymous", List.of(), Map.of(), true);

    String user;
    String displayName;
    List<String> roles;
    Map<String, String> attributes;
    boolean anonymous;
}
