package com.tuchetao.gui;

import com.tuchetao.TuCheTao;
import com.tuchetao.craft.AutoCraft;
import com.tuchetao.util.ItemUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

/**
 * GUI dat icon: nhap 1 vat pham trong kho do (da co name/lore)
 * de lam icon dai dien. Nhap lai o icon de xoa. Co Save + Back.
 */
public class IconGui extends TuGui {

    private static final int SLOT_PREVIEW = 13;
    private static final int SLOT_BACK = 18;
    private static final int SLOT_SAVE = 26;

    private final AutoCraft craft;

    public IconGui(TuCheTao plugin, AutoCraft craft) {
        super(plugin);
        this.craft = craft;
    }

    private ItemStack hintItem() {
        return ItemUtil.markHint(ItemUtil.button(Material.LIME_DYE,
                t("gui.btn-icon-hint"), list("gui.icon-hint-lore")));
    }

    @Override
    protected void build() {
        inv = Bukkit.createInventory(this, 27, t("gui.icon-title", "name", craft.getName()));
        fillBorder(Material.GRAY_STAINED_GLASS_PANE);

        if (ItemUtil.isEmpty(craft.getIcon())) inv.setItem(SLOT_PREVIEW, hintItem());
        else {
            ItemStack icon = craft.getIcon().clone();
            icon.setAmount(1);
            inv.setItem(SLOT_PREVIEW, icon);
        }

        inv.setItem(SLOT_BACK, ItemUtil.button(Material.ARROW,
                t("gui.btn-back"), list("gui.btn-back-lore")));
        inv.setItem(SLOT_SAVE, ItemUtil.button(Material.EMERALD,
                t("gui.btn-save"), list("gui.btn-save-lore", "name", craft.getName())));
    }

    @Override
    public void onClick(Player player, InventoryClickEvent event) {
        event.setCancelled(true);
        int raw = event.getRawSlot();

        if (raw == SLOT_BACK && event.getClickedInventory() == inv) {
            new MainEditGui(plugin, craft).open(player);
            return;
        }
        if (raw == SLOT_SAVE && event.getClickedInventory() == inv) {
            save(player);
            return;
        }

        // Nhap lai o preview -> xoa icon hien tai
        if (raw == SLOT_PREVIEW && event.getClickedInventory() == inv) {
            inv.setItem(SLOT_PREVIEW, hintItem());
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1f);
            return;
        }

        // Nhap 1 vat pham trong kho do -> copy lam icon (giu nguyen name/lore)
        if (raw >= inv.getSize()) {
            ItemStack clicked = event.getCurrentItem();
            if (!ItemUtil.isEmpty(clicked)) {
                ItemStack icon = clicked.clone();
                icon.setAmount(1);
                inv.setItem(SLOT_PREVIEW, icon);
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
            }
        }
    }

    private void save(Player player) {
        ItemStack icon = inv.getItem(SLOT_PREVIEW);
        if (ItemUtil.isEmpty(icon) || ItemUtil.isHint(icon)) {
            plugin.lang().send(player, "messages.icon-empty");
            return;
        }
        craft.setIcon(icon.clone());
        plugin.getStorage().saveAsync(craft);
        plugin.lang().send(player, "messages.icon-set", "name", craft.getName());
        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.2f);
        new MainEditGui(plugin, craft).open(player);
    }
}
