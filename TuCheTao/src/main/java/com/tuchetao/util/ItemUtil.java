package com.tuchetao.util;

import com.tuchetao.TuCheTao;
import com.tuchetao.craft.AutoCraft;
import com.tuchetao.data.LanguageManager;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

public final class ItemUtil {

    private static NamespacedKey craftKey;
    private static NamespacedKey hintKey;

    private ItemUtil() {}

    public static void init(TuCheTao plugin) {
        craftKey = new NamespacedKey(plugin, "autocraft");
        hintKey = new NamespacedKey(plugin, "gui_hint");
    }

    /* -------- PDC dinh danh vat pham AutoCraft -------- */

    public static void tag(ItemStack item, String id) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;
        meta.getPersistentDataContainer().set(craftKey, PersistentDataType.STRING, id);
        item.setItemMeta(meta);
    }

    /** Tra ve ten AutoCraft gan trong vat pham, hoac null. */
    public static String getId(ItemStack item) {
        if (isEmpty(item)) return null;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return null;
        return meta.getPersistentDataContainer().get(craftKey, PersistentDataType.STRING);
    }

    /* -------- Danh dau item "goi y" trong GUI (khong duoc lay lam icon) -------- */

    public static ItemStack markHint(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
        meta.getPersistentDataContainer().set(hintKey, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    public static boolean isHint(ItemStack item) {
        if (isEmpty(item)) return false;
        ItemMeta meta = item.getItemMeta();
        return meta != null && meta.getPersistentDataContainer().has(hintKey, PersistentDataType.BYTE);
    }

    /* -------- Helper dung item -------- */

    public static boolean isEmpty(ItemStack item) {
        return item == null || item.getType().isAir();
    }

    public static ItemStack button(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            if (lore != null) meta.setLore(lore);
            meta.addItemFlags(ItemFlag.values());
            item.setItemMeta(meta);
        }
        return item;
    }

    public static ItemStack pane(Material material) {
        return button(material, "§r ", null);
    }

    /* -------- Doc / ghi ItemStack an toan -------- */

    /**
     * Doc ItemStack tu YAML theo CACH AN TOAN TOAN BO.
     *
     * Tuy phien ban Bukkit/Paper, khi doc lai file .yml mot trong 2 truong hop xay ra:
     *   (a) SnakeYAML da tu deserialize "==: org.bukkit.inventory.ItemStack" -> ItemStack
     *   (b) van con la Map thô {==, type, v, ...}
     * Cach cu chi kiem tra "instanceof ItemStack" -> truong hop (b) bi BO QUA IN SILENCE:
     * output = null, inputs rong -> GUI trong sach -> autosave ghi de -> MAT ITEM.
     * Nen bay gio doc ca 2 truong hop, truong hop nao cung tra duoc ItemStack.
     */
    public static ItemStack read(Object value) {
        if (value instanceof ItemStack item) return item;
        if (value instanceof java.util.Map<?, ?> map) {
            try {
                @SuppressWarnings("unchecked")
                java.util.Map<String, Object> cast =
                        (java.util.Map<String, Object>) map;
                return ItemStack.deserialize(cast);
            } catch (Throwable ignored) {
                return null;   // khong phai ItemStack -> bo qua, khong loi toan bo
            }
        }
        return null;
    }

    /**
     * Doc 1 danh sach nguyen lieu da duoc luu. Ho tro ca:
     *  - dinh dang MOI  : recipes-count + recipes.N.input.M  (section phang, khong qua Map)
     *  - dinh dang CU   : recipes -> list of map (legacy, tu cac ban truoc)
     */
    public static void readInputList(org.bukkit.configuration.ConfigurationSection section,
                                     String prefix, List<ItemStack> out) {
        int count = section.getInt(prefix + "-count", -1);
        if (count >= 0) {
            for (int i = 0; i < count; i++) {
                ItemStack item = read(section.get(prefix + "." + i));
                if (item != null) out.add(item);
            }
            return;
        }
        // Legacy: list of item maps
        List<?> raw = section.getList(prefix);
        if (raw == null) return;
        for (Object o : raw) {
            ItemStack item = read(o);
            if (item != null) out.add(item);
        }
    }

    /**
     * Gioi han serialize cua Minecraft 1.20.5+ (Purpur/Paper/Spigot):
     * ItemStack.serialize() chi chap nhan amount trong [1;99].
     * Amount vuot qua (vi du 128 tu viec gop stack) se lam yml.save() ném
     * IllegalStateException -> KHONG luu duoc -> mat du lieu sau restart.
     */
    private static final int SERIALIZE_MAX = 99;

    /**
     * Chuan hoa 1 vat pham de an toan ghi xuong YAML:
     * amount < 1 -> null (bo qua) ; amount vuot gioi han -> clamp ve gioi han.
     */
    public static ItemStack sanitize(ItemStack item) {
        if (isEmpty(item)) return null;
        int amount = item.getAmount();
        if (amount < 1) return null;
        ItemStack copy = item.clone();
        int limit = Math.max(1, Math.min(copy.getMaxStackSize(), SERIALIZE_MAX));
        if (amount > limit) {
            copy.setAmount(limit);
        }
        return copy;
    }

    /**
     * Phan mot yeu cau thanh nhieu muc nho de ghi duoc (moi muc <= gioi han).
     * 128 -> [64, 64] ; doc lai se duoc normalizeInputs() gop thanh 128 nhu cu.
     */
    public static List<ItemStack> forSave(ItemStack item) {
        List<ItemStack> out = new ArrayList<>();
        if (isEmpty(item) || item.getAmount() < 1) return out;
        int limit = Math.max(1, Math.min(item.getMaxStackSize(), SERIALIZE_MAX));
        int remaining = item.getAmount();
        while (remaining > 0) {
            ItemStack part = item.clone();
            int take = Math.min(limit, remaining);
            part.setAmount(take);
            remaining -= take;
            out.add(part);
        }
        return out;
    }

    /** Ghi 1 danh sach nguyen lieu theo dinh dang phang moi (khong qua Map). */
    public static void writeInputList(org.bukkit.configuration.file.YamlConfiguration yml,
                                      String prefix, List<ItemStack> items) {
        List<ItemStack> expanded = new ArrayList<>();
        for (ItemStack item : items) expanded.addAll(forSave(item));   // chia nho truoc khi ghi
        yml.set(prefix + "-count", expanded.size());
        for (int i = 0; i < expanded.size(); i++)
            yml.set(prefix + "." + i, expanded.get(i));
    }

    /* -------- Gop / tach nguyen lieu -------- */

    /**
     * GOP cac o cung loai (trung NBT) thanh 1 yeu cau duy nhat.
     * Vi du: dat 2 o GOLD_INGOT x64 -> tra ve 1 ItemStack GOLD_INGOT x128.
     * isSimilar() bo qua so luong nhung so sanh day du NBT nen chi gop dung loai.
     */
    public static List<ItemStack> mergeSimilar(List<ItemStack> items) {
        List<ItemStack> out = new ArrayList<>();
        for (ItemStack item : items) {
            if (isEmpty(item)) continue;
            boolean merged = false;
            for (ItemStack exist : out) {
                if (exist.isSimilar(item)) {
                    exist.setAmount(exist.getAmount() + item.getAmount());
                    merged = true;
                    break;
                }
            }
            if (!merged) out.add(item.clone());
        }
        return out;
    }

    /** Tom tat danh sach yeu cau: "Gold Ingot x65, Diamond x3" - de bao cho admin. */
    public static String summarize(List<ItemStack> items) {
        StringBuilder sb = new StringBuilder();
        for (ItemStack item : items) {
            if (sb.length() > 0) sb.append("&7, ");
            sb.append("&f").append(displayName(item).replace("&f", ""))
              .append(" &8x&f").append(item.getAmount());
        }
        return sb.toString();
    }

    /**
     * TACH 1 yeu cau lon thanh nhieu o de hien thi tren luoi.
     * Vi du: x128 -> 2 o x64. Chi phuc vu hien thi, du lieu goc van la x128.
     */
    public static List<ItemStack> splitForDisplay(ItemStack item) {
        List<ItemStack> out = new ArrayList<>();
        if (isEmpty(item)) return out;
        int remaining = item.getAmount();
        int max = Math.max(1, item.getMaxStackSize());
        while (remaining > 0) {
            ItemStack part = item.clone();
            int amount = Math.min(max, remaining);
            part.setAmount(amount);
            remaining -= amount;
            out.add(part);
        }
        return out;
    }

    /** Ten hien thi dep cua vat pham: uu tien custom name, fallback ten Material. */
    public static String displayName(ItemStack item) {
        if (isEmpty(item)) return "?";
        ItemMeta meta = item.getItemMeta();
        if (meta != null && meta.hasDisplayName()) return meta.getDisplayName();
        String raw = item.getType().name().toLowerCase().replace('_', ' ');
        return "&f" + raw;
    }

    /**
     * Vat pham AutoCraft trao cho nguoi choi qua /givecraft.
     *
     * GIU NGUYEN TEN VA LORE CUA ICON da set trong /editcraft:
     *   - Icon co custom name -> dung dung ten do (khong ghi de).
     *   - Icon co lore        -> giu nguyen lore do.
     * Chi khi icon KHONG co name/lore thi moi lay mau tu language.yml.
     * Nho vay admin dat icon the nao, nguoi choi nhan y het nhu vay.
     */
    public static ItemStack buildCraftItem(AutoCraft craft, LanguageManager lang) {
        boolean hasIcon = !isEmpty(craft.getIcon());
        ItemStack base = hasIcon ? craft.getIcon().clone() : new ItemStack(Material.CRAFTING_TABLE);
        base.setAmount(1);

        ItemMeta meta = base.getItemMeta();
        if (meta != null) {
            // Ten: uu tien ten cua icon
            if (!meta.hasDisplayName())
                meta.setDisplayName(lang.get("items.give-name", "name", craft.getName()));

            // Lore: giu nguyen lore cua icon, chi bo sung khi icon khong co lore
            if (!meta.hasLore() || meta.getLore() == null || meta.getLore().isEmpty())
                meta.setLore(lang.getList("items.give-lore",
                        "name", craft.getName(),
                        "time", String.valueOf(craft.getDefaultSeconds())));

            meta.addItemFlags(ItemFlag.values());
            base.setItemMeta(meta);
        }
        tag(base, craft.getName());
        return base;
    }
}
