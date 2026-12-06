package com.tuchetao.gui;

import com.tuchetao.TuCheTao;
import com.tuchetao.craft.AutoCraft;
import com.tuchetao.util.ItemUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

/** Menu chinh cua /editcraft: Set Icon, Cong Thuc, Thoi Gian + Save/Back. */
public class MainEditGui extends TuGui {

    private static final int SLOT_ICON = 11;
    private static final int SLOT_RECIPES = 13;
    private static final int SLOT_TIME = 15;
    private static final int SLOT_BACK = 18;
    private static final int SLOT_SAVE = 26;

    private final AutoCraft craft;

    public MainEditGui(TuCheTao plugin, AutoCraft craft) {
        super(plugin);
        this.craft = craft;
    }

    @Override
    protected void build() {
        inv = Bukkit.createInventory(this, 27, t("gui.main-title", "name", craft.getName()));
        fillBorder(Material.BLACK_STAINED_GLASS_PANE);

        inv.setItem(SLOT_ICON, ItemUtil.button(Material.ITEM_FRAME,
                t("gui.btn-set-icon"), list("gui.btn-set-icon-lore")));
        inv.setItem(SLOT_RECIPES, ItemUtil.button(Material.CRAFTING_TABLE,
                t("gui.btn-recipes"), list("gui.btn-recipes-lore")));
        inv.setItem(SLOT_TIME, ItemUtil.button(Material.CLOCK,
                t("gui.btn-time"), list("gui.btn-time-lore")));
        inv.setItem(SLOT_BACK, ItemUtil.button(Material.ARROW,
                t("gui.btn-back"), list("gui.btn-back-lore")));
        inv.setItem(SLOT_SAVE, ItemUtil.button(Material.EMERALD,
                t("gui.btn-save"), list("gui.btn-save-lore", "name", craft.getName())));
    }

    @Override
    public void onClick(Player player, InventoryClickEvent event) {
        event.setCancelled(true);
        if (event.getClickedInventory() != inv) return;

        switch (event.getRawSlot()) {
            case SLOT_ICON -> new IconGui(plugin, craft).open(player);
            case SLOT_RECIPES -> new RecipeListGui(plugin, craft).open(player);
            case SLOT_TIME -> new TimeGui(plugin, craft).open(player);
            case SLOT_BACK -> player.closeInventory();
            case SLOT_SAVE -> {
                plugin.getStorage().saveAsync(craft);
                plugin.lang().send(player, "messages.saved");
                player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.2f);
            }
            default -> { /* vien kinh */ }
        }
    }
}
