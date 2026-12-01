package com.volmit.bile;

import art.arcane.volmlib.integration.ReloadAware;
import io.github.slimjar.app.builder.SpigotApplicationBuilder;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.concurrent.CompletionStage;

/**
 * The plugin class. Startup and shutdown live in {@link BileToolsLifecycle}: the packed jar keeps every class this one
 * names outside its compressed runtime, so this class stays small.
 */
public class BileTools extends JavaPlugin implements ReloadAware {
    public static BileTools bile;

    private final BileToolsLifecycle lifecycle;

    public BileTools() {
        getLogger().info("Loading libraries...");
        new SpigotApplicationBuilder(this).build();
        getLogger().info("Libraries loaded.");
        lifecycle = new BileToolsLifecycle(this);
    }

    public BileToolsLifecycle lifecycle() {
        return lifecycle;
    }

    File runtimeArchive() {
        return getFile();
    }

    @Override
    public void onEnable() {
        lifecycle.enable();
    }

    @Override
    public void onDisable() {
        lifecycle.disable();
    }

    @Override
    public CompletionStage<Void> commitReload(ReloadAware.PreUnloadReason reason) {
        return lifecycle.commitReload(reason);
    }
}
