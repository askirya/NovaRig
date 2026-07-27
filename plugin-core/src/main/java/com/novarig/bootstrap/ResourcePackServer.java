package com.novarig.bootstrap;

import com.novarig.notify.SystemNotify;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.concurrent.Executors;
import java.util.logging.Level;

/**
 * Serves NovaRig.zip over HTTP so clients get the pack without an external CDN URL.
 * Clients must reach {@code public-host:port} (open firewall / use public IP).
 */
public final class ResourcePackServer {
    private final JavaPlugin plugin;
    private final SystemNotify notify;
    private com.sun.net.httpserver.HttpServer server;
    private Path zipPath;
    private String sha1Hex = "";
    private String publicUrl = "";

    public ResourcePackServer(JavaPlugin plugin, SystemNotify notify) {
        this.plugin = plugin;
        this.notify = notify;
    }

    public boolean start(NovaRigConfig config) {
        ensurePackFile();
        if (zipPath == null || !Files.isRegularFile(zipPath)) {
            plugin.getLogger().warning("Resource pack zip missing — place NovaRig.zip in plugins/NovaRig/");
            return false;
        }
        try {
            sha1Hex = sha1(zipPath);
        } catch (Exception e) {
            plugin.getLogger().log(Level.WARNING, "sha1 failed", e);
            return false;
        }

        String configuredUrl = config.resourcePackUrl();
        if (configuredUrl != null && !configuredUrl.isBlank()) {
            publicUrl = configuredUrl;
            plugin.getLogger().info("Resource pack URL (config): " + publicUrl + " sha1=" + sha1Hex);
            return true;
        }

        if (!config.resourcePackServe()) {
            return false;
        }

        int port = Math.max(1, config.resourcePackPort());
        try {
            server = com.sun.net.httpserver.HttpServer.create(new InetSocketAddress(port), 0);
            server.createContext("/NovaRig.zip", exchange -> {
                if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                    exchange.sendResponseHeaders(405, -1);
                    exchange.close();
                    return;
                }
                byte[] data = Files.readAllBytes(zipPath);
                exchange.getResponseHeaders().add("Content-Type", "application/zip");
                exchange.getResponseHeaders().add("Content-Disposition", "attachment; filename=\"NovaRig.zip\"");
                exchange.sendResponseHeaders(200, data.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(data);
                }
            });
            server.createContext("/sha1", exchange -> {
                byte[] data = sha1Hex.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "text/plain");
                exchange.sendResponseHeaders(200, data.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(data);
                }
            });
            server.setExecutor(Executors.newCachedThreadPool());
            server.start();
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to start resource-pack HTTP server on " + port, e);
            return false;
        }

        String host = config.resourcePackPublicHost();
        if (host == null || host.isBlank()) {
            String ip = Bukkit.getIp();
            host = (ip == null || ip.isBlank() || ip.equals("0.0.0.0")) ? "127.0.0.1" : ip;
        }
        publicUrl = "http://" + host + ":" + port + "/NovaRig.zip";
        plugin.getLogger().info("Serving resource pack at " + publicUrl + " sha1=" + sha1Hex);
        plugin.getLogger().info("Remote players need this host:port reachable (firewall / public IP).");
        return true;
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
            server = null;
        }
    }

    public boolean available() {
        return publicUrl != null && !publicUrl.isBlank() && sha1Hex != null && !sha1Hex.isBlank();
    }

    public String url() {
        return publicUrl;
    }

    public String sha1() {
        return sha1Hex;
    }

    public Path zipPath() {
        return zipPath;
    }

    private void ensurePackFile() {
        Path data = plugin.getDataFolder().toPath();
        try {
            Files.createDirectories(data);
        } catch (IOException ignored) {
        }
        zipPath = data.resolve("NovaRig.zip");
        if (Files.isRegularFile(zipPath)) {
            return;
        }
        // Prefer bundled resource
        try (InputStream in = plugin.getResource("NovaRig.zip")) {
            if (in != null) {
                Files.copy(in, zipPath);
                plugin.getLogger().info("Extracted bundled NovaRig.zip to " + zipPath);
                return;
            }
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "extract pack", e);
        }
        // Dev fallback: repo path relative to CWD
        Path fallback = Path.of("server", "resource-pack", "NovaRig.zip");
        if (Files.isRegularFile(fallback)) {
            try {
                Files.copy(fallback, zipPath);
                plugin.getLogger().info("Copied dev NovaRig.zip to " + zipPath);
            } catch (IOException e) {
                plugin.getLogger().log(Level.WARNING, "copy pack", e);
            }
        }
    }

    private static String sha1(Path file) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-1");
        md.update(Files.readAllBytes(file));
        return HexFormat.of().formatHex(md.digest());
    }
}
