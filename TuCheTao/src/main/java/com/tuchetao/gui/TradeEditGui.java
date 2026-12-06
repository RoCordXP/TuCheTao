package com.tuchetao.gui;

import com.tuchetao.TuCheTao;
import com.tuchetao.trade.TradeShop;
import com.tuchetao.util.ItemUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

/**
 * Menu chinh cua /edittrade.
 * Giong MainEditGui nhung KHONG co nut Set Icon (theo yeu cau):
 *   - Tao Nguyen Lieu Trade (danh sach offer)
 *   - Set Thoi Gian (cooldown mac dinh + theo rank)
 *   - Save / Back
 */
public class TradeEditGui extends TuGui {

    private static final int SLOT_OFFERS = 11;
    private static final int SLOT_TIME = 15;
    private static final int SLOT_PREVIEW = 13;
    private static final int SLOT_BACK = 18;
    private static final int SLOT_SAVE = 26;

    private final TradeShop shop;

    public TradeEditGui(TuCheTao plugin, TradeShop shop) {
        super(plugin);
        this.shop = shop;
    }

    @Override
    protected void build() {
        inv = Bukkit.createInventory(this, 27, t("gui.trade-main-title", "name", shop.getName()));
        fillBorder(Material.BLACK_STAINED_GLASS_PANE);

        inv.setItem(SLOT_OFFERS, ItemUtil.button(Material.CHEST,
                t("gui.btn-trade-offers"), list("gui.btn-trade-offers-lore",
                        "count", String.valueOf(shop.getOffers().size()))));
        inv.setItem(SLOT_PREVIEW, ItemUtil.button(Material.ENDER_EYE,
                t("gui.btn-trade-preview"), list("gui.btn-trade-preview-lore", "name", shop.getName())));
        inv.setItem(SLOT_TIME, ItemUtil.button(Material.CLOCK,
                t("gui.btn-trade-time"), list("gui.btn-trade-time-lore",
                        "time", String.valueOf(shop.getDefaultCooldown()))));

        inv.setItem(SLOT_BACK, ItemUtil.button(Material.ARROW,
                t("gui.btn-back"), list("gui.btn-back-lore")));
        inv.setItem(SLOT_SAVE, ItemUtil.button(Material.EMERALD,
                t("gui.btn-save"), list("gui.btn-save-lore", "name", shop.getName())));
    }

    @Override
    public void onClick(Player player, InventoryClickEvent event) {
        event.setCancelled(true);
        if (event.getClickedInventory() != inv) return;

        switch (event.getRawSlot()) {
            case SLOT_OFFERS -> new TradeOfferListGui(plugin, shop).open(player);
            case SLOT_TIME -> new TradeTimeGui(plugin, shop).open(player);
            case SLOT_PREVIEW -> new TradeShopGui(plugin, shop).open(player);   // xem thu GUI that
            case SLOT_BACK -> player.closeInventory();
            case SLOT_SAVE -> {
                plugin.getTradeStorage().saveAsync(shop);
                plugin.lang().send(player, "messages.saved");
                player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.2f);
            }
            default -> { }
        }
    }
}
