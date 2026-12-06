package com.tuchetao.command;

import com.tuchetao.TuCheTao;
import com.tuchetao.gui.TradeEditGui;
import com.tuchetao.gui.TradeShopGui;
import com.tuchetao.trade.TradeShop;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class TradeCommand implements CommandExecutor, TabCompleter {

    private final TuCheTao plugin;

    public TradeCommand(TuCheTao plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        switch (command.getName().toLowerCase()) {
            case "createtrade" -> handleCreate(sender, args);
            case "edittrade"   -> handleEdit(sender, args);
            case "deltrade"    -> handleDelete(sender, args);
            case "tradegui"    -> handleOpen(sender, args);
            default -> { return false; }
        }
        return true;
    }

    /* ---------------- /createtrade <ten> ---------------- */
    private void handleCreate(CommandSender sender, String[] args) {
        if (!requireAdmin(sender)) return;
        if (args.length < 1) {
            plugin.lang().send(sender, "messages.usage-name", "command", "createtrade");
            return;
        }
        String name = args[0];
        if (plugin.getTradeManager().exists(name)) {
            plugin.lang().send(sender, "messages.trade-exists", "name", name);
            return;
        }
        plugin.getTradeManager().create(name);
        plugin.lang().send(sender, "messages.trade-created", "name", name);
    }

    /* ---------------- /edittrade <ten> ---------------- */
    private void handleEdit(CommandSender sender, String[] args) {
        if (!requireAdmin(sender)) return;
        Player player = requirePlayer(sender);
        if (player == null) return;
        TradeShop shop = findShop(sender, args, "edittrade");
        if (shop == null) return;
        new TradeEditGui(plugin, shop).open(player);
    }

    /* ---------------- /deltrade <ten> ---------------- */
    private void handleDelete(CommandSender sender, String[] args) {
        if (!requireAdmin(sender)) return;
        TradeShop shop = findShop(sender, args, "deltrade");
        if (shop == null) return;
        plugin.getTradeManager().delete(shop.getName());
        plugin.lang().send(sender, "messages.trade-deleted", "name", shop.getName());
    }

    /**
     * /tradegui <ten> [nguoi_choi]
     * Moi nguoi choi deu mo duoc GUI cua minh; admin co the mo ho nguoi khac.
     */
    private void handleOpen(CommandSender sender, String[] args) {
        if (args.length < 1) {
            plugin.lang().send(sender, "messages.usage-name", "command", "tradegui");
            return;
        }
        TradeShop shop = plugin.getTradeManager().get(args[0]);
        if (shop == null) {
            plugin.lang().send(sender, "messages.trade-not-found", "name", args[0]);
            return;
        }
        if (shop.validOffers().isEmpty()) {
            plugin.lang().send(sender, "messages.trade-empty", "name", shop.getName());
            return;
        }

        Player target;
        if (args.length >= 2 && sender.hasPermission("tuchetao.admin")) {
            target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                plugin.lang().send(sender, "messages.player-offline", "name", args[1]);
                return;
            }
        } else {
            target = requirePlayer(sender);
            if (target == null) return;
        }
        new TradeShopGui(plugin, shop).open(target);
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

    private TradeShop findShop(CommandSender sender, String[] args, String commandName) {
        if (args.length < 1) {
            plugin.lang().send(sender, "messages.usage-name", "command", commandName);
            return null;
        }
        TradeShop shop = plugin.getTradeManager().get(args[0]);
        if (shop == null) {
            plugin.lang().send(sender, "messages.trade-not-found", "name", args[0]);
            return null;
        }
        return shop;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        List<String> out = new ArrayList<>();
        String name = command.getName().toLowerCase();

        if (args.length == 1) {
            if (!sender.hasPermission("tuchetao.admin")) return out;
            if (name.equals("createtrade")) return out;          // ten tu dat
            // /tradegui KHONG goi y ten shop -> khong lo ten cua cac cua hang hien ra
            if (name.equals("tradegui")) return out;
            String prefix = args[0].toLowerCase();
            for (String shopName : plugin.getTradeManager().names())
                if (shopName.toLowerCase().startsWith(prefix)) out.add(shopName);
        } else if (args.length == 2 && name.equals("tradegui") && sender.hasPermission("tuchetao.admin")) {
            String prefix = args[1].toLowerCase();
            for (Player p : Bukkit.getOnlinePlayers())
                if (p.getName().toLowerCase().startsWith(prefix)) out.add(p.getName());
        }
        return out;
    }
}
