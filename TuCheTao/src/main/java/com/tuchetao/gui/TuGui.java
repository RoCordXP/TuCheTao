package com.tuchetao.gui;

import com.tuchetao.TuCheTao;
import com.tuchetao.util.ItemUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/** Lop nen cho moi GUI cua plugin: Holder pattern, vien kinh, helper language. */
public abstract class TuGui implements InventoryHolder {

    protected final TuCheTao plugin;
    protected Inventory inv;

    protected TuGui(TuCheTao plugin) {
        this.plugin = plugin;
    }

    protected abstract void build();
    public abstract void onClick(Player player, InventoryClickEvent event);

    public void open(Player player) {
        build();
        player.openInventory(inv);
    }

    /** Rebuild + mo lai (dung sau khi du lieu thay doi). */
    protected void refresh(Player player) {
        build();
        player.openInventory(inv);
    }

    @Override
    public Inventory getInventory() { return inv; }

    /** Vien kinh cho khung ngoai cua GUI. */
    protected void fillBorder(Material material) {
        ItemStack pane = ItemUtil.pane(material);
        int size = inv.getSize();
        for (int i = 0; i < 9 && i < size; i++) inv.setItem(i, pane);
        for (int i = size - 9; i < size; i++) inv.setItem(i, pane);
        for (int row = 1; row < size / 9 - 1; row++) {
            inv.setItem(row * 9, pane);
            inv.setItem(row * 9 + 8, pane);
        }
    }

    protected String t(String key, String... placeholders) {
        return plugin.lang().get(key, placeholders);
    }

    protected List<String> list(String key, String... placeholders) {
        return plugin.lang().getList(key, placeholders);
    }
}
