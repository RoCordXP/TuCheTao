package com.tuchetao.trade;

import com.tuchetao.craft.CraftRecipe;
import com.tuchetao.craft.RankTime;

import java.util.ArrayList;
import java.util.List;

/**
 * Mot Trade GUI: danh sach offer (nguyen lieu vao -> thanh pham)
 * + cooldown giua 2 lan trade (mac dinh / theo rank-permission).
 * KHONG co icon - theo dung yeu cau /edittrade bo phan set icon.
 */
public class TradeShop {

    private final String name;
    private String title = "";                 // tieu de GUI, rong = lay tu language.yml
    private int rows = 5;                      // so hang hien thi (3..6)
    private long defaultCooldown = 0L;         // giay, 0 = khong gioi han
    private final List<RankTime> rankCooldowns = new ArrayList<>();
    private final List<CraftRecipe> offers = new ArrayList<>();

    public TradeShop(String name) {
        this.name = name;
    }

    public String getName() { return name; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title == null ? "" : title; }

    public int getRows() { return rows; }
    public void setRows(int rows) { this.rows = Math.max(3, Math.min(6, rows)); }

    public long getDefaultCooldown() { return defaultCooldown; }
    public void setDefaultCooldown(long seconds) { this.defaultCooldown = Math.max(0L, seconds); }

    public List<RankTime> getRankCooldowns() { return rankCooldowns; }
    public List<CraftRecipe> getOffers() { return offers; }

    /** Offer hop le = co du nguyen lieu vao va thanh pham. */
    public List<CraftRecipe> validOffers() {
        List<CraftRecipe> out = new ArrayList<>();
        for (CraftRecipe offer : offers)
            if (offer.getOutput() != null && !offer.getInputs().isEmpty()) out.add(offer);
        return out;
    }

    public CraftRecipe findOffer(String offerName) {
        for (CraftRecipe offer : offers)
            if (offer.getName().equalsIgnoreCase(offerName)) return offer;
        return null;
    }
}
