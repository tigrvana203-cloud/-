package org.example;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityExplodeEvent;

public class VolcanoProtectionListener implements Listener {

    private VolcanoEventPlugin plugin;

    public VolcanoProtectionListener() {
        this.plugin = VolcanoEventPlugin.getInstance();
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onBlockBreak(BlockBreakEvent event) {
        if (event.isCancelled()) return;

        Block block = event.getBlock();
        Location location = block.getLocation();
        Player player = event.getPlayer();

        if (plugin.getVolcanoManager().isLocationProtected(location)) {

            plugin.getVolcanoManager().registerBrokenBlock(location, block);

            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onBlockPlace(BlockPlaceEvent event) {
        if (event.isCancelled()) return;

        Block block = event.getBlock();
        Location location = block.getLocation();
        Player player = event.getPlayer();

        if (plugin.getVolcanoManager().isLocationProtected(location)) {

            plugin.getVolcanoManager().registerPlacedBlock(location);

            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onExplosion(EntityExplodeEvent event) {
        if (event.isCancelled()) return;

        Location explosionLocation = event.getLocation();

        if (plugin.getVolcanoManager().isLocationProtected(explosionLocation)) {
            event.setCancelled(true);
            plugin.getLogger().info("");
        }
    }
}