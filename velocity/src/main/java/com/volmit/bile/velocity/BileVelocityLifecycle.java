package com.volmit.bile.velocity;

import com.velocitypowered.api.command.CommandMeta;
import com.velocitypowered.api.plugin.PluginContainer;
import com.velocitypowered.api.proxy.ProxyServer;
import org.slf4j.Logger;

import java.nio.file.Path;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

final class BileVelocityLifecycle {
    private static final String UNKNOWN_VERSION = "unknown";

    private final BileVelocity plugin;
    private final ProxyServer proxy;
    private final Logger logger;
    private final Path dataDirectory;

    private VelocityWatchOrchestrator orchestrator;
    private VelocityOwnedResources ownedResources;

    BileVelocityLifecycle(BileVelocity plugin, ProxyServer proxy, Logger logger, Path dataDirectory) {
        this.plugin = plugin;
        this.proxy = Objects.requireNonNull(proxy, "proxy");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.dataDirectory = Objects.requireNonNull(dataDirectory, "dataDirectory");
    }

    void start() {
        VelocityWatchOrchestrator started = null;
        try {
            VelocityConfig config = VelocityConfig.load(dataDirectory.resolve("biletools.json"), logger);
            ProxyInternals internals = ProxyInternals.resolve(proxy, logger);
            reportCapabilities(internals.report());

            VelocityPluginHotloader hotloader = new VelocityPluginHotloader(proxy, logger, dataDirectory, plugin,
                    internals, new HotloadOptions(config.healthCheck(), config.logTimings(), config.archivePlugins(),
                    Duration.ofSeconds(config.lifecycleTimeoutSeconds())));
            ownedResources = hotloader.ownedResources();
            ProxyMessages messages = new ProxyMessages(proxy, logger, config.notifyPlayers());
            Path pluginsDirectory = dataDirectory.toAbsolutePath().normalize().getParent();
            started = new VelocityWatchOrchestrator(proxy, plugin, logger, pluginsDirectory, dataDirectory, config,
                    hotloader, messages);
            if (config.watcherEnabled()) {
                started.start();
            } else {
                logger.info("Automatic proxy plugin watching is disabled; use /bile to load, unload and reload.");
            }

            CommandMeta meta = proxy.getCommandManager().metaBuilder("biletools").aliases("bile").plugin(plugin).build();
            proxy.getCommandManager().register(meta,
                    new BileVelocityCommand(started, hotloader, messages, pluginsDirectory, version()));
            orchestrator = started;
        } catch (Throwable throwable) {
            if (started != null) {
                started.close();
            }
            orchestrator = null;
            logger.error("BileTools proxy support failed to start; the plugin stays inert", throwable);
        }
    }

    void stop() {
        VelocityWatchOrchestrator current = orchestrator;
        orchestrator = null;
        if (current == null) {
            return;
        }
        try {
            current.close();
            VelocityWatchOrchestrator.OrchestratorSnapshot snapshot = current.snapshot();
            logger.info("BileTools proxy support stopped ({} watched jars, {} reloads)",
                    snapshot.watchedJars(), snapshot.reloadsTotal());
        } catch (RuntimeException exception) {
            logger.error("BileTools proxy support did not stop cleanly", exception);
        }
    }

    VelocityOwnedResources ownedResources() {
        return Objects.requireNonNull(ownedResources, "BileTools has not initialized");
    }

    private void reportCapabilities(ProxyCapabilityReport report) {
        if (report.supportsLoad() && report.supportsUnload()) {
            logger.info(report.summary());
            return;
        }
        logger.warn(report.summary());
        for (String note : report.notes()) {
            logger.warn("Proxy internals: {}", note);
        }
    }

    private String version() {
        Optional<PluginContainer> container = proxy.getPluginManager().fromInstance(plugin);
        if (container.isEmpty()) {
            return UNKNOWN_VERSION;
        }
        return container.get().getDescription().getVersion().orElse(UNKNOWN_VERSION);
    }
}
