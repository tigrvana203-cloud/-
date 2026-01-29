package org.example;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.RespawnAnchor;
import java.util.List;
import java.util.Random;

public class VolcanoBuilder {

    private static VolcanoEventPlugin plugin = VolcanoEventPlugin.getInstance();
    private static final Random random = new Random();

    public static Location buildVolcano(World world, Location center, String rarity, float scale) {

        int radius = (int) (10 * scale);
        int height = (int) (8 * scale);
        int baseY = center.getBlockY() - 1;

        return buildRealCraterVolcano(world, center.getBlockX(), baseY, center.getBlockZ(), radius, height, rarity);
    }

    private static Location buildRealCraterVolcano(World world, int x, int y, int z, int radius, int height, String rarity) {
        double lavaAngle = Math.PI / 2;


        for (int dy = 0; dy <= height; dy++) {
            double progress = (double) dy / height;

            int currentRadius = (int) (radius * Math.sqrt(1.0 - Math.pow(progress, 2.0) * 0.8));

            for (int dx = -currentRadius; dx <= currentRadius; dx++) {
                for (int dz = -currentRadius; dz <= currentRadius; dz++) {
                    double dist = Math.sqrt(dx * dx + dz * dz);
                    if (dist > currentRadius) continue;

                    Block block = world.getBlockAt(x + dx, y + dy, z + dz);


                    double currentAngle = Math.atan2(dz, dx);
                    double angleDiff = Math.abs(currentAngle - lavaAngle);
                    if (angleDiff > Math.PI) angleDiff = 2 * Math.PI - angleDiff;

                    if (angleDiff < 0.4 && dist > radius * 0.3) {
                        block.setType(Material.MAGMA_BLOCK, false);

                        if (dy < height) {
                            Block above = block.getRelative(0, 1, 0);
                            if (angleDiff < 0.15) {
                                above.setType(Material.YELLOW_STAINED_GLASS, false);
                            } else {
                                above.setType(Material.ORANGE_STAINED_GLASS, false);
                            }
                        }
                    } else {
                        block.setType(getVoxelMaterial(rarity), false);
                    }
                }
            }
        }


        int craterRadius = radius / 2;
        int craterDepth = 4;

        for (int dx = -craterRadius; dx <= craterRadius; dx++) {
            for (int dz = -craterRadius; dz <= craterRadius; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz);
                if (dist <= craterRadius) {

                    for (int dy = 0; dy < craterDepth; dy++) {
                        Block b = world.getBlockAt(x + dx, y + height - dy, z + dz);

                        if (dy == craterDepth - 1) {

                            b.setType(Material.MAGMA_BLOCK, false);
                        } else if (dy == craterDepth - 2) {

                            b.setType(Material.LAVA, false);
                        } else {

                            b.setType(Material.AIR, false);
                        }
                    }
                }
            }
        }

        // ЭТАП 3: Ставим Якорь в центр кратера
        Location anchorLoc = new Location(world, x, y + height - craterDepth + 2, z);
        Block anchorBlock = anchorLoc.getBlock();
        anchorBlock.setType(Material.RESPAWN_ANCHOR, false);

        if (anchorBlock.getBlockData() instanceof RespawnAnchor) {
            RespawnAnchor ra = (RespawnAnchor) anchorBlock.getBlockData();
            ra.setCharges(4);
            anchorBlock.setBlockData(ra, false);
        }

        return anchorLoc.add(0.5, 1, 0.5);
    }

    private static Material getVoxelMaterial(String rarity) {
        double r = random.nextDouble();
        if (rarity.equalsIgnoreCase("legendary") && r < 0.1) return Material.CRYING_OBSIDIAN;
        if (r < 0.5) return Material.OBSIDIAN;
        if (r < 0.8) return Material.COBBLESTONE;
        return Material.STONE;
    }

    public static void removeVolcanoAndRestoreBlocks(World world, Location center, List<VolcanoManager.CustomBlockData> originalBlocks) {

        // 1. Очищаем область вулкана
        int clearRadius = 20;
        for (int dx = -clearRadius; dx <= clearRadius; dx++) {
            for (int dy = -5; dy <= 20; dy++) {
                for (int dz = -clearRadius; dz <= clearRadius; dz++) {
                    Location loc = center.clone().add(dx, dy, dz);
                    Block block = loc.getBlock();
                    if (block != null) {
                        block.setType(Material.AIR, false);
                    }
                }
            }
        }

        // 2. Восстанавливаем оригинальные блоки
        int restored = 0;
        int failed = 0;

        for (VolcanoManager.CustomBlockData data : originalBlocks) {
            try {
                if (data.location != null &&
                        data.location.getWorld() != null &&
                        data.location.getWorld().equals(world)) {

                    Block block = data.location.getBlock();

                    // Восстанавливаем материал
                    block.setType(data.material, false);

                    // Восстанавливаем данные блока если есть
                    if (data.blockData != null) {
                        try {
                            block.setBlockData(data.blockData, false);
                        } catch (Exception e) {
                            // Игнорируем ошибки данных блоков
                            plugin.getLogger().warning("Не удалось восстановить данные блока на " +
                                    data.location.getBlockX() + ", " +
                                    data.location.getBlockY() + ", " +
                                    data.location.getBlockZ());
                        }
                    }

                    restored++;
                }
            } catch (Exception e) {
                failed++;
                plugin.getLogger().warning("Ошибка восстановления блока: " + e.getMessage());
            }
        }

        int chunkX = center.getBlockX() >> 4;
        int chunkZ = center.getBlockZ() >> 4;

        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                Chunk chunk = world.getChunkAt(chunkX + dx, chunkZ + dz);
                if (chunk != null && chunk.isLoaded()) {
                    world.refreshChunk(chunk.getX(), chunk.getZ());
                }
            }
        }
    }
}