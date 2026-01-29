package org.example;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class VolcanoCommand implements CommandExecutor, TabCompleter {

    private VolcanoEventPlugin plugin;

    public VolcanoCommand() {
        this.plugin = VolcanoEventPlugin.getInstance();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("volcanoevent.admin")) {
            sender.sendMessage(ChatColor.RED + "У вас нет прав на использование этой команды!");
            return true;
        }

        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "storage":
                handleStorage(sender, args);
                break;

            case "reload":
                plugin.getConfigManager().loadConfigs();
                sender.sendMessage(ChatColor.GREEN + "Конфигурации перезагружены!");
                break;

            case "start":
                handleStart(sender, args);
                break;

            case "stop":
                handleStop(sender, args);
                break;

            case "list":
                handleList(sender);
                break;

            case "test":
                handleTest(sender, args);
                break;

            case "delay":
                handleDelay(sender);
                break;

            default:
                sendHelp(sender);
                break;
        }

        return true;
    }

    private void handleStorage(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "Эту команду можно использовать только в игре!");
            return;
        }

        Player player = (Player) sender;

        if (args.length < 2) {
            player.sendMessage(ChatColor.RED + "Использование: /vulkanevent storage <ключ-редкости>");
            player.sendMessage(ChatColor.YELLOW + "Доступные ключи редкостей:");
            for (ConfigManager.RarityConfig rarity : plugin.getConfigManager().getAllRarityConfigs()) {
                player.sendMessage(ChatColor.GOLD + "- " + rarity.key + ChatColor.GRAY + " (" + rarity.name + ChatColor.RESET + ChatColor.GRAY + ")");
            }
            return;
        }

        String rarityKey = args[1];
        ConfigManager.RarityConfig rarityConfig = plugin.getConfigManager().getRarityConfig(rarityKey);

        if (rarityConfig == null) {
            player.sendMessage(ChatColor.RED + "Редкость с ключом '" + rarityKey + "' не найдена!");
            player.sendMessage(ChatColor.YELLOW + "Доступные ключи: " + ChatColor.GOLD + String.join(", ", getRarityKeys()));
            return;
        }

        Inventory storage = Bukkit.createInventory(null, 54,
                ChatColor.DARK_RED + "Хранилище: " + rarityConfig.name);

        ItemStack[] items = plugin.getStorageManager().getStorageItems(rarityKey);
        if (items != null) {
            storage.setContents(items);
        }

        player.openInventory(storage);
        player.sendMessage(ChatColor.GREEN + "Открыто хранилище для редкости: " + rarityConfig.name);
    }

    private void handleStart(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "Эту команду можно использовать только в игре!");
            return;
        }

        Player player = (Player) sender;

        if (args.length < 2) {
            player.sendMessage(ChatColor.RED + "Использование: /vulkanevent start <ключ-редкости>");
            player.sendMessage(ChatColor.YELLOW + "Доступные ключи: " + ChatColor.GOLD + String.join(", ", getRarityKeys()));
            return;
        }

        String rarityKey = args[1];
        ConfigManager.RarityConfig rarityConfig = plugin.getConfigManager().getRarityConfig(rarityKey);

        if (rarityConfig == null) {
            player.sendMessage(ChatColor.RED + "Редкость с ключом '" + rarityKey + "' не найдена!");
            player.sendMessage(ChatColor.YELLOW + "Доступные ключи: " + ChatColor.GOLD + String.join(", ", getRarityKeys()));
            return;
        }

        ConfigManager.VolcanoConfig volcanoConfig = plugin.getConfigManager().getVolcanoByRarity(rarityKey);
        if (volcanoConfig == null) {
            player.sendMessage(ChatColor.RED + "Не найден вулкан для редкости '" + rarityKey + "'!");
            return;
        }

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            plugin.getVolcanoManager().startVolcano(volcanoConfig, rarityConfig, player.getLocation());
        }, 5L);
    }

    private void handleStop(CommandSender sender, String[] args) {
        sender.sendMessage(ChatColor.YELLOW + "функция в разработке!");
    }

    private void handleList(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "=== Список редкостей ===");
        for (ConfigManager.RarityConfig rarity : plugin.getConfigManager().getAllRarityConfigs()) {
            sender.sendMessage(ChatColor.YELLOW + "- " + rarity.key +
                    ChatColor.GRAY + " (вес: " + rarity.weight +
                    ", кулдаун: " + rarity.cooldown + "с" +
                    ", имя: " + rarity.name + ChatColor.RESET + ChatColor.GRAY + ")");
        }

        sender.sendMessage(ChatColor.GOLD + "=== Доступные вулканы ===");
        for (ConfigManager.VolcanoConfig volcano : plugin.getConfigManager().getAllVolcanoConfigs()) {
            sender.sendMessage(ChatColor.GREEN + "- " + volcano.key +
                    ChatColor.GRAY + " (размер: " + volcano.size +
                    ", редкость: " + volcano.rarity +
                    ", время до извержения: " + formatTime(volcano.warningTime) + "с)");
        }
    }

    private void handleTest(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "Эту команду можно использовать только в игре!");
            return;
        }

        Player player = (Player) sender;

        if (args.length < 2) {
            player.sendMessage(ChatColor.RED + "Использование: /vulkanevent test <ключ-редкости>");
            player.sendMessage(ChatColor.YELLOW + "Доступные ключи: " + ChatColor.GOLD + String.join(", ", getRarityKeys()));
            return;
        }

        String rarityKey = args[1];
        ConfigManager.RarityConfig rarityConfig = plugin.getConfigManager().getRarityConfig(rarityKey);

        if (rarityConfig == null) {
            player.sendMessage(ChatColor.RED + "Редкость с ключом '" + rarityKey + "' не найдена!");
            return;
        }

        ConfigManager.VolcanoConfig volcanoConfig = plugin.getConfigManager().getVolcanoByRarity(rarityKey);
        if (volcanoConfig != null) {
            int originalWarningTime = volcanoConfig.warningTime;
            int originalEruptionDuration = volcanoConfig.eruptionDuration;

            volcanoConfig.warningTime = 10;
            volcanoConfig.eruptionDuration = 15;

            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                plugin.getVolcanoManager().startVolcano(volcanoConfig, rarityConfig, player.getLocation());

                volcanoConfig.warningTime = originalWarningTime;
                volcanoConfig.eruptionDuration = originalEruptionDuration;
            }, 5L);
        }
    }

    private void handleDelay(CommandSender sender) {
        VolcanoManager volcanoManager = plugin.getVolcanoManager();

        if (volcanoManager.isAutoSchedulerActive()) {
            sender.sendMessage(ChatColor.GOLD + "Автоматический запуск вулканов активен");
            sender.sendMessage(ChatColor.YELLOW + "Следующий вулкан будет запущен автоматически");
            sender.sendMessage(ChatColor.GRAY + "Интервал настраивается в config.yml");

            int minCooldown = plugin.getConfig().getInt("general.min-cooldown", 600);
            int maxCooldown = plugin.getConfig().getInt("general.max-cooldown", 1800);
            sender.sendMessage(ChatColor.GRAY + "Диапазон: от " + (minCooldown/60) + " до " + (maxCooldown/60) + " минут");
        } else {
            sender.sendMessage(ChatColor.YELLOW + "Автоматический запуск вулканов не активен");
            sender.sendMessage(ChatColor.GRAY + "Используйте /vulkanevent start для ручного запуска");
        }
    }

    private List<String> getRarityKeys() {
        List<String> keys = new ArrayList<>();
        for (ConfigManager.RarityConfig rarity : plugin.getConfigManager().getAllRarityConfigs()) {
            keys.add(rarity.key);
        }
        return keys;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "=== VolcanoEvent Help ===");
        sender.sendMessage(ChatColor.YELLOW + "/vulkanevent storage <ключ-редкости> - Открыть хранилище предметов");
        sender.sendMessage(ChatColor.YELLOW + "/vulkanevent reload - Перезагрузить конфигурации");
        sender.sendMessage(ChatColor.YELLOW + "/vulkanevent start <ключ-редкости> - Запустить вулкан на своей позиции");
        sender.sendMessage(ChatColor.YELLOW + "/vulkanevent test <ключ-редкости> - Тестовый запуск (10 сек ожидания)");
        sender.sendMessage(ChatColor.YELLOW + "/vulkanevent stop - Остановить все вулканы");
        sender.sendMessage(ChatColor.YELLOW + "/vulkanevent list - Список редкостей и вулканов");
        sender.sendMessage(ChatColor.YELLOW + "/vulkanevent delay - Время до следующего вулкана");
        sender.sendMessage(ChatColor.GRAY + "Доступные ключи редкостей: " + ChatColor.GOLD + String.join(", ", getRarityKeys()));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            String[] subCommands = {"storage", "reload", "start", "stop", "list", "test", "delay"};
            for (String subCommand : subCommands) {
                if (subCommand.startsWith(args[0].toLowerCase())) {
                    completions.add(subCommand);
                }
            }
        } else if (args.length == 2) {
            if (args[0].equalsIgnoreCase("storage") || args[0].equalsIgnoreCase("start") || args[0].equalsIgnoreCase("test")) {
                for (ConfigManager.RarityConfig rarity : plugin.getConfigManager().getAllRarityConfigs()) {
                    if (rarity.key.toLowerCase().startsWith(args[1].toLowerCase())) {
                        completions.add(rarity.key);
                    }
                }
            }
        }

        return completions;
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