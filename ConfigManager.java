package org.example;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class ConfigManager {

    private VolcanoEventPlugin plugin;
    private FileConfiguration mainConfig;
    private FileConfiguration volcanoesConfig;
    private FileConfiguration rarityConfig;

    private Map<String, VolcanoConfig> volcanoConfigs;
    private Map<String, RarityConfig> rarityConfigs;

    public ConfigManager() {
        this.plugin = VolcanoEventPlugin.getInstance();
        this.volcanoConfigs = new HashMap<>();
        this.rarityConfigs = new HashMap<>();
    }

    public void loadConfigs() {

        plugin.getDataFolder().mkdirs();


        plugin.saveDefaultConfig();
        mainConfig = plugin.getConfig();

        try {
            loadRarityConfig();
            loadVolcanoesConfig();

            validateRarityVolcanoMapping();

        } catch (Exception e) {
            plugin.getLogger().severe("Ошибка загрузки конфигураций: " + e.getMessage());
            e.printStackTrace();
        }

        plugin.getLogger().info("Загружено вулканов: " + volcanoConfigs.size());
        plugin.getLogger().info("Загружено редкостей: " + rarityConfigs.size());


        for (VolcanoConfig config : volcanoConfigs.values()) {
            plugin.getLogger().info("Вулкан: " + config.key + " -> редкость: " + config.rarity);
        }
    }

    private void loadVolcanoesConfig() {
        File file = new File(plugin.getDataFolder(), "volcanoes.yml");
        if (!file.exists()) {
            plugin.getLogger().warning("Файл volcanoes.yml не найден! Создаем новый...");
            createDefaultVolcanoesConfig(file);
            return;
        }

        try {
            volcanoesConfig = YamlConfiguration.loadConfiguration(file);
            volcanoConfigs.clear();

            for (String key : volcanoesConfig.getKeys(false)) {
                ConfigurationSection section = volcanoesConfig.getConfigurationSection(key);
                if (section != null) {
                    VolcanoConfig config = new VolcanoConfig();
                    config.key = key;
                    config.name = section.getString("name", key);
                    config.size = section.getInt("size", 15);
                    config.eruptionDuration = section.getInt("eruption-duration", 30);
                    config.warningTime = section.getInt("warning-time", 180);


                    config.rarity = section.getString("rarity", "common");


                    if (!rarityConfigs.containsKey(config.rarity)) {
                        plugin.getLogger().warning("Вулкан " + config.key + " имеет неизвестную редкость: " + config.rarity + ". Устанавливаем common.");
                        config.rarity = "common";
                    }

                    volcanoConfigs.put(key, config);
                    plugin.getLogger().info("✓ Загружен вулкан: " + config.key + " -> редкость: " + config.rarity);
                }
            }
        } catch (Exception e) {
            plugin.getLogger().severe("Ошибка загрузки volcanoes.yml: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void createDefaultVolcanoesConfig(File file) {
        try {
            file.createNewFile();
            FileConfiguration config = YamlConfiguration.loadConfiguration(file);

            config.set("small-volcano.name", "Маленький вулкан");
            config.set("small-volcano.rarity", "common");
            config.set("small-volcano.size", 15);
            config.set("small-volcano.eruption-duration", 30);
            config.set("small-volcano.warning-time", 180);

            config.set("uncommon-volcano.name", "Необычный вулкан");
            config.set("uncommon-volcano.rarity", "uncommon");
            config.set("uncommon-volcano.size", 20);
            config.set("uncommon-volcano.eruption-duration", 40);
            config.set("uncommon-volcano.warning-time", 240);

            config.set("epic-volcano.name", "Эпический вулкан");
            config.set("epic-volcano.rarity", "epic");
            config.set("epic-volcano.size", 25);
            config.set("epic-volcano.eruption-duration", 45);
            config.set("epic-volcano.warning-time", 240);

            config.set("legendary-volcano.name", "Легендарный вулкан");
            config.set("legendary-volcano.rarity", "legendary");
            config.set("legendary-volcano.size", 30);
            config.set("legendary-volcano.eruption-duration", 60);
            config.set("legendary-volcano.warning-time", 300);

            config.save(file);
            plugin.getLogger().info("Создан файл volcanoes.yml с настройками по умолчанию");

        } catch (IOException e) {
            plugin.getLogger().severe("Не удалось создать volcanoes.yml: " + e.getMessage());
        }
    }

    private void loadRarityConfig() {
        File file = new File(plugin.getDataFolder(), "rarity.yml");
        if (!file.exists()) {
            plugin.getLogger().warning("Файл rarity.yml не найден! Создаем новый...");
            createDefaultRarityConfig(file);
            return;
        }

        try {
            rarityConfig = YamlConfiguration.loadConfiguration(file);
            rarityConfigs.clear();

            for (String key : rarityConfig.getKeys(false)) {
                ConfigurationSection section = rarityConfig.getConfigurationSection(key);
                if (section != null) {
                    RarityConfig config = new RarityConfig();
                    config.key = key;
                    config.name = section.getString("name", key);
                    config.weight = section.getInt("weight", 1);
                    config.cooldown = section.getInt("cooldown", 1200);
                    config.color = section.getString("color", "§f");
                    config.broadcast = section.getBoolean("broadcast", true);

                    rarityConfigs.put(key, config);
                }
            }
        } catch (Exception e) {
            plugin.getLogger().severe("Ошибка загрузки rarity.yml: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void createDefaultRarityConfig(File file) {
        try {
            file.createNewFile();
            FileConfiguration config = YamlConfiguration.loadConfiguration(file);

            config.set("common.name", "§fОбычный");
            config.set("common.weight", 40);
            config.set("common.cooldown", 900);
            config.set("common.color", "§f");
            config.set("common.broadcast", true);

            config.set("uncommon.name", "§aНеобычный");
            config.set("uncommon.weight", 30);
            config.set("uncommon.cooldown", 1800);
            config.set("uncommon.color", "§a");
            config.set("uncommon.broadcast", true);

            config.set("epic.name", "§5Эпический");
            config.set("epic.weight", 20);
            config.set("epic.cooldown", 3600);
            config.set("epic.color", "§5");
            config.set("epic.broadcast", true);

            config.set("legendary.name", "§6Легендарный");
            config.set("legendary.weight", 10);
            config.set("legendary.cooldown", 7200);
            config.set("legendary.color", "§6");
            config.set("legendary.broadcast", true);

            config.save(file);
            plugin.getLogger().info("Создан файл rarity.yml с настройками по умолчанию");

        } catch (IOException e) {
            plugin.getLogger().severe("Не удалось создать rarity.yml: " + e.getMessage());
        }
    }

    private void validateRarityVolcanoMapping() {
        plugin.getLogger().info("=== Проверка соответствия редкостей и вулканов ===");


        for (String rarityKey : rarityConfigs.keySet()) {
            boolean hasVolcano = false;
            List<String> volcanoNames = new ArrayList<>();

            for (VolcanoConfig volcano : volcanoConfigs.values()) {
                if (volcano.rarity.equalsIgnoreCase(rarityKey)) {
                    hasVolcano = true;
                    volcanoNames.add(volcano.name);
                }
            }

            if (hasVolcano) {
                plugin.getLogger().info("Редкость " + rarityKey + ": OK (" + volcanoNames.size() + " вулканов: " + String.join(", ", volcanoNames) + ")");
            } else {
                plugin.getLogger().warning("Редкость " + rarityKey + ": НЕТ ВУЛКАНОВ! Создайте вулкан с редкостью " + rarityKey + " в volcanoes.yml");
            }
        }

        for (VolcanoConfig volcano : volcanoConfigs.values()) {
            if (!rarityConfigs.containsKey(volcano.rarity)) {
                plugin.getLogger().warning("Вулкан " + volcano.name + " имеет неизвестную редкость: " + volcano.rarity);
            }
        }

        plugin.getLogger().info("=== Проверка завершена ===");
    }

    public VolcanoConfig getVolcanoConfig(String name) {
        return volcanoConfigs.get(name);
    }

    public RarityConfig getRarityConfig(String name) {
        return rarityConfigs.get(name);
    }

    public Collection<VolcanoConfig> getAllVolcanoConfigs() {
        return volcanoConfigs.values();
    }

    public Collection<RarityConfig> getAllRarityConfigs() {
        return rarityConfigs.values();
    }

    public String getRandomRarity() {
        if (rarityConfigs.isEmpty()) {
            return "common";
        }

        List<String> rarities = new ArrayList<>();
        List<Integer> weights = new ArrayList<>();

        for (Map.Entry<String, RarityConfig> entry : rarityConfigs.entrySet()) {
            // Проверяем, есть ли вулканы для этой редкости
            boolean hasVolcano = false;
            for (VolcanoConfig volcano : volcanoConfigs.values()) {
                if (volcano.rarity.equalsIgnoreCase(entry.getKey())) {
                    hasVolcano = true;
                    break;
                }
            }

            if (hasVolcano && entry.getValue().weight > 0) {
                rarities.add(entry.getKey());
                weights.add(entry.getValue().weight);
            }
        }

        if (rarities.isEmpty()) {
            plugin.getLogger().warning("Нет редкостей с вулканами! Возвращаем common");
            return "common";
        }

        int totalWeight = weights.stream().mapToInt(Integer::intValue).sum();
        int random = new Random().nextInt(totalWeight);
        int current = 0;

        for (int i = 0; i < rarities.size(); i++) {
            current += weights.get(i);
            if (random < current) {
                return rarities.get(i);
            }
        }

        return rarities.get(0);
    }

    public VolcanoConfig getVolcanoByRarity(String rarity) {

        List<VolcanoConfig> matchingVolcanoes = new ArrayList<>();

        for (VolcanoConfig volcano : volcanoConfigs.values()) {
            if (volcano.rarity.equalsIgnoreCase(rarity)) {
                matchingVolcanoes.add(volcano);
            }
        }

        if (!matchingVolcanoes.isEmpty()) {

            return matchingVolcanoes.get(new Random().nextInt(matchingVolcanoes.size()));
        }


        plugin.getLogger().warning("Не найден вулкан для редкости " + rarity + ". Ищем любой доступный...");

        if (!volcanoConfigs.isEmpty()) {

            VolcanoConfig firstVolcano = volcanoConfigs.values().iterator().next();
            plugin.getLogger().warning("Используем вулкан " + firstVolcano.name + " (редкость: " + firstVolcano.rarity + ")");
            return firstVolcano;
        }

        plugin.getLogger().severe("Нет доступных вулканов!");
        return null;
    }


    public static class VolcanoConfig {
        public String key;
        public String name;
        public String rarity;
        public int size;
        public int eruptionDuration;
        public int warningTime;
    }

    public static class RarityConfig {
        public String key;
        public String name;
        public int weight;
        public int cooldown; // в секундах
        public String color;
        public boolean broadcast;
    }
}