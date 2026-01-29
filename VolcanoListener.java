package org.example;

import org.bukkit.ChatColor;
import org.bukkit.Sound;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class VolcanoListener implements Listener {

    private VolcanoEventPlugin plugin;
    private Random random;

    public VolcanoListener() {
        this.plugin = VolcanoEventPlugin.getInstance();
        this.random = new Random();
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        String title = event.getView().getTitle();
        if (title.contains("Хранилище:")) {
            String[] parts = title.split(": ");
            if (parts.length > 1) {
                String rarityName = ChatColor.stripColor(parts[1]);
                Inventory inventory = event.getInventory();

                String rarityKey = null;
                for (ConfigManager.RarityConfig rarity : plugin.getConfigManager().getAllRarityConfigs()) {
                    if (ChatColor.stripColor(rarity.name).equals(rarityName)) {
                        rarityKey = rarity.key;
                        break;
                    }
                }

                if (rarityKey != null) {
                    plugin.getStorageManager().setStorageItems(rarityKey, inventory);
                }
            }
        }
    }

    @EventHandler
    public void onPlayerPickupItem(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player)) {
            return;
        }

        Player player = (Player) event.getEntity();
        Item item = event.getItem();
        ItemStack itemStack = item.getItemStack();

        if (plugin.getVolcanoManager().isVolcanoPrize(itemStack)) {
            event.setCancelled(true);
            item.remove();

            if (item.hasMetadata("real_item")) {
                ItemStack realItem = (ItemStack) item.getMetadata("real_item").get(0).value();
                if (realItem != null) {
                    java.util.HashMap<Integer, ItemStack> leftover = player.getInventory().addItem(realItem.clone());
                    if (!leftover.isEmpty()) {
                        for (ItemStack leftItem : leftover.values()) {
                            player.getWorld().dropItem(player.getLocation(), leftItem);
                        }
                    }

                    player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.5f, 1.0f);
                    player.spawnParticle(org.bukkit.Particle.FIREWORKS_SPARK, player.getLocation(), 10, 0.3, 0.5, 0.3, 0.05);
                }
            } else if (item.hasMetadata("fake_item")) {
                player.playSound(player.getLocation(), Sound.BLOCK_FIRE_EXTINGUISH, 0.3f, 1.0f);
            }
        }
    }

    private String getItemName(ItemStack item) {
        if (item.hasItemMeta() && item.getItemMeta().hasDisplayName()) {
            return item.getItemMeta().getDisplayName();
        }
        String name = item.getType().toString().toLowerCase().replace("_", " ");
        return name.substring(0, 1).toUpperCase() + name.substring(1);
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        plugin.getVolcanoManager().updateBossBarsForPlayer(player);
    }
}