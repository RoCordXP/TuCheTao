package com.tuchetao.gui;

import com.tuchetao.TuCheTao;
import com.tuchetao.craft.AutoCraft;
import com.tuchetao.craft.RankTime;
import com.tuchetao.util.ItemUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * GUI thoi gian:
 * - Nut DONG HO: thoi gian mac dinh cho moi nguoi choi.
 * - Nut SAO NETHER: tao thoi gian theo rank/permission
 *   (lore hien permission can thiet de duoc giam thoi gian AutoCraft).
 * - Left-click rank = sua giay, Right-click rank = xoa. Save + Back day du.
 */
public class TimeGui extends TuGui {

    private static final int[] CONTENT = {
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };
    private static final int SLOT_DEFAULT = 20;
    private static final int SLOT_CREATE = 24;
    private static final int SLOT_BACK = 45;
    private static final int SLOT_PREV = 47;
    private static final int SLOT_PAGE = 49;
    private static final int SLOT_NEXT = 51;
    private static final int SLOT_SAVE = 53;

    private final AutoCraft craft;
    private final List<RankTime> view = new ArrayList<>();
    private int page = 0;

    public TimeGui(TuCheTao plugin, AutoCraft craft) {
        super(plugin);
        this.craft = craft;
    }

    @Override
    protected void build() {
        List<RankTime> ranks = craft.getRankTimes();
        int perPage = CONTENT.length;
        page = Paginator.clamp(page, ranks.size(), perPage);
        int totalPages = Paginator.totalPages(ranks.size(), perPage);

        inv = Bukkit.createInventory(this, 54, t("gui.time-title-page",
                "name", craft.getName(),
                "current", String.valueOf(page + 1),
                "total", String.valueOf(totalPages)));
        fillBorder(Material.BLACK_STAINED_GLASS_PANE);
        view.clear();

        inv.setItem(SLOT_DEFAULT, ItemUtil.button(Material.CLOCK,
                t("gui.btn-default-time"),
                list("gui.btn-default-time-lore", "time", String.valueOf(craft.getDefaultSeconds()))));
        inv.setItem(SLOT_CREATE, ItemUtil.button(Material.NETHER_STAR,
                t("gui.btn-rank-create"), list("gui.btn-rank-create-lore")));

        view.addAll(Paginator.slice(ranks, page, perPage));
        for (int i = 0; i < view.size(); i++) {
            RankTime rank = view.get(i);
            inv.setItem(CONTENT[i], ItemUtil.button(Material.PAPER, "&e" + rank.getName(),
                    list("gui.rank-entry-lore",
                            "perm", rank.getPermission(),
                            "time", String.valueOf(rank.getSeconds()))));
        }

        inv.setItem(SLOT_BACK, ItemUtil.button(Material.ARROW,
                t("gui.btn-back"), list("gui.btn-back-lore")));
        inv.setItem(SLOT_SAVE, ItemUtil.button(Material.EMERALD,
                t("gui.btn-save"), list("gui.btn-save-lore", "name", craft.getName())));

        Paginator.render(inv, plugin.lang(), page, totalPages, SLOT_PREV, SLOT_PAGE, SLOT_NEXT);
    }

    @Override
    public void onClick(Player player, InventoryClickEvent event) {
        event.setCancelled(true);
        if (event.getClickedInventory() != inv) return;
        int raw = event.getRawSlot();

        if (raw == SLOT_BACK) { new MainEditGui(plugin, craft).open(player); return; }
        if (raw == SLOT_SAVE) {
            plugin.getStorage().saveAsync(craft);
            plugin.lang().send(player, "messages.saved");
            return;
        }

        if (raw == SLOT_DEFAULT) {
            plugin.getChatInput().ask(player, "messages.prompt-time", (p, msg) -> {
                Long value = parseNumber(msg);
                if (value == null) { plugin.lang().send(p, "messages.invalid-number"); return; }
                craft.setDefaultSeconds(value);
                plugin.getStorage().saveAsync(craft);
                plugin.lang().send(p, "messages.time-set", "time", String.valueOf(value));
                refresh(p);
            });
            return;
        }

        if (raw == SLOT_CREATE) {
            plugin.getChatInput().ask(player, "messages.prompt-rank", (p, msg) -> {
                String[] parts = msg.split(";");
                if (parts.length != 3) { plugin.lang().send(p, "messages.invalid-format"); return; }
                Long seconds = parseNumber(parts[2]);
                if (seconds == null) { plugin.lang().send(p, "messages.invalid-number"); return; }
                RankTime rank = new RankTime(parts[0].trim(), parts[1].trim(), seconds);
                craft.getRankTimes().add(rank);
                plugin.getStorage().saveAsync(craft);
                plugin.lang().send(p, "messages.rank-added",
                        "name", rank.getName(), "time", String.valueOf(rank.getSeconds()));
                refresh(p);
            });
            return;
        }

        int index = indexOfContent(raw);
        if (index < 0 || index >= view.size()) return;
        RankTime rank = view.get(index);

        if (event.getClick().isRightClick()) {
            craft.getRankTimes().remove(rank);
            plugin.getStorage().saveAsync(craft);
            plugin.lang().send(player, "messages.rank-deleted", "name", rank.getName());
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 0.8f);
            refresh(player);
        } else if (event.getClick().isLeftClick()) {
            plugin.getChatInput().ask(player, "messages.prompt-time-rank", (p, msg) -> {
                Long value = parseNumber(msg);
                if (value == null) { plugin.lang().send(p, "messages.invalid-number"); return; }
                rank.setSeconds(value);
                plugin.getStorage().saveAsync(craft);
                plugin.lang().send(p, "messages.rank-updated",
                        "name", rank.getName(), "time", String.valueOf(value));
                refresh(p);
            }, "name", rank.getName());
        }
    }

    private void turnPage(Player player, int delta) {
        int totalPages = Paginator.totalPages(craft.getRankTimes().size(), CONTENT.length);
        int target = page + delta;
        if (target < 0 || target >= totalPages) return;
        page = target;
        player.playSound(player.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 0.8f, 1.1f);
        refresh(player);
    }

    private int indexOfContent(int raw) {
        for (int i = 0; i < CONTENT.length; i++)
            if (CONTENT[i] == raw) return i;
        return -1;
    }

    private Long parseNumber(String raw) {
        try {
            long value = Long.parseLong(raw.trim());
            return value > 0 ? value : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
