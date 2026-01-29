package org.example;

import org.bukkit.plugin.java.JavaPlugin;
import java.io.File;
import java.io.PrintWriter;

public class VolcanoEventPlugin extends JavaPlugin {

    private static VolcanoEventPlugin instance;
    private VolcanoManager volcanoManager;
    private ConfigManager configManager;
    private StorageManager storageManager;

    @Override
    public void onEnable() {
        instance = this;

        try {

            getDataFolder().mkdirs();

            createConfigs();

            this.configManager = new ConfigManager();
            this.storageManager = new StorageManager();
            this.volcanoManager = new VolcanoManager();

            configManager.loadConfigs();
            storageManager.loadStorage();

            getCommand("vulkanevent").setExecutor(new VolcanoCommand());
            getCommand("vulkanevent").setTabCompleter(new VolcanoCommand());
            getCommand("events").setExecutor(new EventsCommand());
            getServer().getPluginManager().registerEvents(new VolcanoListener(), this);
            getServer().getPluginManager().registerEvents(new VolcanoProtectionListener(), this);

            volcanoManager.startScheduler();

            getLogger().info("§a===================================");
            getLogger().info("§aVolcanoEvent v" + getDescription().getVersion());
            getLogger().info("§aПлагин успешно запущен!");
            getLogger().info("§a===================================");

        } catch (Exception e) {
            getLogger().severe("Ошибка при запуске плагина: " + e.getMessage());
            e.printStackTrace();
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    @Override
    public void onDisable() {
        if (volcanoManager != null) {
            volcanoManager.stopScheduler();
        }

        if (storageManager != null) {
            storageManager.saveStorage();
        }

        getLogger().info("§cVolcanoEvent плагин отключен!");
    }

    private void createConfigs() {
        try {

            File volcanoesFile = new File(getDataFolder(), "volcanoes.yml");
            if (!volcanoesFile.exists()) {
                PrintWriter writer = new PrintWriter(volcanoesFile);
                writer.println("# VolcanoEvent - Конфигурация вулканов");
                writer.println("# ВСЕ вулканы генерируются встроенным строителем");
                writer.println("# WorldEdit НЕ требуется!");
                writer.println();
                writer.println("# Обычный вулкан");
                writer.println("common-volcano:");
                writer.println("  name: \"Вулкан обычный\"");
                writer.println("  rarity: \"common\"");
                writer.println("  size: 22");
                writer.println("  eruption-duration: 30");
                writer.println("  warning-time: 180");
                writer.println();
                writer.println("# Необычный вулкан");
                writer.println("uncommon-volcano:");
                writer.println("  name: \"Вулкан необычный\"");
                writer.println("  rarity: \"uncommon\"");
                writer.println("  size: 25");
                writer.println("  eruption-duration: 45");
                writer.println("  warning-time: 240");
                writer.println();
                writer.println("# Эпический вулкан");
                writer.println("epic-volcano:");
                writer.println("  name: \"Вулкан эпический\"");
                writer.println("  rarity: \"epic\"");
                writer.println("  size: 28");
                writer.println("  eruption-duration: 60");
                writer.println("  warning-time: 300");
                writer.println();
                writer.println("# Легендарный вулкан");
                writer.println("legendary-volcano:");
                writer.println("  name: \"Вулкан легендарный\"");
                writer.println("  rarity: \"legendary\"");
                writer.println("  size: 32");
                writer.println("  eruption-duration: 90");
                writer.println("  warning-time: 360");
                writer.close();
                getLogger().info("Создан volcanoes.yml для встроенной генерации");
            }


            File rarityFile = new File(getDataFolder(), "rarity.yml");
            if (!rarityFile.exists()) {
                PrintWriter writer = new PrintWriter(rarityFile);
                writer.println("# VolcanoEvent - Конфигурация редкостей");
                writer.println();
                writer.println("common:");
                writer.println("  name: \"§fОбычный\"");
                writer.println("  weight: 40");
                writer.println("  cooldown: 900");
                writer.println("  color: \"§f\"");
                writer.println("  broadcast: true");
                writer.println();
                writer.println("uncommon:");
                writer.println("  name: \"§aНеобычный\"");
                writer.println("  weight: 30");
                writer.println("  cooldown: 1800");
                writer.println("  color: \"§a\"");
                writer.println("  broadcast: true");
                writer.println();
                writer.println("epic:");
                writer.println("  name: \"§5Эпический\"");
                writer.println("  weight: 20");
                writer.println("  cooldown: 3600");
                writer.println("  color: \"§5\"");
                writer.println("  broadcast: true");
                writer.println();
                writer.println("legendary:");
                writer.println("  name: \"§6Легендарный\"");
                writer.println("  weight: 10");
                writer.println("  cooldown: 7200");
                writer.println("  color: \"§6\"");
                writer.println("  broadcast: true");
                writer.close();
                getLogger().info("Создан rarity.yml");
            }

            saveDefaultConfig();

        } catch (Exception e) {
            getLogger().warning("Ошибка при создании конфигов: " + e.getMessage());
        }
    }

    public static VolcanoEventPlugin getInstance() {
        return instance;
    }

    public VolcanoManager getVolcanoManager() {
        return volcanoManager;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public StorageManager getStorageManager() {
        return storageManager;
    }
}