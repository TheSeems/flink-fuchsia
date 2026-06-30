package me.theseems.fuchsia.bootstrap;

import java.util.HashMap;
import java.util.Map;
import me.theseems.fuchsia.server.AccessGate;
import me.theseems.fuchsia.server.FuchsiaComponents;
import me.theseems.fuchsia.server.HttpResult;
import me.theseems.fuchsia.server.Json;
import me.theseems.fuchsia.server.Request;
import me.theseems.fuchsia.spi.Principal;
import org.apache.flink.shaded.netty4.io.netty.buffer.ByteBuf;
import org.apache.flink.shaded.netty4.io.netty.buffer.Unpooled;
import org.apache.flink.shaded.netty4.io.netty.channel.ChannelDuplexHandler;
import org.apache.flink.shaded.netty4.io.netty.channel.ChannelFuture;
import org.apache.flink.shaded.netty4.io.netty.channel.ChannelFutureListener;
import org.apache.flink.shaded.netty4.io.netty.channel.ChannelHandlerContext;
import org.apache.flink.shaded.netty4.io.netty.handler.codec.http.DefaultFullHttpResponse;
import org.apache.flink.shaded.netty4.io.netty.handler.codec.http.FullHttpRequest;
import org.apache.flink.shaded.netty4.io.netty.handler.codec.http.FullHttpResponse;
import org.apache.flink.shaded.netty4.io.netty.handler.codec.http.HttpHeaderNames;
import org.apache.flink.shaded.netty4.io.netty.handler.codec.http.HttpHeaderValues;
import org.apache.flink.shaded.netty4.io.netty.handler.codec.http.HttpResponseStatus;
import org.apache.flink.shaded.netty4.io.netty.handler.codec.http.HttpUtil;
import org.apache.flink.shaded.netty4.io.netty.handler.codec.http.HttpVersion;
import org.apache.flink.shaded.netty4.io.netty.handler.codec.http.QueryStringDecoder;
import org.apache.flink.shaded.netty4.io.netty.util.ReferenceCountUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The authorization gateway in Flink's REST pipeline: a thin Netty coordinator where the api serves
 * the Fuchsia surface and the gate decides forward-or-deny. One instance per connection; serial requests.
 */
public final class FuchsiaGateHandler extends ChannelDuplexHandler {

    private static final Logger log = LoggerFactory.getLogger(FuchsiaGateHandler.class);

    private final FuchsiaComponents components;

    // Authenticate once per credential set — keep-alive connections re-send the same headers on every
    // poll and the authorizer runs on the Netty event loop.
    private String authKey;
    private Principal authPrincipal = Principal.ANONYMOUS;

    public FuchsiaGateHandler(FuchsiaComponents components) {
        this.components = components;
    }

    private Principal resolvePrincipal(Map<String, String> headers, String path) {
        String key = or(headers.get("authorization")) + "|" + or(headers.get("cookie")) + "|" + or(headers.get("x-fuchsia-user"));
        if (!key.equals(authKey)) {
            authPrincipal = components.authorizer().authenticate(headers, path);
            authKey = key;
        }
        return authPrincipal;
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) {
        if (!(msg instanceof FullHttpRequest)) {
            ctx.fireChannelRead(msg);
            return;
        }
        FullHttpRequest req = (FullHttpRequest) msg;
        String path = new QueryStringDecoder(req.uri()).path();
        String method = req.method().name();
        Map<String, String> headers = headerMap(req);

        // Fuchsia-owned paths never touch Flink; auth is resolved lazily. Endpoints get the full
        // request so a proxying one can forward it upstream verbatim.
        Request fuchsiaRequest = new Request(method, path, rawQuery(req.uri()), headers, bodyBytes(req));
        HttpResult served = components.api().serve(fuchsiaRequest, () -> resolvePrincipal(headers, path));
        if (served != null) {
            respond(ctx, req, served);
            return;
        }

        Principal principal = resolvePrincipal(headers, path);
        AccessGate.GateDecision decision = components.gate().decide(principal, method, path);
        if (decision instanceof AccessGate.GateDecision.Reject) {
            AccessGate.GateDecision.Reject reject = (AccessGate.GateDecision.Reject) decision;
            respond(ctx, req, Json.error(reject.status(), reject.reason()));
        } else if (decision instanceof AccessGate.GateDecision.Forward) {
            ctx.fireChannelRead(req);
        }
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        log.warn("pipeline error: {}", cause.getMessage());
        ctx.close();
    }

    /** Raw query string (after {@code ?}) from a request URI, or {@code null} when there is none. */
    private static String rawQuery(String uri) {
        int q = uri.indexOf('?');
        return q < 0 ? null : uri.substring(q + 1);
    }

    /** Copy the body without consuming it — {@code getBytes} leaves the reader index untouched so the
     *  request can still be forwarded to Flink. */
    private static byte[] bodyBytes(FullHttpRequest req) {
        ByteBuf content = req.content();
        int len = content.readableBytes();
        byte[] out = new byte[len];
        if (len > 0) {
            content.getBytes(content.readerIndex(), out);
        }
        return out;
    }

    private static Map<String, String> headerMap(FullHttpRequest req) {
        Map<String, String> m = new HashMap<>();
        for (Map.Entry<String, String> e : req.headers()) {
            m.put(e.getKey().toLowerCase(), e.getValue());
        }
        return m;
    }

    /** Write one of our own (non-forwarded) responses straight back to the client. */
    private void respond(ChannelHandlerContext ctx, FullHttpRequest req, HttpResult res) {
        FullHttpResponse resp = new DefaultFullHttpResponse(
                HttpVersion.HTTP_1_1, HttpResponseStatus.valueOf(res.status()), Unpooled.wrappedBuffer(res.body()));
        resp.headers().set(HttpHeaderNames.CONTENT_TYPE, res.contentType());
        // Extra response headers (e.g. a proxied upstream's Set-Cookie / Cache-Control). Set before
        // content-length/connection so our own framing always wins.
        for (Map.Entry<String, String> h : res.headers().entrySet()) {
            resp.headers().set(h.getKey(), h.getValue());
        }
        resp.headers().setInt(HttpHeaderNames.CONTENT_LENGTH, res.body().length);
        boolean keepAlive = HttpUtil.isKeepAlive(req);
        resp.headers().set(HttpHeaderNames.CONNECTION, keepAlive ? HttpHeaderValues.KEEP_ALIVE : HttpHeaderValues.CLOSE);
        ReferenceCountUtil.release(req);
        ChannelFuture future = ctx.writeAndFlush(resp);
        if (!keepAlive) {
            future.addListener(ChannelFutureListener.CLOSE);
        }
    }

    private static String or(String s) {
        return s == null ? "" : s;
    }
}
