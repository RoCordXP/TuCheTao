package com.tuchetao.listener;

import com.tuchetao.TuCheTao;
import com.tuchetao.craft.AutoCraft;
import com.tuchetao.util.ItemUtil;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class InteractListener implements Listener {

    private final TuCheTao plugin;
    private final Map<UUID, Long> clickCooldown = new ConcurrentHashMap<>();

    public InteractListener(TuCheTao plugin) {
        this.plugin = plugin;
    }

    /**
     * KHONG dung ignoreCancelled: khi chuot phai vao KHONG KHI, Bukkit thuong
     * danh dau event la "cancelled" san (vi khong co block de tuong tac) -> neu
     * bo qua event da cancel thi may se khong bao gio kich hoat duoc tren khong khi.
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;   // chi tay chinh, tranh fire 2 lan
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        // Lay thang tu tay chinh: chac chan hon event.getItem() khi click khong khi
        ItemStack item = player.getInventory().getItemInMainHand();
        String id = ItemUtil.getId(item);
        if (id == null) return;

        event.setCancelled(true);
        event.setUseItemInHand(Event.Result.DENY);
        event.setUseInteractedBlock(Event.Result.DENY);

        // Chong double-fire (mot so phien ban ban 2 event cho 1 cu click)
        long now = System.currentTimeMillis();
        Long last = clickCooldown.get(player.getUniqueId());
        if (last != null && now - last < 250L) return;
        clickCooldown.put(player.getUniqueId(), now);

        AutoCraft craft = plugin.getCraftManager().get(id);
        if (craft == null) {
            plugin.lang().send(player, "messages.not-found", "name", id);
            return;
        }
        if (plugin.getCraftManager().isActive(player.getUniqueId(), id)) {
            plugin.lang().send(player, "messages.already-active");
            return;
        }

        // Dang ky may: CHUA bat /autocraft van LUU binh thuong (ben qua dang xuat),
        // chi khac la may chua chay cho den khi nguoi choi bat che do len.
        boolean modeOn = plugin.getCraftManager().isModeOn(player.getUniqueId());
        if (!plugin.getCraftManager().activate(player, craft)) return;

        // Tru dung 1 vat pham tren tay chinh (ghi lai ro rang de chac chan dong bo)
        if (item.getAmount() <= 1) player.getInventory().setItemInMainHand(null);
        else {
            item.setAmount(item.getAmount() - 1);
            player.getInventory().setItemInMainHand(item);
        }
        player.updateInventory();

        long seconds = plugin.getCraftManager().effectiveSeconds(player, craft);
        if (modeOn) {
            plugin.lang().send(player, "messages.activated",
                    "name", id, "time", String.valueOf(seconds));
        } else {
            // Da luu nhung chua kich hoat -> nhac bat /autocraft
            plugin.lang().send(player, "messages.saved-pending",
                    "name", id, "time", String.valueOf(seconds));
        }

        if (plugin.getConfig().getBoolean("settings.activation-sound", true))
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.7f, modeOn ? 1.4f : 1.0f);
        if (plugin.getConfig().getBoolean("settings.activation-effect", true))
            player.getWorld().spawnParticle(Particle.END_ROD, player.getLocation().add(0, 1.2, 0),
                    24, 0.4, 0.6, 0.4, 0.02);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        // Khoi phuc che do + cac may da luu cua nguoi choi
        plugin.getCraftManager().handleJoin(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.getCraftManager().handleQuit(event.getPlayer().getUniqueId());
        plugin.getTradeManager().handleQuit(event.getPlayer().getUniqueId());
        clickCooldown.remove(event.getPlayer().getUniqueId());
    }
}
