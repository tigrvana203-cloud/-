package org.example;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class StorageManager {

    private VolcanoEventPlugin plugin;
    private File storageFile;
    private Map<String, ItemStack[]> storageItems;

    public StorageManager() {
        this.plugin = VolcanoEventPlugin.getInstance();
        this.storageItems = new HashMap<>();
    }

    public void loadStorage() {
        storageFile = new File(plugin.getDataFolder(), "storage.yml");
        if (!storageFile.exists()) {
            try {
                storageFile.createNewFile();

                FileConfiguration config = YamlConfiguration.loadConfiguration(storageFile);
                for (ConfigManager.RarityConfig rarity : plugin.getConfigManager().getAllRarityConfigs()) {
                    config.set(rarity.key + ".items", new ArrayList<>());
                }
                config.save(storageFile);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }


        FileConfiguration config = YamlConfiguration.loadConfiguration(storageFile);
        for (ConfigManager.RarityConfig rarity : plugin.getConfigManager().getAllRarityConfigs()) {
            String rarityKey = rarity.key;
            if (config.contains(rarityKey + ".items")) {
                try {

                    List<?> itemList = config.getList(rarityKey + ".items");
                    if (itemList != null) {
                        ItemStack[] items = new ItemStack[54];
                        int i = 0;
                        for (Object obj : itemList) {
                            if (obj instanceof ItemStack && i < 54) {
                                items[i] = (ItemStack) obj;
                            }
                            i++;
                        }
                        storageItems.put(rarityKey, items);
                    } else {
                        storageItems.put(rarityKey, new ItemStack[54]);
                    }
                } catch (Exception e) {
                    plugin.getLogger().warning("Ошибка загрузки предметов для редкости " + rarityKey + ": " + e.getMessage());
                    storageItems.put(rarityKey, new ItemStack[54]);
                }
            } else {
                storageItems.put(rarityKey, new ItemStack[54]);
            }
        }
    }

    public void saveStorage() {
        try {
            FileConfiguration config = YamlConfiguration.loadConfiguration(storageFile);
            for (Map.Entry<String, ItemStack[]> entry : storageItems.entrySet()) {

                List<ItemStack> itemList = new ArrayList<>();
                for (ItemStack item : entry.getValue()) {
                    if (item != null && !item.getType().isAir()) {
                        itemList.add(item);
                    } else {
                        itemList.add(null);
                    }
                }
                config.set(entry.getKey() + ".items", itemList);
            }
            config.save(storageFile);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public ItemStack[] getStorageItems(String rarity) {

        String rarityKey = rarity;


        if (rarity.contains("§")) {
            String cleanRarity = org.bukkit.ChatColor.stripColor(rarity);
            for (ConfigManager.RarityConfig r : plugin.getConfigManager().getAllRarityConfigs()) {
                if (org.bukkit.ChatColor.stripColor(r.name).equals(cleanRarity)) {
                    rarityKey = r.key;
                    break;
                }
            }
        }

        return storageItems.getOrDefault(rarityKey, new ItemStack[54]);
    }

    public void setStorageItems(String rarity, ItemStack[] items) {

        String rarityKey = findRarityKeyByName(rarity);
        if (rarityKey != null) {
            storageItems.put(rarityKey, items);
            saveStorage();
        }
    }

    public void setStorageItems(String rarity, Inventory inventory) {
        setStorageItems(rarity, inventory.getContents());
    }


    private String findRarityKeyByName(String name) {
        String cleanName = org.bukkit.ChatColor.stripColor(name);
        for (ConfigManager.RarityConfig rarity : plugin.getConfigManager().getAllRarityConfigs()) {
            if (rarity.key.equalsIgnoreCase(cleanName) ||
                    org.bukkit.ChatColor.stripColor(rarity.name).equalsIgnoreCase(cleanName)) {
                return rarity.key;
            }
        }
        return cleanName;
    }


    public Inventory getStorageInventory(String rarity) {
        ItemStack[] items = getStorageItems(rarity);
        Inventory inventory = plugin.getServer().createInventory(null, 54, "Временный инвентарь");
        inventory.setContents(items);
        return inventory;
    }
}