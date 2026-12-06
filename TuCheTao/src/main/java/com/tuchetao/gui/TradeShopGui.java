package com.tuchetao.gui;

import com.tuchetao.TuCheTao;
import com.tuchetao.craft.CraftRecipe;
import com.tuchetao.trade.TradeManager;
import com.tuchetao.trade.TradeShop;
import com.tuchetao.util.ItemUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * GUI trade cho nguoi choi (/tradegui <ten>).
 * - Hien san VAT PHAM MUON CHE TAO RA (output) o moi o.
 * - Lore liet ke nguyen lieu can + danh dau du (✔) / thieu (✖) theo NBT that.
 * - Click: du nguyen lieu moi trade duoc; thieu -> bao loi, khong mat gi.
 *   Chuot trai = 1 lan · Shift+trai = trade toi da · Chuot phai = 8 lan.
 */
public class TradeShopGui extends TuGui {

    private final TradeShop shop;
    private final List<CraftRecipe> view = new ArrayList<>();
    private Player viewer;
    private int page = 0;

    public TradeShopGui(TuCheTao plugin, TradeShop shop) {
        super(plugin);
        this.shop = shop;
    }

    public TradeShopGui(TuCheTao plugin, TradeShop shop, int page) {
        super(plugin);
        this.shop = shop;
        this.page = page;
    }

    @Override
    public void open(Player player) {
        this.viewer = player;
        super.open(player);
    }

    @Override
    protected void build() {
        int size = shop.getRows() * 9;
        List<CraftRecipe> offers = shop.validOffers();
        List<Integer> slots = contentSlots(size);
        int perPage = slots.size();

        page = Paginator.clamp(page, offers.size(), perPage);
        int totalPages = Paginator.totalPages(offers.size(), perPage);

        // KHONG bao gio hien ten shop trong GUI nguoi choi -> khong ai biet ten
        // ma go lenh /tradegui mo duoc. Chi admin moi biet ten qua /edittrade.
        String base = shop.getTitle().isEmpty()
                ? t("gui.trade-shop-title")                    // key khong chua {name}
                : t("gui.trade-shop-title-custom", "title", shop.getTitle());
        // Nhieu trang -> ghi them "(2/5)" vao tieu de
        String title = totalPages > 1
                ? base + t("gui.trade-shop-title-suffix",
                           "current", String.valueOf(page + 1),
                           "total", String.valueOf(totalPages))
                : base;

        inv = Bukkit.createInventory(this, size, title);
        fillBorder(Material.BLACK_STAINED_GLASS_PANE);
        view.clear();
        view.addAll(Paginator.slice(offers, page, perPage));

        for (int i = 0; i < view.size(); i++)
            inv.setItem(slots.get(i), renderOffer(view.get(i)));

        // Thanh dieu huong o hang cuoi: < [trang] >
        if (totalPages > 1) {
            int last = size - 9;
            Paginator.render(inv, plugin.lang(), page, totalPages,
                    last + 3, last + 4, last + 5);
        }
    }

    /** Cac o giua (tru vien) cua GUI. */
    private List<Integer> contentSlots(int size) {
        List<Integer> slots = new ArrayList<>();
        for (int i = 9; i < size - 9; i++)
            if (i % 9 != 0 && i % 9 != 8) slots.add(i);
        return slots;
    }

    /**
     * Ve 1 offer: icon = thanh pham that (giu nguyen NBT, name VA LORE GOC),
     * sau do noi them phan yeu cau + trang thai ben duoi.
     */
    private ItemStack renderOffer(CraftRecipe offer) {
        ItemStack icon = offer.getOutput().clone();          // GIU NGUYEN NBT thanh pham
        ItemMeta meta = icon.getItemMeta();
        if (meta == null) return icon;

        TradeManager manager = plugin.getTradeManager();
        boolean enough = viewer != null && manager.hasAll(viewer.getInventory(), offer);
        long cooldown = viewer == null ? 0L : manager.remainingCooldown(viewer, shop, offer);

        // 1) GIU NGUYEN lore goc cua vat pham (neu co)
        List<String> lore = new ArrayList<>();
        if (meta.hasLore() && meta.getLore() != null) {
            lore.addAll(meta.getLore());
            lore.add("");                                     // 1 dong trong ngan cach cho thoang
        }

        // 2) Phan yeu cau nguyen lieu (danh dau du/thieu theo NBT)
        lore.addAll(list("gui.trade-item-lore-header"));
        for (ItemStack need : offer.getInputs()) {
            int have = 0;
            if (viewer != null)
                for (ItemStack stack : viewer.getInventory().getStorageContents())
                    if (TradeManager.matches(stack, need)) have += stack.getAmount();

            boolean ok = have >= need.getAmount();
            lore.addAll(list(ok ? "gui.trade-item-need-ok" : "gui.trade-item-need-missing",
                    "item", ItemUtil.displayName(need).replace("&f", ""),
                    "need", String.valueOf(need.getAmount()),
                    "have", String.valueOf(have)));
        }

        // 3) Trang thai: san sang / thieu do / dang cho
        lore.add("");
        if (cooldown > 0)
            lore.addAll(list("gui.trade-item-cooldown", "time", String.valueOf(cooldown)));
        else
            lore.addAll(list(enough ? "gui.trade-item-ready" : "gui.trade-item-lack"));

        meta.setLore(lore);
        icon.setItemMeta(meta);
        return icon;
    }

    @Override
    public void onClick(Player player, InventoryClickEvent event) {
        event.setCancelled(true);                    // GUI chi doc - khong lay item ra duoc
        if (event.getClickedInventory() != inv) return;

        int raw = event.getRawSlot();
        int size = inv.getSize();
        int totalPages = Paginator.totalPages(shop.validOffers().size(), contentSlots(size).size());

        // Nut lat trang o hang cuoi
        if (totalPages > 1) {
            int last = size - 9;
            if (raw == last + 3 && page > 0) { turnPage(player, -1); return; }
            if (raw == last + 5 && page < totalPages - 1) { turnPage(player, 1); return; }
        }

        int index = contentSlots(size).indexOf(raw);
        if (index < 0 || index >= view.size()) return;

        CraftRecipe offer = view.get(index);
        ClickType click = event.getClick();
        int times = switch (click) {
            case SHIFT_LEFT, SHIFT_RIGHT -> Integer.MAX_VALUE;   // trade toi da
            case RIGHT -> 8;
            default -> 1;
        };

        TradeManager.Result result = plugin.getTradeManager().trade(player, shop, offer, times);
        switch (result) {
            case OK -> {
                plugin.lang().send(player, "messages.trade-success",
                        "item", ItemUtil.displayName(offer.getOutput()).replace("&f", ""));
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_YES, 0.8f, 1.2f);
            }
            case MISSING_ITEMS -> {
                plugin.lang().send(player, "messages.trade-missing");
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.8f, 1.0f);
            }
            case INVENTORY_FULL -> {
                plugin.lang().send(player, "messages.trade-full");
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.7f, 0.6f);
            }
            case COOLDOWN -> {
                plugin.lang().send(player, "messages.trade-cooldown", "time",
                        String.valueOf(plugin.getTradeManager().remainingCooldown(player, shop, offer)));
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.7f, 0.8f);
            }
            case INVALID -> plugin.lang().send(player, "messages.trade-invalid");
        }

        refresh(player);     // ve lai lore: so luong da doi
    }

    private void turnPage(Player player, int delta) {
        page += delta;
        player.playSound(player.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 0.8f, 1.1f);
        refresh(player);
    }
}
