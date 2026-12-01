package com.volmit.bile.velocity;

import com.google.inject.Inject;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;
import org.slf4j.Logger;

import java.nio.file.Path;

/**
 * The proxy plugin class. Startup and shutdown live in {@link BileVelocityLifecycle}: the packed jar keeps every class
 * this one names outside its compressed runtime, so this class stays small.
 */
@Plugin(id = "biletools", name = "BileTools", version = "@VERSION@",
        description = "Hot reload for proxy plugins", authors = {"VolmitSoftware"})
public final class BileVelocity {
    private final BileVelocityLifecycle lifecycle;

    @Inject
    public BileVelocity(ProxyServer proxy, Logger logger, @DataDirectory Path dataDirectory) {
        lifecycle = new BileVelocityLifecycle(this, proxy, logger, dataDirectory);
    }

    @Subscribe
    public void initialize(ProxyInitializeEvent event) {
        lifecycle.start();
    }

    @Subscribe
    public void shutdown(ProxyShutdownEvent event) {
        lifecycle.stop();
    }

    public VelocityOwnedResources ownedResources() {
        return lifecycle.ownedResources();
    }
}
