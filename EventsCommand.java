package org.example;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.ArrayList;
import java.util.List;

public class EventsCommand implements CommandExecutor, TabCompleter {

    private VolcanoEventPlugin plugin;

    public EventsCommand() {
        this.plugin = VolcanoEventPlugin.getInstance();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(ChatColor.RED + "Использование: /events delay");
            return true;
        }

        if (args[0].equalsIgnoreCase("delay")) {
            long secondsLeft = plugin.getVolcanoManager().getTimeUntilNextVolcano();

            if (secondsLeft > 0) {
                int minutes = (int) (secondsLeft / 60);
                int seconds = (int) (secondsLeft % 60);

                if (minutes > 0) {
                    sender.sendMessage(ChatColor.GOLD + "Ивент через: " +
                            ChatColor.YELLOW + minutes + ChatColor.GOLD + " минут " +
                            ChatColor.YELLOW + seconds + ChatColor.GOLD + " секунд");
                } else {
                    sender.sendMessage(ChatColor.GOLD + "Ивент через: " +
                            ChatColor.YELLOW + seconds + ChatColor.GOLD + " секунд");
                }
            } else {
                sender.sendMessage(ChatColor.YELLOW + "Автоматический запуск вулканов не активен");
                sender.sendMessage(ChatColor.GRAY + "Используйте /vulkanevent start для ручного запуска");
            }
            return true;
        }

        sender.sendMessage(ChatColor.RED + "Использование: /events delay");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            if ("delay".startsWith(args[0].toLowerCase())) {
                completions.add("delay");
            }
        }

        return completions;
    }
}