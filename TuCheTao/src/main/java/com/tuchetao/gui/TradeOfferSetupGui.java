package com.tuchetao.gui;

import com.tuchetao.TuCheTao;
import com.tuchetao.craft.CraftRecipe;
import com.tuchetao.trade.TradeShop;
import com.tuchetao.util.ItemUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Setup 1 offer - giao dien giong RecipeSetupGui:
 *   Kho do : chuot TRAI = them nguyen lieu can, chuot PHAI = dat thanh pham (x1)
 *   Luoi   : chuot TRAI = +1 so luong (shift +8), chuot PHAI = -1 (ve 0 = xoa)
 * Vat pham duoc clone NGUYEN VEN NBT nen trade se doi hoi dung item do.
 */
public class TradeOfferSetupGui extends TuGui {

    private static final int[] CONTENT = {
            10, 11, 12, 13,
            19, 20, 21, 22,
            28, 29, 30, 31
    };
    private static final int[] DIVIDER = {15, 24, 33};
    private static final int SLOT_OUTPUT = 25;
    private static final int[] OUTPUT_FRAME = {16, 34};

    private static final int SLOT_BACK = 36;
    private static final int SLOT_INFO = 40;
    private static final int SLOT_SAVE = 44;

    private final TradeShop shop;
    private final CraftRecipe offer;
    private final int returnPage;      // quay lai dung trang vua xem

    public TradeOfferSetupGui(TuCheTao plugin, TradeShop shop, CraftRecipe offer) {
        this(plugin, shop, offer, 0);
    }

    public TradeOfferSetupGui(TuCheTao plugin, TradeShop shop, CraftRecipe offer, int returnPage) {
        super(plugin);
        this.shop = shop;
        this.offer = offer;
        this.returnPage = returnPage;
    }

    @Override
    protected void build() {
        inv = Bukkit.createInventory(this, 45, t("gui.trade-setup-title", "name", offer.getName()));
        fillBorder(Material.GRAY_STAINED_GLASS_PANE);

        ItemStack divider = ItemUtil.markHint(ItemUtil.button(Material.GRAY_STAINED_GLASS_PANE,
                t("gui.divider-name"), list("gui.divider-lore")));
        for (int slot : DIVIDER) inv.setItem(slot, divider);
        for (int slot : OUTPUT_FRAME) inv.setItem(slot, divider);

        // Tach yeu cau lon ra nhieu o de hien thi (x128 -> 2 o x64)
        int i = 0;
        for (ItemStack input : offer.getInputs()) {
            for (ItemStack part : ItemUtil.splitForDisplay(input)) {
                if (i >= CONTENT.length) break;
                inv.setItem(CONTENT[i++], part);
            }
        }

        if (offer.getOutput() != null) inv.setItem(SLOT_OUTPUT, offer.getOutput().clone());
        else inv.setItem(SLOT_OUTPUT, ItemUtil.markHint(ItemUtil.button(
                Material.LIGHT_GRAY_STAINED_GLASS_PANE,
                t("gui.output-empty"), list("gui.output-empty-lore"))));

        inv.setItem(SLOT_BACK, ItemUtil.button(Material.ARROW,
                t("gui.btn-back"), list("gui.btn-back-lore")));
        inv.setItem(SLOT_SAVE, ItemUtil.button(Material.EMERALD,
                t("gui.btn-save"), list("gui.btn-save-lore", "name", shop.getName())));
        inv.setItem(SLOT_INFO, ItemUtil.button(Material.HOPPER,
                t("gui.trade-setup-hint"), list("gui.trade-setup-hint-lore",
                        "slot", String.valueOf(SLOT_OUTPUT))));
    }

    private boolean isContent(int raw) {
        for (int slot : CONTENT) if (slot == raw) return true;
        return false;
    }

    private int firstFreeContentSlot() {
        for (int slot : CONTENT)
            if (ItemUtil.isEmpty(inv.getItem(slot))) return slot;
        return -1;
    }

    private void placeCopy(Player player, ItemStack source, int slot) {
        ItemStack copy = source.clone();      // CLONE giu nguyen 100% NBT
        copy.setAmount(1);
        inv.setItem(slot, copy);
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
    }

    @Override
    public void onClick(Player player, InventoryClickEvent event) {
        int raw = event.getRawSlot();
        ClickType click = event.getClick();
        event.setCancelled(true);              // khong bao gio nhac item cua nguoi choi

        if (raw >= inv.getSize()) {            // click trong kho do
            ItemStack clicked = event.getCurrentItem();
            if (ItemUtil.isEmpty(clicked)) return;
            if (click == ClickType.RIGHT) placeCopy(player, clicked, SLOT_OUTPUT);
            else if (click == ClickType.LEFT) {
                int free = firstFreeContentSlot();
                if (free >= 0) placeCopy(player, clicked, free);
            }
            return;
        }

        if (raw == SLOT_BACK) { new TradeOfferListGui(plugin, shop, returnPage).open(player); return; }
        if (raw == SLOT_SAVE) { save(player); return; }
        if (raw == SLOT_OUTPUT || isContent(raw)) adjustAmount(player, raw, click);
    }

    private void adjustAmount(Player player, int slot, ClickType click) {
        ItemStack item = inv.getItem(slot);
        if (ItemUtil.isEmpty(item) || ItemUtil.isHint(item)) return;

        int step = (click == ClickType.SHIFT_LEFT || click == ClickType.SHIFT_RIGHT) ? 8 : 1;
        boolean up = (click == ClickType.LEFT || click == ClickType.SHIFT_LEFT);
        int amount = item.getAmount() + (up ? step : -step);

        if (amount <= 0) {
            if (slot == SLOT_OUTPUT)
                inv.setItem(slot, ItemUtil.markHint(ItemUtil.button(
                        Material.LIGHT_GRAY_STAINED_GLASS_PANE,
                        t("gui.output-empty"), list("gui.output-empty-lore"))));
            else inv.setItem(slot, null);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 0.8f);
            return;
        }

        item.setAmount(Math.min(amount, item.getMaxStackSize()));
        inv.setItem(slot, item);
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, up ? 1.4f : 1.0f);
    }

    private void save(Player player) {
        List<ItemStack> raw = new ArrayList<>();
        for (int slot : CONTENT) {
            ItemStack item = inv.getItem(slot);
            if (!ItemUtil.isEmpty(item) && !ItemUtil.isHint(item)) raw.add(item.clone());
        }

        ItemStack output = inv.getItem(SLOT_OUTPUT);
        if (ItemUtil.isHint(output)) output = null;
        if (raw.isEmpty() || ItemUtil.isEmpty(output)) {
            plugin.lang().send(player, "messages.offer-need-io");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.7f, 0.6f);
            return;
        }

        // GOP cac o cung loai theo TONG SO LUONG: 64+64 -> 128, 64+1 -> 65, 1+1+1 -> 3
        List<ItemStack> inputs = ItemUtil.mergeSimilar(raw);
        if (inputs.size() < raw.size())
            plugin.lang().send(player, "messages.inputs-merged",
                    "from", String.valueOf(raw.size()),
                    "to", String.valueOf(inputs.size()),
                    "summary", ItemUtil.summarize(inputs));

        offer.setInputs(inputs);          // setInputs tu gop lan nua cho chac
        offer.setOutput(output.clone());

        plugin.getTradeStorage().saveAsync(shop);
        plugin.lang().send(player, "messages.offer-saved", "offer", offer.getName());
        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.2f);
        new TradeOfferListGui(plugin, shop, returnPage).open(player);
    }
}
