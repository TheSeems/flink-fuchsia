package me.theseems.fuchsia.server;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** Serves the bundled Svelte SPA from the classpath (web/). Missing files 404 (no index.html fallback). */
public final class StaticFiles {

    private static final String BASE = "web";

    private StaticFiles() {
    }

    /** True for paths the SPA owns; everything else is left to Flink's own routes. */
    public static boolean owns(String path) {
        return path.equals("/") ||
            path.equals("/index.html") ||
            path.startsWith("/assets/") ||
            path.equals("/favicon.ico") ||
            path.equals("/vite.svg");
    }

    public static HttpResult serve(String path) {
        String p = path.startsWith("/") ? path.substring(1) : path;
        if (p.isEmpty()) {
            p = "index.html"; // the document request ("/") is the SPA shell
        }
        if (p.contains("..")) {
            return HttpResult.of(400, "text/plain", "bad path".getBytes(StandardCharsets.UTF_8));
        }
        byte[] direct = read(BASE + "/" + p);
        if (direct != null) {
            return HttpResult.of(200, contentType(p), direct);
        }
        // A missing file 404s — we must NOT fall back to index.html for an asset, or the browser gets the
        // SPA shell (HTML) for a .css/.js and silently "becomes" the app (e.g. lands on /overview). The app
        // uses hash routing, so the only document path is "/" → index.html, served directly above.
        String body = p.equals("index.html") ? "Fuchsia UI assets not bundled" : "not found: " + path;
        return HttpResult.of(404, "text/plain", body.getBytes(StandardCharsets.UTF_8));
    }

    /** Try the resource on both the class's own loader and the thread-context loader (Flink may differ). */
    private static byte[] read(String name) {
        for (ClassLoader cl : new ClassLoader[] {
                StaticFiles.class.getClassLoader(), Thread.currentThread().getContextClassLoader()}) {
            if (cl == null) {
                continue;
            }
            try (InputStream in = cl.getResourceAsStream(name)) {
                if (in != null) {
                    return in.readAllBytes();
                }
            } catch (IOException ignored) {
                // fall through to the next loader / null
            }
        }
        return null;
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
