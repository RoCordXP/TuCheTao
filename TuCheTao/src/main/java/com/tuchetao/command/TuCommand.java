package com.tuchetao.command;

import com.tuchetao.TuCheTao;
import com.tuchetao.craft.AutoCraft;
import com.tuchetao.gui.MainEditGui;
import com.tuchetao.util.ItemUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class TuCommand implements CommandExecutor, TabCompleter {

    private final TuCheTao plugin;

    public TuCommand(TuCheTao plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        switch (command.getName().toLowerCase()) {
            case "createcraft" -> handleCreate(sender, args);
            case "editcraft"   -> handleEdit(sender, args);
            case "givecraft"   -> handleGive(sender, args);
            case "delcraft"    -> handleDelete(sender, args);
            case "autocraft"   -> handleToggle(sender);
            default -> { return false; }
        }
        return true;
    }

    /* ---------------- /createcraft <ten> ---------------- */
    private void handleCreate(CommandSender sender, String[] args) {
        if (!requireAdmin(sender)) return;
        if (args.length < 1) { plugin.lang().send(sender, "messages.usage-create"); return; }
        String name = args[0];
        if (plugin.getCraftManager().exists(name)) {
            plugin.lang().send(sender, "messages.already-exists", "name", name);
            return;
        }
        plugin.getCraftManager().create(name);
        plugin.lang().send(sender, "messages.created", "name", name);
    }

    /* ---------------- /editcraft <ten> ---------------- */
    private void handleEdit(CommandSender sender, String[] args) {
        if (!requireAdmin(sender)) return;
        Player player = requirePlayer(sender);
        if (player == null) return;
        AutoCraft craft = findCraft(sender, args, "editcraft");
        if (craft == null) return;
        new MainEditGui(plugin, craft).open(player);
    }

    /* ---------------- /givecraft <ten> ---------------- */
    private void handleGive(CommandSender sender, String[] args) {
        if (!requireAdmin(sender)) return;
        Player player = requirePlayer(sender);
        if (player == null) return;
        AutoCraft craft = findCraft(sender, args, "givecraft");
        if (craft == null) return;
        if (player.getInventory().firstEmpty() == -1) {
            plugin.lang().send(player, "messages.inventory-full");
            return;
        }
        ItemStack item = ItemUtil.buildCraftItem(craft, plugin.lang());
        player.getInventory().addItem(item);
        plugin.lang().send(player, "messages.given", "name", craft.getName());
    }

    /* ---------------- /delcraft <ten> ---------------- */
    private void handleDelete(CommandSender sender, String[] args) {
        if (!requireAdmin(sender)) return;
        AutoCraft craft = findCraft(sender, args, "delcraft");
        if (craft == null) return;
        plugin.getCraftManager().delete(craft.getName());
        plugin.lang().send(sender, "messages.deleted", "name", craft.getName());
    }

    /* ---------------- /autocraft (moi nguoi) ---------------- */
    private void handleToggle(CommandSender sender) {
        Player player = requirePlayer(sender);
        if (player == null) return;
        boolean on = plugin.getCraftManager().toggleMode(player);
        plugin.lang().send(player, on ? "messages.mode-on" : "messages.mode-off");

        // Bat len ma dang co may da luu san -> bao so luong bat dau chay
        int count = plugin.getCraftManager().countActive(player.getUniqueId());
        if (on && count > 0)
            plugin.lang().send(player, "messages.mode-on-resumed", "count", String.valueOf(count));
    }

    /* ---------------- helper ---------------- */

    private boolean requireAdmin(CommandSender sender) {
        if (sender.hasPermission("tuchetao.admin")) return true;
        plugin.lang().send(sender, "messages.no-permission");
        return false;
    }

    private Player requirePlayer(CommandSender sender) {
        if (sender instanceof Player player) return player;
        plugin.lang().send(sender, "messages.player-only");
        return null;
    }

    private AutoCraft findCraft(CommandSender sender, String[] args, String commandName) {
        if (args.length < 1) {
            plugin.lang().send(sender, "messages.usage-name", "command", commandName);
            return null;
        }
        AutoCraft craft = plugin.getCraftManager().get(args[0]);
        if (craft == null) {
            plugin.lang().send(sender, "messages.not-found", "name", args[0]);
            return null;
        }
        return craft;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        List<String> out = new ArrayList<>();
        String name = command.getName().toLowerCase();
        boolean needsName = name.equals("editcraft") || name.equals("givecraft") || name.equals("delcraft");
        if (needsName && args.length == 1 && sender.hasPermission("tuchetao.admin")) {
            String prefix = args[0].toLowerCase();
            for (String craftName : plugin.getCraftManager().names())
                if (craftName.toLowerCase().startsWith(prefix)) out.add(craftName);
        }
        return out;
    }
}
