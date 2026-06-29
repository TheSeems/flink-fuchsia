package me.theseems.fuchsia.server;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** Serves the bundled Svelte SPA from the classpath (web/), with SPA fallback to index.html. */
public final class StaticFiles {

    private static final String BASE = "web";

    private StaticFiles() {
    }

    /** True for paths the SPA owns; everything else is left to Flink's own routes. */
    public static boolean owns(String path) {
        return path.equals("/") || path.equals("/index.html") || path.startsWith("/assets/")
                || path.equals("/favicon.ico") || path.equals("/vite.svg");
    }

    public static HttpResult serve(String path) {
        String p = path.startsWith("/") ? path.substring(1) : path;
        if (p.isEmpty()) {
            p = "index.html";
        }
        if (p.contains("..")) {
            return new HttpResult(400, "text/plain", "bad path".getBytes(StandardCharsets.UTF_8));
        }
        byte[] direct = read(BASE + "/" + p);
        if (direct != null) {
            return new HttpResult(200, contentType(p), direct);
        }
        byte[] index = read(BASE + "/index.html");
        if (index == null) {
            return new HttpResult(404, "text/plain", "Fuchsia UI assets not bundled".getBytes(StandardCharsets.UTF_8));
        }
        return new HttpResult(200, "text/html; charset=utf-8", index);
    }

    private static byte[] read(String name) {
        try (InputStream in = StaticFiles.class.getClassLoader().getResourceAsStream(name)) {
            return in == null ? null : in.readAllBytes();
        } catch (IOException e) {
            return null;
        }
    }

    public static String contentType(String path) {
        int dot = path.lastIndexOf('.');
        String ext = dot < 0 ? "" : path.substring(dot + 1);
        switch (ext) {
            case "html":
                return "text/html; charset=utf-8";
            case "js":
            case "mjs":
                return "text/javascript; charset=utf-8";
            case "css":
                return "text/css; charset=utf-8";
            case "json":
                return "application/json";
            case "svg":
                return "image/svg+xml";
            case "png":
                return "image/png";
            case "woff2":
                return "font/woff2";
            case "woff":
                return "font/woff";
            case "ico":
                return "image/x-icon";
            default:
                return "application/octet-stream";
        }
    }
}
