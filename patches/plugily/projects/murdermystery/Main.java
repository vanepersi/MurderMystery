/*
 * MurderMystery - Find the murderer, kill him and survive!
 * Copyright (c) 2022  Plugily Projects - maintained by Tigerpanzer_02 and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Genesiverse Club patch: GenesiCore/games data-folder redirect on Paper 26.1.2+.
 */

package plugily.projects.murdermystery;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.TestOnly;
import plugily.projects.murdermystery.arena.Arena;
import plugily.projects.murdermystery.arena.ArenaEvents;
import plugily.projects.murdermystery.arena.ArenaManager;
import plugily.projects.murdermystery.arena.ArenaRegistry;
import plugily.projects.murdermystery.arena.ArenaUtils;
import plugily.projects.murdermystery.arena.special.SpecialBlockEvents;
import plugily.projects.murdermystery.arena.special.mysterypotion.MysteryPotionRegistry;
import plugily.projects.murdermystery.arena.special.pray.PrayerRegistry;
import plugily.projects.murdermystery.boot.AdditionalValueInitializer;
import plugily.projects.murdermystery.boot.MessageInitializer;
import plugily.projects.murdermystery.boot.PlaceholderInitializer;
import plugily.projects.murdermystery.commands.arguments.ArgumentsRegistry;
import plugily.projects.murdermystery.events.PluginEvents;
import plugily.projects.murdermystery.handlers.CorpseHandler;
import plugily.projects.murdermystery.handlers.lastwords.LastWordsManager;
import plugily.projects.murdermystery.handlers.setup.SetupCategoryManager;
import plugily.projects.murdermystery.handlers.skins.sword.SwordSkinManager;
import plugily.projects.murdermystery.handlers.trails.BowTrailsHandler;
import plugily.projects.murdermystery.handlers.trails.TrailsManager;
import plugily.projects.murdermystery.minigamesbox.classic.PluginMain;
import plugily.projects.murdermystery.minigamesbox.classic.handlers.setup.SetupInventory;
import plugily.projects.murdermystery.minigamesbox.classic.handlers.setup.categories.PluginSetupCategoryManager;
import plugily.projects.murdermystery.minigamesbox.classic.utils.services.metrics.Metrics;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.logging.Level;

public class Main extends PluginMain {
    private ArenaRegistry arenaRegistry;
    private ArenaManager arenaManager;
    private ArgumentsRegistry argumentsRegistry;
    private LastWordsManager lastWordsManager;
    private TrailsManager trailsManager;
    private SwordSkinManager swordSkinManager;
    private HookManager hookManager;
    private CorpseHandler corpseHandler;

    @TestOnly
    public Main() {
    }

    /**
     * Redirect data to {@code plugins/GenesiCore/games/MurderMystery/} before MiniGamesBox
     * writes configs in {@code onEnable()}.
     */
    @Override
    public void onLoad() {
        installGenesiGamesDataFolder();
    }

    private void installGenesiGamesDataFolder() {
        try {
            Class<?> gamesDataFolder = Class.forName("dev.genesi.games.GamesDataFolder");
            Method install = gamesDataFolder.getMethod("install", JavaPlugin.class);
            install.invoke(null, this);
            getLogger().info("Data folder → " + getDataFolder().getAbsolutePath());
            return;
        } catch (ClassNotFoundException ignored) {
            // GenesiGamesApi not on classpath yet — fall back to reflection.
        } catch (ReflectiveOperationException e) {
            getLogger().log(Level.WARNING, "GamesDataFolder.install failed; using fallback redirect", e);
        }

        Plugin core = Bukkit.getPluginManager().getPlugin("GenesiCore");
        File genesiCore = core != null ? core.getDataFolder() : new File("plugins", "GenesiCore");
        File target = new File(new File(genesiCore, "games"), getName());
        //noinspection ResultOfMethodCallIgnored
        target.mkdirs();
        try {
            Field field = JavaPlugin.class.getDeclaredField("dataFolder");
            field.setAccessible(true);
            field.set(this, target);
            getLogger().info("Data folder (fallback) → " + target.getAbsolutePath());
        } catch (ReflectiveOperationException e) {
            getLogger().log(Level.SEVERE,
                    "Failed to redirect MurderMystery data folder to " + target.getAbsolutePath(), e);
        }
    }

    @Override
    public void onEnable() {
        long start = System.currentTimeMillis();
        // Ensure redirect even if onLoad was skipped by a loader quirk.
        if (!getDataFolder().getAbsolutePath().replace('\\', '/').contains("/GenesiCore/games/")) {
            installGenesiGamesDataFolder();
        }
        MessageInitializer messageInitializer = new MessageInitializer(this);
        super.onEnable();
        this.getDebugger().debug("[System] [Plugin] Initialization start");
        this.arenaRegistry = new ArenaRegistry(this);
        new PlaceholderInitializer(this);
        messageInitializer.registerMessages();
        new AdditionalValueInitializer(this);
        this.initializePluginClasses();
        if (this.getConfigPreferences().getOption("HIDE_NAMETAGS")) {
            this.getServer().getScheduler().scheduleSyncRepeatingTask((Plugin) this,
                    () -> this.getServer().getOnlinePlayers().forEach(ArenaUtils::updateNameTagsVisibility),
                    60L, 140L);
        }
        this.getDebugger().debug("Full {0} plugin enabled", this.getName());
        this.getDebugger().debug("[System] [Plugin] Initialization finished took {0}ms",
                System.currentTimeMillis() - start);
    }

    public void initializePluginClasses() {
        this.addFileName("lastwords");
        this.addFileName("powerups");
        this.addFileName("skins");
        this.addFileName("special_blocks");
        this.addFileName("trails");
        Arena.init(this);
        ArenaUtils.init(this);
        new ArenaEvents(this);
        this.arenaManager = new ArenaManager(this);
        this.arenaRegistry.registerArenas();
        this.getSignManager().loadSigns();
        this.getSignManager().updateSigns();
        this.argumentsRegistry = new ArgumentsRegistry(this);
        this.lastWordsManager = new LastWordsManager(this);
        new BowTrailsHandler(this);
        MysteryPotionRegistry.init(this);
        PrayerRegistry.init(this);
        new SpecialBlockEvents(this);
        this.trailsManager = new TrailsManager(this);
        this.hookManager = new HookManager(this);
        this.corpseHandler = new CorpseHandler(this);
        this.swordSkinManager = new SwordSkinManager(this);
        new PluginEvents(this);
        this.addPluginMetrics();
    }

    private void addPluginMetrics() {
        this.getMetrics().addCustomChart(new Metrics.SimplePie("hooked_addons", () -> {
            if (this.getServer().getPluginManager().getPlugin("MurderMystery-Extension") != null) {
                return "Extension";
            }
            return "None";
        }));
    }

    @Override
    public ArenaRegistry getArenaRegistry() {
        return this.arenaRegistry;
    }

    @Override
    public ArgumentsRegistry getArgumentsRegistry() {
        return this.argumentsRegistry;
    }

    @Override
    public ArenaManager getArenaManager() {
        return this.arenaManager;
    }

    public LastWordsManager getLastWordsManager() {
        return this.lastWordsManager;
    }

    public TrailsManager getTrailsManager() {
        return this.trailsManager;
    }

    public SwordSkinManager getSwordSkinManager() {
        return this.swordSkinManager;
    }

    public HookManager getHookManager() {
        return this.hookManager;
    }

    public CorpseHandler getCorpseHandler() {
        return this.corpseHandler;
    }

    @Override
    public PluginSetupCategoryManager getSetupCategoryManager(SetupInventory setupInventory) {
        return new SetupCategoryManager(setupInventory);
    }
}
