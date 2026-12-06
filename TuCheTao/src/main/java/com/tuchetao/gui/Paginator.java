package com.tuchetao.gui;

import com.tuchetao.data.LanguageManager;
import com.tuchetao.util.ItemUtil;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/**
 * Tien ich phan trang dung chung cho moi danh sach (offer, cong thuc, rank...).
 * Tu dong tinh so trang va chi hien nut dieu huong khi THUC SU co trang do.
 */
public final class Paginator {

    private Paginator() {}

    /** Tong so trang (toi thieu 1). */
    public static int totalPages(int itemCount, int perPage) {
        if (perPage <= 0) return 1;
        return Math.max(1, (int) Math.ceil(itemCount / (double) perPage));
    }

    /** Ep trang ve khoang hop le [0, totalPages-1]. */
    public static int clamp(int page, int itemCount, int perPage) {
        int max = totalPages(itemCount, perPage) - 1;
        return Math.max(0, Math.min(page, max));
    }

    /** Lay phan du lieu thuoc trang hien tai. */
    public static <T> List<T> slice(List<T> all, int page, int perPage) {
        int from = Math.min(page * perPage, all.size());
        int to = Math.min(from + perPage, all.size());
        return all.subList(from, to);
    }

    /**
     * Dat nut "Trang Truoc" / "Trang Sau" + chi bao trang hien tai.
     * Chi ve nut khi con trang de di -> giao dien sach se.
     */
    public static void render(Inventory inv, LanguageManager lang,
                              int page, int totalPages,
                              int slotPrev, int slotInfo, int slotNext) {
        String current = String.valueOf(page + 1);
        String total = String.valueOf(totalPages);

        if (page > 0) {
            inv.setItem(slotPrev, ItemUtil.button(Material.SPECTRAL_ARROW,
                    lang.get("gui.btn-prev-page"),
                    lang.getList("gui.btn-prev-page-lore", "page", String.valueOf(page))));
        } else {
            inv.setItem(slotPrev, ItemUtil.markHint(ItemUtil.button(
                    Material.GRAY_STAINED_GLASS_PANE, "&8—", null)));
        }

        if (page < totalPages - 1) {
            inv.setItem(slotNext, ItemUtil.button(Material.SPECTRAL_ARROW,
                    lang.get("gui.btn-next-page"),
                    lang.getList("gui.btn-next-page-lore", "page", String.valueOf(page + 2))));
        } else {
            inv.setItem(slotNext, ItemUtil.markHint(ItemUtil.button(
                    Material.GRAY_STAINED_GLASS_PANE, "&8—", null)));
        }

        if (slotInfo >= 0) {
            ItemStack info = ItemUtil.button(Material.BOOK,
                    lang.get("gui.page-indicator", "current", current, "total", total),
                    lang.getList("gui.page-indicator-lore", "current", current, "total", total));
            inv.setItem(slotInfo, ItemUtil.markHint(info));
        }
    }
}
