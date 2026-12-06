package com.tuchetao.craft;

import com.tuchetao.util.ItemUtil;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class CraftRecipe {

    private String name;
    private final List<ItemStack> inputs = new ArrayList<>();
    private ItemStack output;

    public CraftRecipe(String name) {
        this.name = name;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public List<ItemStack> getInputs() { return inputs; }

    /**
     * Dat lai toan bo nguyen lieu - LUON GOP cac item trung NBT theo tong so luong.
     * 64+64 -> 128 · 64+1 -> 65 · 1+1+1 -> 3 · khac NBT thi giu rieng.
     */
    public void setInputs(List<ItemStack> items) {
        inputs.clear();
        inputs.addAll(ItemUtil.mergeSimilar(items));
    }

    /**
     * Chuan hoa du lieu da co (goi sau khi doc tu file yml).
     * Nho vay cong thuc luu tu ban cu - con tach roi 2 entry x64 - tu dong
     * duoc gop thanh 1 entry x128, tinh toan khong con sai nua.
     */
    public void normalizeInputs() {
        if (inputs.size() < 2) return;
        List<ItemStack> merged = ItemUtil.mergeSimilar(inputs);
        if (merged.size() == inputs.size()) return;
        inputs.clear();
        inputs.addAll(merged);
    }

    public ItemStack getOutput() { return output; }
    public void setOutput(ItemStack output) { this.output = output; }

    /** Kiem tra kho do co du nguyen lieu cho 1 lan che tao khong. */
    public boolean hasAll(Inventory inv) {
        return countPossible(inv) > 0;
    }

    /**
     * Dem xem voi so nguyen lieu DANG CO trong kho do thi che tao duoc BAO NHIEU LAN.
     * Tra ve so lan it nhat trong tat ca nguyen lieu (nut that co chai).
     */
    public int countPossible(Inventory inv) {
        if (inputs.isEmpty()) return 0;
        ItemStack[] contents = inv.getStorageContents();
        int max = Integer.MAX_VALUE;

        for (ItemStack need : inputs) {
            if (need.getAmount() <= 0) continue;
            int have = 0;
            for (ItemStack stack : contents)
                if (stack != null && stack.isSimilar(need)) have += stack.getAmount();
            max = Math.min(max, have / need.getAmount());
            if (max == 0) return 0;
        }
        return max == Integer.MAX_VALUE ? 0 : max;
    }

    /** Tru nguyen lieu cho 1 lan che tao. */
    public void consume(Inventory inv) {
        consume(inv, 1);
    }

    /** Tru nguyen lieu cho NHIEU lan che tao cung luc (che tao hang loat). */
    public void consume(Inventory inv, int times) {
        if (times <= 0) return;
        ItemStack[] contents = inv.getStorageContents();
        for (ItemStack need : inputs) {
            int remaining = need.getAmount() * times;
            for (int i = 0; i < contents.length && remaining > 0; i++) {
                ItemStack stack = contents[i];
                if (stack == null || !stack.isSimilar(need)) continue;
                if (stack.getAmount() > remaining) {
                    stack.setAmount(stack.getAmount() - remaining);
                    remaining = 0;
                } else {
                    remaining -= stack.getAmount();
                    contents[i] = null;
                }
            }
        }
        inv.setStorageContents(contents);
    }
}
