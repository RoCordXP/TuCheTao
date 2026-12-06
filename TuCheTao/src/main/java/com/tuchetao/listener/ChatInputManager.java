package com.tuchetao.listener;

import com.tuchetao.TuCheTao;
import com.tuchetao.util.SchedulerAdapter;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

/**
 * Bat tin nhan chat ke tiep cua nguoi choi de nhap du lieu cho GUI.
 * Dung AsyncPlayerChatEvent (legacy) de tuong thich Spigot/Paper/Purpur/Folia.
 * Go "huy" hoac "cancel" de huy thao tac.
 */
@SuppressWarnings("deprecation")
public class ChatInputManager implements Listener {

    private final TuCheTao plugin;
    private final Map<UUID, BiConsumer<Player, String>> pending = new ConcurrentHashMap<>();

    public ChatInputManager(TuCheTao plugin) {
        this.plugin = plugin;
    }

    public void ask(Player player, String promptKey, BiConsumer<Player, String> action, String... placeholders) {
        player.closeInventory();
        plugin.lang().send(player, promptKey, placeholders);
        pending.put(player.getUniqueId(), action);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncPlayerChatEvent event) {
        BiConsumer<Player, String> action = pending.remove(event.getPlayer().getUniqueId());
        if (action == null) return;

        event.setCancelled(true);
        String message = event.getMessage().trim();

        // Quay lai dung thread cua nguoi choi (region-safe tren Folia)
        SchedulerAdapter.entity(plugin, event.getPlayer(), () -> {
            if (message.equalsIgnoreCase("huy") || message.equalsIgnoreCase("cancel")) {
                plugin.lang().send(event.getPlayer(), "messages.input-cancelled");
                return;
            }
            action.accept(event.getPlayer(), message);
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        pending.remove(event.getPlayer().getUniqueId());
    }
}
