package com.tuchetao.gui;

import com.tuchetao.TuCheTao;
import com.tuchetao.craft.CraftRecipe;
import com.tuchetao.trade.TradeShop;
import com.tuchetao.util.ItemUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/** Danh sach offer cua Trade GUI: Left = Setup, Right = Xoa, nut + = tao moi qua chat. */
public class TradeOfferListGui extends TuGui {

    private static final int[] CONTENT = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };
    private static final int SLOT_BACK = 45;
    private static final int SLOT_PREV = 47;
    private static final int SLOT_NEW = 49;
    private static final int SLOT_PAGE = 48;
    private static final int SLOT_NEXT = 51;
    private static final int SLOT_SAVE = 53;

    private final TradeShop shop;
    private final List<CraftRecipe> view = new ArrayList<>();
    private int page = 0;

    public TradeOfferListGui(TuCheTao plugin, TradeShop shop) {
        super(plugin);
        this.shop = shop;
    }

    public TradeOfferListGui(TuCheTao plugin, TradeShop shop, int page) {
        super(plugin);
        this.shop = shop;
        this.page = page;
    }

    @Override
    protected void build() {
        List<CraftRecipe> offers = shop.getOffers();
        int perPage = CONTENT.length;
        page = Paginator.clamp(page, offers.size(), perPage);
        int totalPages = Paginator.totalPages(offers.size(), perPage);

        inv = Bukkit.createInventory(this, 54, t("gui.trade-offers-title-page",
                "name", shop.getName(),
                "current", String.valueOf(page + 1),
                "total", String.valueOf(totalPages)));
        fillBorder(Material.BLACK_STAINED_GLASS_PANE);
        view.clear();
        view.addAll(Paginator.slice(offers, page, perPage));

        for (int i = 0; i < view.size(); i++) {
            CraftRecipe offer = view.get(i);
            ItemStack icon = offer.getOutput() != null
                    ? offer.getOutput().clone()
                    : new ItemStack(Material.BARRIER);
            ItemMeta meta = icon.getItemMeta();
            if (meta != null) {
                // Giu nguyen lore goc cua thanh pham roi moi noi phan quan ly
                List<String> lore = new ArrayList<>();
                if (meta.hasLore() && meta.getLore() != null) {
                    lore.addAll(meta.getLore());
                    lore.add("");
                }
                lore.addAll(list("gui.trade-offer-entry-lore",
                        "inputs", String.valueOf(offer.getInputs().size()),
                        "output", ItemUtil.displayName(offer.getOutput()).replace("&f", "")));

                meta.setDisplayName(t("gui.trade-offer-entry-name", "offer", offer.getName()));
                meta.setLore(lore);
                icon.setItemMeta(meta);
            }
            inv.setItem(CONTENT[i], icon);
        }

        inv.setItem(SLOT_NEW, ItemUtil.button(Material.NETHER_STAR,
                t("gui.btn-trade-new"), list("gui.btn-trade-new-lore")));
        inv.setItem(SLOT_BACK, ItemUtil.button(Material.ARROW,
                t("gui.btn-back"), list("gui.btn-back-lore")));
        inv.setItem(SLOT_SAVE, ItemUtil.button(Material.EMERALD,
                t("gui.btn-save"), list("gui.btn-save-lore", "name", shop.getName())));

        // Nut sang trang: chi hien khi that su con trang truoc/sau
        Paginator.render(inv, plugin.lang(), page, totalPages, SLOT_PREV, SLOT_PAGE, SLOT_NEXT);
    }

    @Override
    public void onClick(Player player, InventoryClickEvent event) {
        event.setCancelled(true);
        if (event.getClickedInventory() != inv) return;
        int raw = event.getRawSlot();

        if (raw == SLOT_BACK) { new TradeEditGui(plugin, shop).open(player); return; }
        if (raw == SLOT_PREV) { turnPage(player, -1); return; }
        if (raw == SLOT_NEXT) { turnPage(player, 1); return; }
        if (raw == SLOT_SAVE) {
            plugin.getTradeStorage().saveAsync(shop);
            plugin.lang().send(player, "messages.saved");
            return;
        }
        if (raw == SLOT_PREV) { turnPage(player, -1); return; }
        if (raw == SLOT_NEXT) { turnPage(player, 1); return; }
        if (raw == SLOT_NEW) {
            plugin.getChatInput().ask(player, "messages.prompt-offer-name", (p, name) -> {
                CraftRecipe offer = new CraftRecipe(name.trim());
                shop.getOffers().add(offer);
                plugin.lang().send(p, "messages.offer-created", "offer", name.trim());
                // Mo setup, nho trang de quay lai dung cho (offer moi nam o trang cuoi)
                int last = Paginator.totalPages(shop.getOffers().size(), CONTENT.length) - 1;
                new TradeOfferSetupGui(plugin, shop, offer, last).open(p);
            });
            return;
        }

        int index = indexOfContent(raw);
        if (index < 0 || index >= view.size()) return;
        CraftRecipe offer = view.get(index);

        if (event.getClick().isRightClick()) {
            shop.getOffers().remove(offer);
            plugin.getTradeStorage().saveAsync(shop);
            plugin.lang().send(player, "messages.offer-deleted", "offer", offer.getName());
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 0.8f);
            refresh(player);
        } else if (event.getClick().isLeftClick()) {
            new TradeOfferSetupGui(plugin, shop, offer, page).open(player);
        }
    }

    /** Lat trang (+1 / -1), tu dong bo qua neu khong con trang. */
    private void turnPage(Player player, int delta) {
        int perPage = CONTENT.length;
        int totalPages = Paginator.totalPages(shop.getOffers().size(), perPage);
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
}
