package org.example;

import org.bukkit.*;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.*;

public class VolcanoManager {

    private VolcanoEventPlugin plugin;
    private ConfigManager configManager;

    private Map<String, ActiveVolcano> activeVolcanoes;
    public BukkitRunnable scheduler;
    private Random random;

    private long nextVolcanoTime = 0;

    private Map<Location, CustomBlockData> brokenBlocks;
    private Map<String, Set<ItemStack>> claimedItems;

    public VolcanoManager() {
        this.plugin = VolcanoEventPlugin.getInstance();
        this.configManager = plugin.getConfigManager();
        this.activeVolcanoes = new HashMap<>();
        this.random = new Random();
        this.brokenBlocks = new HashMap<>();
        this.claimedItems = new HashMap<>();
    }

    public void startScheduler() {
        int minCooldown = plugin.getConfig().getInt("general.min-cooldown", 600);
        int maxCooldown = plugin.getConfig().getInt("general.max-cooldown", 1800);
        boolean autoStart = plugin.getConfig().getBoolean("general.auto-start", true);
        int minPlayers = plugin.getConfig().getInt("general.min-players", 1);

        if (!autoStart) {
            plugin.getLogger().info("Автоматический запуск вулканов отключен в конфиге");
            return;
        }

        if (Bukkit.getOnlinePlayers().size() < minPlayers) {
            plugin.getLogger().info("Недостаточно игроков для запуска вулкана. Требуется: " + minPlayers);

            new BukkitRunnable() {
                @Override
                public void run() {
                    startScheduler();
                }
            }.runTaskLater(plugin, 20 * 60L);
            return;
        }

        int randomInterval = minCooldown + random.nextInt(maxCooldown - minCooldown + 1);
        nextVolcanoTime = System.currentTimeMillis() + (randomInterval * 1000L);

        plugin.getLogger().info("Следующий вулкан через " + randomInterval + " секунд");

        scheduler = new BukkitRunnable() {
            @Override
            public void run() {
                startRandomVolcano();
                startScheduler();
            }
        };

        scheduler.runTaskLater(plugin, randomInterval * 20L);
    }

    public void stopScheduler() {
        if (scheduler != null && !scheduler.isCancelled()) {
            scheduler.cancel();
        }

        for (ActiveVolcano volcano : activeVolcanoes.values()) {
            volcano.stop();
        }
        activeVolcanoes.clear();

        restoreAllBrokenBlocks();
    }

    public boolean isAutoSchedulerActive() {
        return scheduler != null && !scheduler.isCancelled();
    }

    public long getTimeUntilNextVolcano() {
        if (nextVolcanoTime == 0) return 0;
        long timeLeft = nextVolcanoTime - System.currentTimeMillis();
        return Math.max(0, timeLeft / 1000);
    }

    public void startRandomVolcano() {
        String rarityKey = configManager.getRandomRarity();
        if (rarityKey == null) {
            plugin.getLogger().warning("Не удалось получить случайную редкость!");
            return;
        }

        ConfigManager.RarityConfig rarityConfig = configManager.getRarityConfig(rarityKey);
        if (rarityConfig == null) {
            plugin.getLogger().warning("Редкость " + rarityKey + " не найдена!");
            return;
        }

        ConfigManager.VolcanoConfig volcanoConfig = configManager.getVolcanoByRarity(rarityKey);
        if (volcanoConfig == null) {
            plugin.getLogger().warning("Не найден вулкан для редкости " + rarityKey);
            return;
        }

        Location location = findSafeLocation();
        if (location == null) {
            plugin.getLogger().warning("Не удалось найти безопасное место для вулкана!");
            return;
        }

        startVolcano(volcanoConfig, rarityConfig, location);
    }

    public void startVolcano(String rarityName, Location location) {
        ConfigManager.RarityConfig rarityConfig = null;
        String rarityKey = null;

        String cleanName = ChatColor.stripColor(rarityName);
        for (ConfigManager.RarityConfig rarity : configManager.getAllRarityConfigs()) {
            if (ChatColor.stripColor(rarity.name).equalsIgnoreCase(cleanName) ||
                    rarity.key.equalsIgnoreCase(cleanName)) {
                rarityConfig = rarity;
                rarityKey = rarity.key;
                break;
            }
        }

        if (rarityConfig == null) {
            plugin.getLogger().warning("Редкость " + rarityName + " не найдена!");
            return;
        }

        ConfigManager.VolcanoConfig volcanoConfig = configManager.getVolcanoByRarity(rarityKey);
        if (volcanoConfig == null) {
            plugin.getLogger().warning("Не найден вулкан для редкости " + rarityKey);
            return;
        }

        startVolcano(volcanoConfig, rarityConfig, location);
    }

    public void startVolcano(ConfigManager.VolcanoConfig volcanoConfig,
                             ConfigManager.RarityConfig rarityConfig,
                             Location location) {

        String volcanoId = "volcano_" + System.currentTimeMillis() + "_" + random.nextInt(1000);
        ActiveVolcano volcano = new ActiveVolcano(volcanoId, volcanoConfig, rarityConfig, location);
        activeVolcanoes.put(volcanoId, volcano);

        volcano.startWarning();

        plugin.getLogger().info("Запущен вулкан " + volcanoConfig.name +
                " (редкость: " + rarityConfig.name + ") на координатах: " +
                location.getBlockX() + ", " + location.getBlockY() + ", " + location.getBlockZ());
    }

    private Location findSafeLocation() {
        World world = Bukkit.getWorlds().get(0);
        int attempts = 0;

        while (attempts < 100) {
            int x = random.nextInt(5000) - 2500;
            int z = random.nextInt(5000) - 2500;
            int y = world.getHighestBlockYAt(x, z) - 2;

            Location location = new Location(world, x + 0.5, y, z + 0.5);

            if (isLocationSafe(location)) {
                return location;
            }

            attempts++;
        }

        return null;
    }

    private boolean isLocationSafe(Location location) {
        World world = location.getWorld();
        int x = location.getBlockX();
        int y = location.getBlockY();
        int z = location.getBlockZ();

        Location spawn = world.getSpawnLocation();
        if (location.distance(spawn) < 200) return false;

        Material blockBelow = world.getBlockAt(x, y - 1, z).getType();
        if (!blockBelow.isSolid()) {
            return false;
        }

        for (int dx = -15; dx <= 15; dx++) {
            for (int dz = -15; dz <= 15; dz++) {
                Material blockType = world.getBlockAt(x + dx, y, z + dz).getType();
                if (blockType == Material.WATER || blockType == Material.LAVA) {
                    return false;
                }
            }
        }

        return true;
    }

    public void registerBrokenBlock(Location location, Block block) {
        if (!isLocationProtected(location)) return;

        brokenBlocks.put(location.clone(), new CustomBlockData(
                location.clone(),
                block.getType(),
                block.getBlockData()
        ));
    }

    public void registerPlacedBlock(Location location) {
        if (!isLocationProtected(location)) return;

        brokenBlocks.put(location.clone(), null);
    }

    public boolean isLocationProtected(Location loc) {
        for (ActiveVolcano volcano : activeVolcanoes.values()) {
            if (volcano.isLocationProtected(loc)) {
                return true;
            }
        }
        return false;
    }

    public boolean canBypassProtection(Player player) {
        return player.hasPermission("volcanoevent.bypass") || player.isOp();
    }

    private void restoreAllBrokenBlocks() {
        int restored = 0;
        for (Map.Entry<Location, CustomBlockData> entry : brokenBlocks.entrySet()) {
            Location location = entry.getKey();
            CustomBlockData blockData = entry.getValue();

            if (location != null && location.getWorld() != null) {
                if (blockData != null) {
                    location.getBlock().setType(blockData.material, false);
                    if (blockData.blockData != null) {
                        location.getBlock().setBlockData(blockData.blockData, false);
                    }
                    restored++;
                } else {
                    location.getBlock().setType(Material.AIR, false);
                    restored++;
                }
            }
        }

        brokenBlocks.clear();
    }

    public void restoreBrokenBlocksForVolcano(Location volcanoCenter) {
        int restored = 0;
        Iterator<Map.Entry<Location, CustomBlockData>> iterator = brokenBlocks.entrySet().iterator();

        while (iterator.hasNext()) {
            Map.Entry<Location, CustomBlockData> entry = iterator.next();
            Location location = entry.getKey();

            if (location.distance(volcanoCenter) <= 60) {
                CustomBlockData blockData = entry.getValue();

                if (location != null && location.getWorld() != null) {
                    if (blockData != null) {
                        location.getBlock().setType(blockData.material, false);
                        if (blockData.blockData != null) {
                            location.getBlock().setBlockData(blockData.blockData, false);
                        }
                    } else {
                        location.getBlock().setType(Material.AIR, false);
                    }
                    restored++;
                    iterator.remove();
                }
            }
        }

    }

    public void handlePrizePickup(Item visualItem, Player player) {
        ItemStack itemStack = visualItem.getItemStack();
        String rarity = getRarityFromItem(itemStack);
        if (rarity == null) rarity = "common";

        ItemStack[] availableItemsArray = plugin.getStorageManager().getStorageItems(rarity);
        if (availableItemsArray == null || availableItemsArray.length == 0) {
            return;
        }

        List<ItemStack> availableItems = new ArrayList<>();
        for (ItemStack storedItem : availableItemsArray) {
            if (storedItem != null && !storedItem.getType().isAir()) {
                availableItems.add(storedItem.clone());
            }
        }

        if (availableItems.isEmpty()) {
            return;
        }

        List<ItemStack> possibleItems = new ArrayList<>(availableItems);
        String playerKey = player.getUniqueId().toString() + "_" + rarity;

        if (claimedItems.containsKey(playerKey)) {
            Set<ItemStack> claimed = claimedItems.get(playerKey);
            possibleItems.removeIf(claimed::contains);
        }

        if (possibleItems.isEmpty()) {
            possibleItems = new ArrayList<>(availableItems);
            if (claimedItems.containsKey(playerKey)) {
                claimedItems.get(playerKey).clear();
            }
        }

        ItemStack reward = possibleItems.get(random.nextInt(possibleItems.size()));
        reward = reward.clone();
        reward.setAmount(1);

        HashMap<Integer, ItemStack> leftover = player.getInventory().addItem(reward);

        if (!leftover.isEmpty()) {
            for (ItemStack leftItem : leftover.values()) {
                player.getWorld().dropItem(player.getLocation(), leftItem);
            }
        }

        claimedItems.computeIfAbsent(playerKey, k -> new HashSet<>()).add(reward);

        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.5f, 1.0f);
        player.spawnParticle(Particle.FIREWORKS_SPARK, player.getLocation(), 10, 0.3, 0.5, 0.3, 0.05);
    }

    private String getItemName(ItemStack item) {
        if (item.hasItemMeta() && item.getItemMeta().hasDisplayName()) {
            return item.getItemMeta().getDisplayName();
        }
        String name = item.getType().toString().toLowerCase().replace("_", " ");
        return name.substring(0, 1).toUpperCase() + name.substring(1);
    }

    public String getRarityFromItem(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;

        ItemMeta meta = item.getItemMeta();
        if (meta == null || !meta.hasDisplayName()) return null;

        String displayName = meta.getDisplayName();
        if (displayName.contains("§f")) return "common";
        if (displayName.contains("§a")) return "uncommon";
        if (displayName.contains("§5")) return "epic";
        if (displayName.contains("§6")) return "legendary";

        return "common";
    }

    public boolean isVolcanoPrize(ItemStack item) {
        if (item == null) return false;
        if (item.getType() != Material.BONE_MEAL && item.getType() != Material.RED_DYE) return false;

        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        if (!meta.hasDisplayName()) return false;

        String displayName = meta.getDisplayName();
        return displayName.contains("♨");
    }

    public void updateBossBarsForPlayer(Player player) {
        for (ActiveVolcano volcano : activeVolcanoes.values()) {
            volcano.updateBossBarForPlayer(player);
        }
    }

    public ActiveVolcano getVolcanoById(String id) {
        return activeVolcanoes.get(id);
    }

    public Collection<ActiveVolcano> getActiveVolcanoes() {
        return activeVolcanoes.values();
    }

    public class ActiveVolcano {
        private String id;
        private ConfigManager.VolcanoConfig volcanoConfig;
        private ConfigManager.RarityConfig rarityConfig;
        private Location location;
        private World world;

        private BukkitRunnable warningTask;
        private BukkitRunnable eruptionTask;
        private List<BukkitRunnable> particleTasks;
        private List<CustomBlockData> originalBlocks;
        private Location anchorLocation;
        private boolean isProtected = false;
        private int protectionRadius = 50;

        private BossBar bossBar;
        private int bossBarRadius = 30;
        private boolean isBuilt = false;
        private int currentStage = 0;

        private boolean isStopping = false;
        private List<ItemStack> remainingRealItems;
        private int eruptionTicks = 0;
        private int fakeItemsLaunched = 0;

        public ActiveVolcano(String id, ConfigManager.VolcanoConfig volcanoConfig,
                             ConfigManager.RarityConfig rarityConfig, Location location) {
            this.id = id;
            this.volcanoConfig = volcanoConfig;
            this.rarityConfig = rarityConfig;
            this.location = location;
            this.world = location.getWorld();
            this.particleTasks = new ArrayList<>();
            this.originalBlocks = new ArrayList<>();

            String bossBarTitle = rarityConfig.color + "♨ Вулкан " + rarityConfig.name + " ♨";
            BarColor barColor = getBarColorByRarity(rarityConfig.key);
            this.bossBar = Bukkit.createBossBar(bossBarTitle, barColor, BarStyle.SOLID);

            this.anchorLocation = null;
            this.currentStage = 0;
            this.isStopping = false;
        }

        private BarColor getBarColorByRarity(String rarityKey) {
            switch (rarityKey.toLowerCase()) {
                case "common": return BarColor.WHITE;
                case "uncommon": return BarColor.GREEN;
                case "epic": return BarColor.PURPLE;
                case "legendary": return BarColor.YELLOW;
                default: return BarColor.RED;
            }
        }

        public void updateBossBarForPlayer(Player player) {
            if (player.getWorld().equals(world)) {
                double distance = player.getLocation().distance(location);

                if (distance <= bossBarRadius) {
                    if (!bossBar.getPlayers().contains(player)) {
                        bossBar.addPlayer(player);
                    }
                } else {
                    if (bossBar.getPlayers().contains(player)) {
                        bossBar.removePlayer(player);
                    }
                }
            } else {
                if (bossBar.getPlayers().contains(player)) {
                    bossBar.removePlayer(player);
                }
            }
        }

        private void saveOriginalBlocks() {
            int radius = 20;
            int centerX = location.getBlockX();
            int centerY = location.getBlockY();
            int centerZ = location.getBlockZ();

            for (int x = centerX - radius; x <= centerX + radius; x++) {
                for (int y = Math.max(centerY - 5, 0); y <= centerY + 20; y++) {
                    for (int z = centerZ - radius; z <= centerZ + radius; z++) {
                        Location blockLoc = new Location(world, x, y, z);
                        Block block = blockLoc.getBlock();

                        if (block.getType() != Material.AIR &&
                                block.getType() != Material.CAVE_AIR &&
                                block.getType() != Material.VOID_AIR) {

                            originalBlocks.add(new CustomBlockData(
                                    blockLoc.clone(),
                                    block.getType(),
                                    block.getBlockData()
                            ));
                        }
                    }
                }
            }

        }

        private boolean buildVolcanoStructure() {
            try {
                currentStage = 0;

                saveOriginalBlocks();

                float scale = getScaleByRarity(rarityConfig.key);

                this.anchorLocation = VolcanoBuilder.buildVolcano(world, location, rarityConfig.key, scale);

                if (anchorLocation == null) {
                    plugin.getLogger().severe("Не удалось построить вулкан: якорь не найден");
                    return false;
                }

                currentStage = 1;
                isBuilt = true;
                enableProtection();

                return true;

            } catch (Exception e) {
                plugin.getLogger().severe("Ошибка строительства вулкана: " + e.getMessage());
                e.printStackTrace();
                return false;
            }
        }

        private float getScaleByRarity(String rarity) {
            switch (rarity.toLowerCase()) {
                case "common": return 0.9f;
                case "uncommon": return 1.0f;
                case "epic": return 1.1f;
                case "legendary": return 1.2f;
                default: return 1.0f;
            }
        }

        public void startWarning() {
            if (!buildVolcanoStructure()) {
                return;
            }

            loadRealItems();
            fakeItemsLaunched = 0;
            startWarningCountdown();
        }

        private void loadRealItems() {
            ItemStack[] availableItemsArray = plugin.getStorageManager().getStorageItems(rarityConfig.key);
            remainingRealItems = new ArrayList<>();

            if (availableItemsArray != null) {
                for (ItemStack item : availableItemsArray) {
                    if (item != null && !item.getType().isAir()) {
                        remainingRealItems.add(item.clone());
                    }
                }
            }

        }

        private void startWarningCountdown() {
            ChatColor borderColor = ChatColor.GOLD;
            String accentColor = rarityConfig.color;

            String volcanoName = accentColor + "♨ " + rarityConfig.name + " ♨ появился!";
            String coordsText = ChatColor.GREEN + "Координаты: " + ChatColor.WHITE +
                    "X:" + location.getBlockX() + " Y:" + location.getBlockY() + " Z:" + location.getBlockZ();

            int vLength = ChatColor.stripColor(volcanoName).length();
            int cLength = ChatColor.stripColor(coordsText).length();

            String line1 = borderColor + "║ " + volcanoName + repeat(" ", 28 - vLength) + borderColor + "";
            String line2 = borderColor + "║ " + coordsText + repeat(" ", 28 - cLength) + borderColor + "";

            String message = borderColor + "╔══════════════════════════════╗\n" +
                    line1 + "\n" +
                    borderColor + "╠══════════════════════════════╣\n" +
                    line2 + "\n" +
                    borderColor + "╚══════════════════════════════╝";

            for (Player player : Bukkit.getOnlinePlayers()) {
                player.sendMessage(message);
                updateBossBarForPlayer(player);
            }

            warningTask = new BukkitRunnable() {
                int timeLeft = volcanoConfig.warningTime;
                int totalTime = volcanoConfig.warningTime;

                @Override
                public void run() {
                    if (timeLeft <= 0) {
                        startEruption();
                        cancel();
                        return;
                    }

                    double progress = (double) timeLeft / totalTime;
                    bossBar.setProgress(progress);

                    String timeStr = formatTime(timeLeft);
                    bossBar.setTitle(accentColor + "♨ Вулкан " + rarityConfig.name + " ♨ | " +
                            ChatColor.YELLOW + "До извержения: " + ChatColor.RED + timeStr);

                    spawnWarningParticles();
                    timeLeft--;
                }
            };

            warningTask.runTaskTimer(plugin, 0L, 20L);
        }

        private String repeat(String str, int count) {
            if (count <= 0) return "";
            StringBuilder result = new StringBuilder();
            for (int i = 0; i < count; i++) {
                result.append(str);
            }
            return result.toString();
        }

        public void startEruption() {
            currentStage = 2;
            bossBar.setColor(BarColor.RED);

            eruptionTask = new BukkitRunnable() {
                @Override
                public void run() {
                    if (eruptionTicks >= volcanoConfig.eruptionDuration * 20) {
                        stop();
                        cancel();
                        return;
                    }

                    double progress = 1.0 - ((double) eruptionTicks / (volcanoConfig.eruptionDuration * 20));
                    bossBar.setProgress(Math.max(0, Math.min(1, progress)));

                    String timeStr = formatTime((volcanoConfig.eruptionDuration * 20 - eruptionTicks) / 20);
                    bossBar.setTitle("§4♨ §6ИЗВЕРЖЕНИЕ §4♨ §e| §fЗавершение через: §c" + timeStr);

                    if (eruptionTicks % 20 == 0) {
                        launchItemsFromAnchor();
                    }

                    spawnEruptionParticles();

                    eruptionTicks++;
                }
            };

            eruptionTask.runTaskTimer(plugin, 0L, 1L);
        }

        private void spawnWarningParticles() {
            if (anchorLocation == null) return;

            for (int i = 0; i < 8; i++) {
                double angle = 2 * Math.PI * i / 8;
                double radius = 0.5 + random.nextDouble() * 0.5;

                double x = Math.cos(angle) * radius;
                double z = Math.sin(angle) * radius;

                Location particleLoc = anchorLocation.clone().add(x, 0.1, z);
                world.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, particleLoc, 2, 0.1, 0.1, 0.1, 0.01);
            }
        }

        private void spawnEruptionParticles() {
            if (anchorLocation == null) return;

            for (int i = 0; i < 15; i++) {
                double angle = random.nextDouble() * 2 * Math.PI;
                double radius = random.nextDouble() * 1.0;
                double height = random.nextDouble() * 0.5;

                double x = Math.cos(angle) * radius;
                double z = Math.sin(angle) * radius;

                Location particleLoc = anchorLocation.clone().add(x, height, z);

                world.spawnParticle(Particle.FLAME, particleLoc, 2, 0.05, 0.05, 0.05, 0);
                world.spawnParticle(Particle.SMOKE_NORMAL, particleLoc, 1, 0.05, 0.05, 0.05, 0.01);

                if (random.nextInt(4) == 0) {
                    world.spawnParticle(Particle.DRIP_LAVA, particleLoc, 1);
                }
            }
        }

        private void launchItemsFromAnchor() {
            if (anchorLocation == null) {
                return;
            }

            boolean hasRealItems = !remainingRealItems.isEmpty();
            boolean hasFakeItemsLeft = fakeItemsLaunched < 3;

            if (!hasRealItems && !hasFakeItemsLeft) {
                return;
            }

            List<String> itemsToLaunch = new ArrayList<>();

            if (hasRealItems) {
                int realItemsCount = 1 + random.nextInt(3);
                realItemsCount = Math.min(realItemsCount, remainingRealItems.size());

                for (int i = 0; i < realItemsCount; i++) {
                    itemsToLaunch.add("REAL");
                }
            }

            if (hasRealItems && hasFakeItemsLeft && random.nextDouble() < 0.3) {
                itemsToLaunch.add("FAKE");
            }

            if (!hasRealItems && hasFakeItemsLeft) {
                int fakeItemsCount = 1 + random.nextInt(2);
                fakeItemsCount = Math.min(fakeItemsCount, 3 - fakeItemsLaunched);

                for (int i = 0; i < fakeItemsCount; i++) {
                    itemsToLaunch.add("FAKE");
                }
            }

            for (String itemType : itemsToLaunch) {
                if (itemType.equals("REAL") && !remainingRealItems.isEmpty()) {
                    launchRealItem();
                } else if (itemType.equals("FAKE") && fakeItemsLaunched < 3) {
                    createFakeItem();
                    fakeItemsLaunched++;
                }
            }

            if (!itemsToLaunch.isEmpty()) {
                world.playSound(anchorLocation, Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 0.3f, 1.2f);
                world.playSound(anchorLocation, Sound.BLOCK_FIRE_AMBIENT, 0.2f, 0.8f);
                spawnExplosionEffects();
            }

        }

        private void launchRealItem() {
            if (remainingRealItems.isEmpty()) return;

            int realItemIndex = random.nextInt(remainingRealItems.size());
            ItemStack itemToDrop = remainingRealItems.get(realItemIndex).clone();
            remainingRealItems.remove(realItemIndex);


            ItemStack visualItem;
            if (random.nextBoolean()) {
                visualItem = new ItemStack(Material.BONE_MEAL);
            } else {
                visualItem = new ItemStack(Material.RED_DYE);
            }

            visualItem.setAmount(1);

            ItemMeta meta = visualItem.getItemMeta();
            if (meta != null) {
                String displayName = "§k♨ Вулканический предмет ♨";
                List<String> lore = new ArrayList<>();
                lore.add("§7Настоящий предмет: " + getItemName(itemToDrop));
                lore.add("§7Количество: " + itemToDrop.getAmount());
                lore.add("§7Редкость: " + rarityConfig.name);
                lore.add("§7Этот предмет мерцает таинственной силой");

                meta.setDisplayName(displayName);
                meta.setLore(lore);
                visualItem.setItemMeta(meta);
            }

            launchItemEntity(visualItem, itemToDrop, true);
        }

        private void createFakeItem() {
            ItemStack visualItem;
            if (random.nextBoolean()) {
                visualItem = new ItemStack(Material.BONE_MEAL);
            } else {
                visualItem = new ItemStack(Material.RED_DYE);
            }

            visualItem.setAmount(1);

            ItemMeta meta = visualItem.getItemMeta();
            if (meta != null) {
                String displayName = "§k♨ Фейковый предмет ♨";
                List<String> lore = new ArrayList<>();
                lore.add("§7Этот предмет не содержит награды");
                lore.add("§7Редкость: " + rarityConfig.name);
                lore.add("§7Он исчезнет после ивента");

                meta.setDisplayName(displayName);
                meta.setLore(lore);
                visualItem.setItemMeta(meta);
            }

            launchItemEntity(visualItem, null, false);
        }

        private void launchItemEntity(ItemStack visualItem, ItemStack realItem, boolean isReal) {
            Location launchLoc = anchorLocation.clone();

            double circleAngle = random.nextDouble() * 2 * Math.PI;
            double circleRadius = random.nextDouble() * 0.2;

            launchLoc.add(
                    Math.cos(circleAngle) * circleRadius,
                    0.3,
                    Math.sin(circleAngle) * circleRadius
            );

            Item visualItemEntity = world.dropItem(launchLoc, visualItem);
            visualItemEntity.setPickupDelay(40);
            visualItemEntity.setInvulnerable(true);
            visualItemEntity.setGlowing(true);
            visualItemEntity.setCustomName(visualItem.getItemMeta().getDisplayName());
            visualItemEntity.setCustomNameVisible(true);

            if (isReal && realItem != null) {
                visualItemEntity.setMetadata("real_item", new FixedMetadataValue(plugin, realItem));
            } else {
                visualItemEntity.setMetadata("fake_item", new FixedMetadataValue(plugin, true));
            }

            world.spawnParticle(Particle.FLAME, launchLoc, 3, 0.1, 0.1, 0.1, 0);
            world.spawnParticle(Particle.SMOKE_NORMAL, launchLoc, 2, 0.1, 0.1, 0.1, 0.01);

            double horizontalAngle = random.nextDouble() * 2 * Math.PI;
            double horizontalDistance = 0.3 + random.nextDouble() * 0.7;
            double verticalPower = 0.6 + random.nextDouble() * 0.4;

            Vector velocity = new Vector(
                    Math.cos(horizontalAngle) * horizontalDistance,
                    verticalPower,
                    Math.sin(horizontalAngle) * horizontalDistance
            );

            visualItemEntity.setVelocity(velocity);

            addFireTrail(visualItemEntity);
        }

        private void spawnExplosionEffects() {
            if (anchorLocation == null) return;

            for (int i = 0; i < 30; i++) {
                double angle = random.nextDouble() * 2 * Math.PI;
                double distance = random.nextDouble() * 2.0;
                double height = random.nextDouble() * 3.0;

                Location effectLoc = anchorLocation.clone().add(
                        Math.cos(angle) * distance,
                        height,
                        Math.sin(angle) * distance
                );

                world.spawnParticle(Particle.LAVA, effectLoc, 5);
                world.spawnParticle(Particle.FLAME, effectLoc, 8);
                world.spawnParticle(Particle.SMOKE_LARGE, effectLoc, 3);
                world.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, effectLoc, 2);
            }

            world.playSound(anchorLocation, Sound.ENTITY_GENERIC_EXPLODE, 0.5f, 0.8f);
            world.playSound(anchorLocation, Sound.BLOCK_LAVA_POP, 0.7f, 1.0f);
        }

        private void addFireTrail(Item item) {
            BukkitRunnable trailTask = new BukkitRunnable() {
                @Override
                public void run() {
                    if (item.isDead() || !item.isValid()) {
                        cancel();
                        particleTasks.remove(this);
                        return;
                    }

                    Location loc = item.getLocation();

                    world.spawnParticle(Particle.FLAME, loc, 1, 0.05, 0.05, 0.05, 0);
                    world.spawnParticle(Particle.SMOKE_NORMAL, loc, 1, 0.05, 0.05, 0.05, 0.005);

                    if (rarityConfig.key.equalsIgnoreCase("legendary") && random.nextInt(4) == 0) {
                        world.spawnParticle(Particle.FIREWORKS_SPARK, loc, 1, 0.05, 0.05, 0.05, 0.01);
                    }
                }
            };

            trailTask.runTaskTimer(plugin, 0L, 4L);
            particleTasks.add(trailTask);
        }

        private void enableProtection() {
            isProtected = true;
        }

        private void disableProtection() {
            isProtected = false;
            plugin.getVolcanoManager().restoreBrokenBlocksForVolcano(location);
        }

        public boolean isLocationProtected(Location loc) {
            if (!isProtected) return false;
            double distance = loc.distance(location);
            return distance <= protectionRadius;
        }

        public Location getLocation() {
            return location.clone();
        }

        public String getId() {
            return id;
        }

        public String getRarity() {
            return rarityConfig.key;
        }

        public int getStage() {
            return currentStage;
        }

        public void stop() {
            if (isStopping) {
                return;
            }
            isStopping = true;

            currentStage = 3;

            try {
                List<Player> players = new ArrayList<>(bossBar.getPlayers());
                for (Player player : players) {
                    bossBar.removePlayer(player);
                }
                bossBar.setVisible(false);
                bossBar.removeAll();
            } catch (Exception e) {
                plugin.getLogger().warning("Ошибка при удалении боссбара: " + e.getMessage());
            }

            if (warningTask != null) {
                warningTask.cancel();
                warningTask = null;
            }

            if (eruptionTask != null) {
                eruptionTask.cancel();
                eruptionTask = null;
            }

            for (BukkitRunnable task : particleTasks) {
                if (task != null && !task.isCancelled()) {
                    task.cancel();
                }
            }
            particleTasks.clear();

            disableProtection();

            new BukkitRunnable() {
                @Override
                public void run() {
                    try {
                        removeFakeItems();
                        VolcanoBuilder.removeVolcanoAndRestoreBlocks(world, location, originalBlocks);

                        if (plugin.getVolcanoManager() != null) {
                            plugin.getVolcanoManager().restoreBrokenBlocksForVolcano(location);
                        }

                        if (bossBar != null) {
                            bossBar.removeAll();
                            bossBar = null;
                        }

                        activeVolcanoes.remove(id);

                    } catch (Exception e) {
                        plugin.getLogger().severe("Ошибка при удалении вулкана: " + e.getMessage());
                        e.printStackTrace();

                        activeVolcanoes.remove(id);
                    }
                }
            }.runTaskLater(plugin, 10L);
        }

        private void removeFakeItems() {
            int removed = 0;
            for (Entity entity : world.getEntities()) {
                if (entity instanceof Item) {
                    Item item = (Item) entity;
                    ItemStack itemStack = item.getItemStack();
                    if (isVolcanoPrize(itemStack) && item.hasMetadata("fake_item")) {
                        item.remove();
                        removed++;
                    }
                }
            }
        }

        private String formatTime(int seconds) {
            if (seconds >= 60) {
                int minutes = seconds / 60;
                int secs = seconds % 60;
                return minutes + ":" + (secs < 10 ? "0" : "") + secs;
            }
            return "0:" + (seconds < 10 ? "0" : "") + seconds;
        }
    }

    public static class CustomBlockData {
        public Location location;
        public Material material;
        public BlockData blockData;

        public CustomBlockData(Location location, Material material, BlockData blockData) {
            this.location = location;
            this.material = material;
            this.blockData = blockData;
        }
    }
}