package me.theseems.fuchsia.server.util;

import java.nio.charset.StandardCharsets;
import java.util.Collections;

import me.theseems.fuchsia.api.http.HttpResult;
import me.theseems.fuchsia.server.dto.ErrorBody;
import org.apache.flink.shaded.jackson2.com.fasterxml.jackson.annotation.JsonAutoDetect;
import org.apache.flink.shaded.jackson2.com.fasterxml.jackson.annotation.PropertyAccessor;
import org.apache.flink.shaded.jackson2.com.fasterxml.jackson.databind.ObjectMapper;

/** JSON helper shared by endpoints. Uses Flink's bundled Jackson, so it adds no jar weight. */
public final class Json {

    // DTOs use Lombok fluent accessors (user() not getUser()), so serialize by FIELD and ignore
    // getters — field names become the JSON keys.
    private static final ObjectMapper MAPPER = new ObjectMapper()
            .setVisibility(PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY)
            .setVisibility(PropertyAccessor.GETTER, JsonAutoDetect.Visibility.NONE)
            .setVisibility(PropertyAccessor.IS_GETTER, JsonAutoDetect.Visibility.NONE);

    private Json() {
    }

    public static HttpResult ok(Object value) {
        return HttpResult.of(200, "application/json", bytes(value));
    }

    public static HttpResult error(int status, String reason) {
        return HttpResult.of(status, "application/json", bytes(new ErrorBody(Collections.singletonList(reason))));
    }

    private static byte[] bytes(Object value) {
        try {
            return MAPPER.writeValueAsBytes(value);
        } catch (Exception e) {
            return "{}".getBytes(StandardCharsets.UTF_8);
        }
    }
}
