package com.tuchetao.craft;

import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class AutoCraft {

    private final String name;
    private ItemStack icon;
    private long defaultSeconds = 60L;
    private final List<RankTime> rankTimes = new ArrayList<>();
    private final List<CraftRecipe> recipes = new ArrayList<>();

    public AutoCraft(String name) {
        this.name = name;
    }

    public String getName() { return name; }

    public ItemStack getIcon() { return icon; }
    public void setIcon(ItemStack icon) { this.icon = icon; }

    public long getDefaultSeconds() { return defaultSeconds; }
    public void setDefaultSeconds(long defaultSeconds) {
        this.defaultSeconds = Math.max(1L, defaultSeconds);
    }

    public List<RankTime> getRankTimes() { return rankTimes; }
    public List<CraftRecipe> getRecipes() { return recipes; }

    public RankTime findRank(String rankName) {
        for (RankTime rank : rankTimes)
            if (rank.getName().equalsIgnoreCase(rankName)) return rank;
        return null;
    }

    public boolean hasValidRecipe() {
        for (CraftRecipe recipe : recipes)
            if (recipe.getOutput() != null && !recipe.getInputs().isEmpty()) return true;
        return false;
    }
}
