package com.tuchetao.gui;

import com.tuchetao.TuCheTao;
import com.tuchetao.craft.AutoCraft;
import com.tuchetao.craft.CraftRecipe;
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

/** Danh sach cong thuc: Left-click = Setup, Right-click = Xoa, nut + = tao moi qua chat. */
public class RecipeListGui extends TuGui {

    private static final int[] CONTENT = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };
    private static final int SLOT_BACK = 45;
    private static final int SLOT_PREV = 47;
    private static final int SLOT_PAGE = 48;
    private static final int SLOT_NEW = 49;
    private static final int SLOT_NEXT = 51;
    private static final int SLOT_SAVE = 53;

    private final AutoCraft craft;
    private final List<CraftRecipe> view = new ArrayList<>();
    private int page = 0;

    public RecipeListGui(TuCheTao plugin, AutoCraft craft) {
        super(plugin);
        this.craft = craft;
    }

    public RecipeListGui(TuCheTao plugin, AutoCraft craft, int page) {
        super(plugin);
        this.craft = craft;
        this.page = page;
    }

    @Override
    protected void build() {
        List<CraftRecipe> recipes = craft.getRecipes();
        int perPage = CONTENT.length;
        page = Paginator.clamp(page, recipes.size(), perPage);
        int totalPages = Paginator.totalPages(recipes.size(), perPage);

        inv = Bukkit.createInventory(this, 54, t("gui.recipes-title-page",
                "name", craft.getName(),
                "current", String.valueOf(page + 1),
                "total", String.valueOf(totalPages)));
        fillBorder(Material.BLACK_STAINED_GLASS_PANE);
        view.clear();
        view.addAll(Paginator.slice(recipes, page, perPage));

        for (int i = 0; i < view.size(); i++) {
            CraftRecipe recipe = view.get(i);

            ItemStack icon = recipe.getOutput() != null
                    ? recipe.getOutput().clone()
                    : new ItemStack(Material.CHEST);
            ItemMeta meta = icon.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(t("gui.recipe-entry-name", "recipe", recipe.getName()));
                meta.setLore(list("gui.recipe-entry-lore",
                        "inputs", String.valueOf(recipe.getInputs().size()),
                        "output", ItemUtil.displayName(recipe.getOutput()).replace("&f", "")));
                icon.setItemMeta(meta);
            }
            inv.setItem(CONTENT[i], icon);
        }

        inv.setItem(SLOT_NEW, ItemUtil.button(Material.NETHER_STAR,
                t("gui.btn-new"), list("gui.btn-new-lore")));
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
        if (raw == SLOT_PREV) { turnPage(player, -1); return; }
        if (raw == SLOT_NEXT) { turnPage(player, 1); return; }
        if (raw == SLOT_SAVE) {
            plugin.getStorage().saveAsync(craft);
            plugin.lang().send(player, "messages.saved");
            return;
        }
        if (raw == SLOT_PREV) { turnPage(player, -1); return; }
        if (raw == SLOT_NEXT) { turnPage(player, 1); return; }
        if (raw == SLOT_NEW) {
            plugin.getChatInput().ask(player, "messages.prompt-recipe-name", (p, name) -> {
                CraftRecipe recipe = new CraftRecipe(name.trim());
                craft.getRecipes().add(recipe);
                plugin.lang().send(p, "messages.recipe-created", "recipe", name.trim());
                int last = Paginator.totalPages(craft.getRecipes().size(), CONTENT.length) - 1;
                new RecipeSetupGui(plugin, craft, recipe, last).open(p);
            });
            return;
        }

        int index = indexOfContent(raw);
        if (index < 0 || index >= view.size()) return;
        CraftRecipe recipe = view.get(index);

        if (event.getClick().isRightClick()) {                 // Xoa cong thuc
            craft.getRecipes().remove(recipe);
            plugin.getStorage().saveAsync(craft);
            plugin.lang().send(player, "messages.recipe-deleted", "recipe", recipe.getName());
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 0.8f);
            refresh(player);
        } else if (event.getClick().isLeftClick()) {           // Setup cong thuc
            new RecipeSetupGui(plugin, craft, recipe, page).open(player);
        }
    }

    private void turnPage(Player player, int delta) {
        int totalPages = Paginator.totalPages(craft.getRecipes().size(), CONTENT.length);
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
