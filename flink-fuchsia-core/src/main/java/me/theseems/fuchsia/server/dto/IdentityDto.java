package me.theseems.fuchsia.server.dto;

import java.util.ArrayList;
import java.util.List;
import lombok.Value;
import lombok.experimental.Accessors;
import me.theseems.fuchsia.api.security.Principal;

@Value
@Accessors(fluent = true)
public class IdentityDto {

    String user;
    String displayName;
    List<String> roles;
    List<String> permissions;

    public static IdentityDto from(Principal p) {
        return new IdentityDto(p.user(), p.displayName(), p.roles(), splitAttr(p, "permissions"));
    }

    private static List<String> splitAttr(Principal p, String key) {
        String v = p.attributes().get(key);
        if (v == null || v.isEmpty()) {
            return List.of();
        }
        List<String> out = new ArrayList<>();
        for (String s : v.split(",")) {
            if (!s.isEmpty()) {
                out.add(s);
            }
        }
        return out;
    }
}
