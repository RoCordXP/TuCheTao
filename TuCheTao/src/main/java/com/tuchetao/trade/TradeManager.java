package com.tuchetao.trade;

import com.tuchetao.TuCheTao;
import com.tuchetao.craft.CraftRecipe;
import com.tuchetao.craft.RankTime;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class TradeManager {

    /** Ket qua kiem tra 1 luot trade. */
    public enum Result { OK, MISSING_ITEMS, INVENTORY_FULL, COOLDOWN, INVALID }

    private final TuCheTao plugin;
    private final Map<String, TradeShop> shops = new LinkedHashMap<>();
    // uuid -> (shop#offer -> thoi diem duoc trade tiep)
    private final Map<UUID, Map<String, Long>> cooldowns = new ConcurrentHashMap<>();

    public TradeManager(TuCheTao plugin) {
        this.plugin = plugin;
        shops.putAll(plugin.getTradeStorage().loadAll());
    }

    /* ----------------- CRUD ----------------- */

    public TradeShop get(String name) { return shops.get(name); }
    public boolean exists(String name) { return shops.containsKey(name); }
    public Collection<TradeShop> all() { return shops.values(); }
    public List<String> names() { return new ArrayList<>(shops.keySet()); }

    public TradeShop create(String name) {
        TradeShop shop = new TradeShop(name);
        shops.put(name, shop);
        plugin.getTradeStorage().saveAsync(shop);
        return shop;
    }

    public void delete(String name) {
        shops.remove(name);
        plugin.getTradeStorage().delete(name);
    }

    public void saveAll() {
        plugin.getTradeStorage().saveAllSync(shops.values());
    }

    /* ----------------- NBT matching ----------------- */

    /**
     * So khop NGHIEM NGAT theo NBT: ItemStack.isSimilar() so sanh ca Material
     * lan toan bo ItemMeta (display name, lore, enchant, CustomModelData,
     * PersistentDataContainer, damage...). Item "giong hinh" nhung khac NBT
     * se KHONG duoc tinh -> khong the trade bang hang nhai.
     */
    public static boolean matches(ItemStack inInventory, ItemStack required) {
        return inInventory != null && required != null && inInventory.isSimilar(required);
    }

    /** Dem so lan co the trade voi so nguyen lieu dang co (NBT phai trung khop). */
    public int countPossible(PlayerInventory inv, CraftRecipe offer) {
        if (offer.getOutput() == null || offer.getInputs().isEmpty()) return 0;
        int max = Integer.MAX_VALUE;
        ItemStack[] contents = inv.getStorageContents();

        for (ItemStack need : offer.getInputs()) {
            if (need.getAmount() <= 0) continue;
            int have = 0;
            for (ItemStack stack : contents)
                if (matches(stack, need)) have += stack.getAmount();
            max = Math.min(max, have / need.getAmount());
            if (max == 0) return 0;
        }
        return max == Integer.MAX_VALUE ? 0 : max;
    }

    public boolean hasAll(PlayerInventory inv, CraftRecipe offer) {
        return countPossible(inv, offer) > 0;
    }

    /* ----------------- Cooldown ----------------- */

    public long cooldownSeconds(Player player, TradeShop shop) {
        long time = shop.getDefaultCooldown();
        for (RankTime rank : shop.getRankCooldowns()) {
            String perm = rank.getPermission();
            if (perm != null && !perm.isEmpty() && player.hasPermission(perm))
                time = Math.min(time, rank.getSeconds());
        }
        return Math.max(0L, time);
    }

    /** So giay con lai, 0 = san sang trade. */
    public long remainingCooldown(Player player, TradeShop shop, CraftRecipe offer) {
        Map<String, Long> map = cooldowns.get(player.getUniqueId());
        if (map == null) return 0L;
        Long until = map.get(key(shop, offer));
        if (until == null) return 0L;
        long left = until - System.currentTimeMillis();
        return left <= 0 ? 0L : (left + 999L) / 1000L;
    }

    private void applyCooldown(Player player, TradeShop shop, CraftRecipe offer) {
        long seconds = cooldownSeconds(player, shop);
        if (seconds <= 0) return;
        cooldowns.computeIfAbsent(player.getUniqueId(), k -> new ConcurrentHashMap<>())
                 .put(key(shop, offer), System.currentTimeMillis() + seconds * 1000L);
    }

    private String key(TradeShop shop, CraftRecipe offer) {
        return shop.getName() + "#" + offer.getName();
    }

    public void handleQuit(UUID id) { cooldowns.remove(id); }

    /* ----------------- Thuc hien trade ----------------- */

    /**
     * Trade 'times' lan. Tu dong gioi han theo nguyen lieu dang co va cho trong tui do.
     * Chi tru nguyen lieu khi CHAC CHAN trao duoc thanh pham.
     */
    public Result trade(Player player, TradeShop shop, CraftRecipe offer, int times) {
        if (offer.getOutput() == null || offer.getInputs().isEmpty()) return Result.INVALID;
        if (remainingCooldown(player, shop, offer) > 0) return Result.COOLDOWN;

        PlayerInventory inv = player.getInventory();
        int possible = countPossible(inv, offer);
        if (possible <= 0) return Result.MISSING_ITEMS;

        ItemStack output = offer.getOutput();
        int space = fitCount(inv, output);
        if (space <= 0) return Result.INVENTORY_FULL;

        int real = Math.min(Math.min(times, possible), space);
        if (real <= 0) return Result.INVENTORY_FULL;

        consume(inv, offer, real);
        giveBulk(player, output, real);
        applyCooldown(player, shop, offer);
        return Result.OK;
    }

    /** Tru nguyen lieu dung theo NBT. */
    private void consume(PlayerInventory inv, CraftRecipe offer, int times) {
        ItemStack[] contents = inv.getStorageContents();
        for (ItemStack need : offer.getInputs()) {
            int remaining = need.getAmount() * times;
            for (int i = 0; i < contents.length && remaining > 0; i++) {
                ItemStack stack = contents[i];
                if (!matches(stack, need)) continue;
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

    private int fitCount(PlayerInventory inv, ItemStack out) {
        int per = Math.max(1, out.getAmount());
        int maxStack = Math.max(1, out.getMaxStackSize());
        long room = 0;
        for (ItemStack stack : inv.getStorageContents()) {
            if (stack == null || stack.getType().isAir()) room += maxStack;
            else if (stack.isSimilar(out)) room += Math.max(0, maxStack - stack.getAmount());
        }
        return (int) Math.min(room / per, Integer.MAX_VALUE);
    }

    private void giveBulk(Player player, ItemStack output, int times) {
        int total = output.getAmount() * times;
        int maxStack = Math.max(1, output.getMaxStackSize());
        while (total > 0) {
            ItemStack give = output.clone();
            int amount = Math.min(maxStack, total);
            give.setAmount(amount);
            total -= amount;
            Map<Integer, ItemStack> leftover = player.getInventory().addItem(give);
            if (!leftover.isEmpty()) {
                leftover.values().forEach(i ->
                        player.getWorld().dropItemNaturally(player.getLocation(), i));
                return;
            }
        }
    }
}
