package me.theseems.fuchsia.server;

import java.nio.charset.StandardCharsets;
import org.apache.flink.shaded.jackson2.com.fasterxml.jackson.annotation.JsonAutoDetect;
import org.apache.flink.shaded.jackson2.com.fasterxml.jackson.annotation.PropertyAccessor;
import org.apache.flink.shaded.jackson2.com.fasterxml.jackson.databind.ObjectMapper;

/** Small JSON helper shared by endpoints. Uses Flink's bundled Jackson, so it adds no jar weight. */
public final class Json {

    // Our DTOs are Lombok @Value with fluent accessors (user() not getUser()), so serialize by FIELD
    // and ignore getters — field names become the JSON keys (e.g. @JsonProperty("isLeader") pins one).
    private static final ObjectMapper MAPPER = new ObjectMapper()
            .setVisibility(PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY)
            .setVisibility(PropertyAccessor.GETTER, JsonAutoDetect.Visibility.NONE)
            .setVisibility(PropertyAccessor.IS_GETTER, JsonAutoDetect.Visibility.NONE);

    private Json() {
    }

    /** 200 application/json with {@code value} serialized. */
    public static HttpResult ok(Object value) {
        return new HttpResult(200, "application/json", bytes(value));
    }

    /** An error response body, used for gate denials. */
    public static HttpResult error(int status, String reason) {
        return new HttpResult(status, "application/json", bytes(new ErrorBody(status, reason)));
    }

    private static byte[] bytes(Object value) {
        try {
            return MAPPER.writeValueAsBytes(value);
        } catch (Exception e) {
            return "{}".getBytes(StandardCharsets.UTF_8);
        }
    }
}
