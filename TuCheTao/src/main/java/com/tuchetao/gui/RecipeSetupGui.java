package com.tuchetao.gui;

import com.tuchetao.TuCheTao;
import com.tuchetao.craft.AutoCraft;
import com.tuchetao.craft.CraftRecipe;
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
 * GUI setup cong thuc - vien KINH XAM (GRAY_STAINED_GLASS_PANE).
 * - Chuot trai  : dat / thay doi cac o nguyen lieu can thiet (inputs)
 * - Chuot phai  : gan / bo gan o nguyen lieu thanh pham (output)
 * - Save + Back dieu huong day du.
 */
public class RecipeSetupGui extends TuGui {

    /** Luoi NGUYEN LIEU VAO (inputs) - ben trai vach ngan. */
    private static final int[] CONTENT = {
            10, 11, 12, 13,
            19, 20, 21, 22,
            28, 29, 30, 31
    };
    /** Vach ngan KINH XAM: tach ro khu inputs voi o thanh pham. */
    private static final int[] DIVIDER = {15, 24, 33};
    /** O THANH PHAM (output) co dinh - luon o giua, vien kinh xam bao quanh. */
    private static final int SLOT_OUTPUT = 25;
    private static final int[] OUTPUT_FRAME = {16, 34};

    private static final int SLOT_BACK = 36;
    private static final int SLOT_INFO = 40;
    private static final int SLOT_SAVE = 44;

    private final AutoCraft craft;
    private final CraftRecipe recipe;
    private final int returnPage;      // quay lai dung trang vua xem

    public RecipeSetupGui(TuCheTao plugin, AutoCraft craft, CraftRecipe recipe) {
        this(plugin, craft, recipe, 0);
    }

    public RecipeSetupGui(TuCheTao plugin, AutoCraft craft, CraftRecipe recipe, int returnPage) {
        super(plugin);
        this.craft = craft;
        this.recipe = recipe;
        this.returnPage = returnPage;
    }

    @Override
    protected void build() {
        inv = Bukkit.createInventory(this, 45, t("gui.setup-title", "name", recipe.getName()));
        fillBorder(Material.GRAY_STAINED_GLASS_PANE);

        // Vach ngan + khung kinh xam lam noi bat o thanh pham
        ItemStack divider = ItemUtil.markHint(ItemUtil.button(Material.GRAY_STAINED_GLASS_PANE,
                t("gui.divider-name"), list("gui.divider-lore")));
        for (int slot : DIVIDER) inv.setItem(slot, divider);
        for (int slot : OUTPUT_FRAME) inv.setItem(slot, divider);

        // Nguyen lieu vao - tach yeu cau lon ra nhieu o (x128 -> 2 o x64)
        int i = 0;
        for (ItemStack input : recipe.getInputs()) {
            for (ItemStack part : ItemUtil.splitForDisplay(input)) {
                if (i >= CONTENT.length) break;
                inv.setItem(CONTENT[i++], part);
            }
        }

        // O thanh pham: co san thi hien, chua co thi dat kinh xam danh dau cho
        if (recipe.getOutput() != null) inv.setItem(SLOT_OUTPUT, recipe.getOutput().clone());
        else inv.setItem(SLOT_OUTPUT, ItemUtil.markHint(ItemUtil.button(
                Material.LIGHT_GRAY_STAINED_GLASS_PANE,
                t("gui.output-empty"), list("gui.output-empty-lore"))));

        inv.setItem(SLOT_BACK, ItemUtil.button(Material.ARROW,
                t("gui.btn-back"), list("gui.btn-back-lore")));
        inv.setItem(SLOT_SAVE, ItemUtil.button(Material.EMERALD,
                t("gui.btn-save"), list("gui.btn-save-lore", "name", craft.getName())));
        inv.setItem(SLOT_INFO, infoItem());
    }

    private ItemStack infoItem() {
        return ItemUtil.button(Material.HOPPER,
                t("gui.setup-hint"), list("gui.setup-hint-lore", "slot", String.valueOf(SLOT_OUTPUT)));
    }

    private boolean isContent(int raw) {
        for (int slot : CONTENT) if (slot == raw) return true;
        return false;
    }

    /** O trong dau tien tren luoi nguyen lieu. */
    private int firstFreeContentSlot() {
        for (int slot : CONTENT)
            if (ItemUtil.isEmpty(inv.getItem(slot))) return slot;
        return -1;
    }

    /** Dat ban sao SO LUONG 1 vao luoi (hoac o output). */
    private void placeCopy(Player player, ItemStack source, int slot) {
        ItemStack copy = source.clone();
        copy.setAmount(1);
        inv.setItem(slot, copy);
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
    }

    @Override
    public void onClick(Player player, InventoryClickEvent event) {
        int raw = event.getRawSlot();
        ClickType click = event.getClick();

        // LUON huy thao tac goc: khong bao gio nhac / lay / stack item cua nguoi choi
        event.setCancelled(true);

        /* ---------- Click ngay TRONG KHO DO nguoi choi ---------- */
        if (raw >= inv.getSize()) {
            ItemStack clicked = event.getCurrentItem();
            if (ItemUtil.isEmpty(clicked)) return;

            if (click == ClickType.RIGHT) {
                // Chuot phai: dua len O THANH PHAM voi so luong 1
                placeCopy(player, clicked, SLOT_OUTPUT);
                inv.setItem(SLOT_INFO, infoItem());
            } else if (click == ClickType.LEFT) {
                // Chuot trai: dua len luoi NGUYEN LIEU voi so luong 1
                int free = firstFreeContentSlot();
                if (free >= 0) placeCopy(player, clicked, free);
            }
            return;                                   // vat pham goc GIU NGUYEN tuyet doi
        }

        /* ---------- Click trong GUI ---------- */
        if (raw == SLOT_BACK) { new RecipeListGui(plugin, craft, returnPage).open(player); return; }
        if (raw == SLOT_SAVE) { save(player); return; }

        // O thanh pham: trai = tang so luong, phai = giam / xoa
        if (raw == SLOT_OUTPUT) {
            adjustAmount(player, SLOT_OUTPUT, click);
            return;
        }
        if (!isContent(raw)) return;                  // vien kinh / vach ngan -> bo qua

        // O nguyen lieu: trai = tang so luong, phai = giam (ve 0 thi xoa)
        adjustAmount(player, raw, click);
    }

    /**
     * Chuot trai: +1 so luong (shift +8) · Chuot phai: -1 (shift -8, het thi xoa o).
     * Nho vay chinh so luong nguyen lieu ngay trong GUI, khong can keo tha.
     */
    private void adjustAmount(Player player, int slot, ClickType click) {
        ItemStack item = inv.getItem(slot);
        if (ItemUtil.isEmpty(item) || ItemUtil.isHint(item)) return;

        int step = (click == ClickType.SHIFT_LEFT || click == ClickType.SHIFT_RIGHT) ? 8 : 1;
        boolean up = (click == ClickType.LEFT || click == ClickType.SHIFT_LEFT);
        int amount = item.getAmount() + (up ? step : -step);

        if (amount <= 0) {                            // ve 0 -> xoa o
            if (slot == SLOT_OUTPUT) {
                inv.setItem(slot, ItemUtil.markHint(ItemUtil.button(
                        Material.LIGHT_GRAY_STAINED_GLASS_PANE,
                        t("gui.output-empty"), list("gui.output-empty-lore"))));
                inv.setItem(SLOT_INFO, infoItem());
            } else {
                inv.setItem(slot, null);
            }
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
        if (ItemUtil.isHint(output)) output = null;   // van con la kinh xam danh dau
        if (raw.isEmpty() || ItemUtil.isEmpty(output)) {
            plugin.lang().send(player, "messages.recipe-need-io");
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

        recipe.setInputs(inputs);          // setInputs tu gop lan nua cho chac
        recipe.setOutput(output.clone());

        plugin.getStorage().saveAsync(craft);
        plugin.lang().send(player, "messages.recipe-saved", "recipe", recipe.getName());
        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.2f);
        new RecipeListGui(plugin, craft, returnPage).open(player);
    }
}
