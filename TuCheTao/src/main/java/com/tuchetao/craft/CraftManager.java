package com.tuchetao.craft;

import com.tuchetao.TuCheTao;
import com.tuchetao.data.PlayerStorage;
import com.tuchetao.util.SchedulerAdapter;
import com.tuchetao.util.SchedulerAdapter.TuTask;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class CraftManager {

    private final TuCheTao plugin;
    private final Map<String, AutoCraft> crafts = new LinkedHashMap<>();

    private final Set<UUID> modeOn = ConcurrentHashMap.newKeySet();
    private final Map<UUID, Set<String>> active = new ConcurrentHashMap<>();
    private final Map<UUID, Map<String, Long>> nextRun = new ConcurrentHashMap<>();
    private final Map<UUID, TuTask> tasks = new ConcurrentHashMap<>();
    // Chi con canh bao TUI DO DAY (actionbar, dung 1 lan). Da BO hoan toan
    // thong bao "thieu nguyen lieu" - het nguyen lieu thi may im lang cho.
    private final Map<UUID, Set<String>> warnedFull = new ConcurrentHashMap<>();
    private TuTask autosave;

    public CraftManager(TuCheTao plugin) {
        this.plugin = plugin;
        crafts.putAll(plugin.getStorage().loadAll());
    }

    /* ----------------- CRUD ----------------- */

    public AutoCraft get(String name) { return crafts.get(name); }
    public boolean exists(String name) { return crafts.containsKey(name); }
    public Collection<AutoCraft> all() { return crafts.values(); }
    public List<String> names() { return new ArrayList<>(crafts.keySet()); }

    public AutoCraft create(String name) {
        AutoCraft craft = new AutoCraft(name);
        crafts.put(name, craft);
        plugin.getStorage().saveAsync(craft);
        return craft;
    }

    public void delete(String name) {
        crafts.remove(name);
        plugin.getStorage().delete(name);
        for (Set<String> set : active.values()) set.remove(name);
    }

    /* ----------------- Che do /autocraft ----------------- */

    public boolean toggleMode(Player player) {
        UUID id = player.getUniqueId();
        if (modeOn.remove(id)) {          // DANG BAT -> tat: tam dung task, giu nguyen may da kich hoat
            TuTask task = tasks.remove(id);
            if (task != null) task.cancel();
            persist(id);
            return false;
        }
        modeOn.add(id);
        // Bat len: moi may da luu truoc do deu bat dau chay tu bay gio
        Map<String, Long> runs = nextRun.computeIfAbsent(id, k -> new ConcurrentHashMap<>());
        for (String craftName : active.getOrDefault(id, Set.of())) {
            AutoCraft craft = crafts.get(craftName);
            if (craft != null)
                runs.put(craftName, System.currentTimeMillis() + effectiveSeconds(player, craft) * 1000L);
        }
        startTask(player);
        persist(id);
        return true;
    }

    /** So may dang luu cua nguoi choi (ke ca khi chua bat /autocraft). */
    public int countActive(UUID id) {
        Set<String> set = active.get(id);
        return set == null ? 0 : set.size();
    }

    public boolean isModeOn(UUID id) { return modeOn.contains(id); }

    public boolean isActive(UUID id, String craftName) {
        Set<String> set = active.get(id);
        return set != null && set.contains(craftName);
    }

    /**
     * Dang ky 1 AutoCraft cho nguoi choi.
     * Hoat dong CA KHI chua bat /autocraft: may van duoc LUU (ben qua dang xuat),
     * chi la chua chay cho den khi nguoi choi bat che do len.
     */
    public boolean activate(Player player, AutoCraft craft) {
        UUID id = player.getUniqueId();
        Set<String> set = active.computeIfAbsent(id, k -> ConcurrentHashMap.newKeySet());
        if (set.contains(craft.getName())) return false;

        // max <= 0 -> KHONG GIOI HAN so AutoCraft co the kich hoat cung luc
        int max = plugin.getConfig().getInt("settings.max-active-per-player", 0);
        if (max > 0 && set.size() >= max) {
            plugin.lang().send(player, "messages.max-active", "max", String.valueOf(max));
            return false;
        }

        set.add(craft.getName());
        long delay = effectiveSeconds(player, craft) * 1000L;
        nextRun.computeIfAbsent(id, k -> new ConcurrentHashMap<>())
               .put(craft.getName(), System.currentTimeMillis() + delay);

        if (modeOn.contains(id)) startTask(player);   // chua bat mode thi khoi chay task
        persist(id);                                  // LUU ngay -> khong mat vat pham
        return true;
    }

    /** Thoi gian hieu luc: mac dinh, giam theo rank/permission (lay nho nhat). */
    public long effectiveSeconds(Player player, AutoCraft craft) {
        long time = craft.getDefaultSeconds();
        for (RankTime rank : craft.getRankTimes()) {
            String perm = rank.getPermission();
            if (perm != null && !perm.isEmpty() && player.hasPermission(perm))
                time = Math.min(time, rank.getSeconds());
        }
        return Math.max(1L, time);
    }

    /* ----------------- Vong lap che tao ----------------- */

    private void startTask(Player player) {
        UUID id = player.getUniqueId();
        if (tasks.containsKey(id)) return;
        long period = Math.max(1L, plugin.getConfig().getLong("settings.scan-interval-ticks", 20L));
        tasks.put(id, SchedulerAdapter.entityTimer(plugin, player, () -> tick(id), period, period));
    }

    private void tick(UUID id) {
        Player player = Bukkit.getPlayer(id);
        if (player == null || !player.isOnline()) { cleanup(id); return; }
        if (!modeOn.contains(id)) return;

        Set<String> set = active.get(id);
        if (set == null || set.isEmpty()) return;

        long now = System.currentTimeMillis();
        PlayerInventory inv = player.getInventory();

        for (String name : new ArrayList<>(set)) {
            AutoCraft craft = crafts.get(name);
            if (craft == null) { set.remove(name); continue; }

            Map<String, Long> runs = nextRun.computeIfAbsent(id, k -> new ConcurrentHashMap<>());
            if (now < runs.getOrDefault(name, 0L)) continue;

            boolean craftedAny = false;
            boolean blockedByFull = false;

            for (CraftRecipe recipe : craft.getRecipes()) {
                ItemStack output = recipe.getOutput();
                if (output == null || recipe.getInputs().isEmpty()) continue;

                // CO BAO NHIEU NGUYEN LIEU THI CHE TAO BAY NHIEU LAN
                int byInputs = recipe.countPossible(inv);
                if (byInputs <= 0) continue;

                // ...nhung khong vuot qua cho trong con lai cua tui do
                int bySpace = fitCount(inv, output);
                if (bySpace <= 0) { blockedByFull = true; continue; }

                int times = Math.min(byInputs, bySpace);
                if (times < byInputs) blockedByFull = true;   // day tui -> craft den khi full thi thoi

                recipe.consume(inv, times);
                giveBulk(player, output, times);
                craftedAny = true;
            }

            long effective = effectiveSeconds(player, craft);
            runs.put(name, now + effective * 1000L);

            if (craftedAny) {
                clearWarn(id, name);
            } else if (blockedByFull) {
                warnOnce(player, warnedFull, name,
                        plugin.getConfig().getBoolean("settings.notify-inventory-full", true),
                        "messages.inventory-full-craft");
            }
            // Het nguyen lieu => KHONG thong bao gi ca, may chi don gian cho.
        }
    }

    /** Canh bao dung 1 lan cho moi AutoCraft; tu reset khi che tao lai binh thuong. */
    private void warnOnce(Player player, Map<UUID, Set<String>> store, String craftName,
                          boolean enabled, String key, String... placeholders) {
        if (!enabled) return;
        Set<String> warned = store.computeIfAbsent(player.getUniqueId(), k -> ConcurrentHashMap.newKeySet());
        if (!warned.add(craftName)) return;      // da canh bao -> im lang tuyet doi
        actionBar(player, plugin.lang().get(key, placeholders));
    }

    private void clearWarn(UUID id, String craftName) {
        Set<String> full = warnedFull.get(id);
        if (full != null) full.remove(craftName);
    }

    /** Actionbar (khong bay vao khung chat) - chay duoc Spigot/Paper/Purpur/Folia. */
    private void actionBar(Player player, String legacyText) {
        player.spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacyText(legacyText));
    }

    /**
     * Tui do con chua them duoc BAO NHIEU LAN output nua?
     * Tinh ca slot trong (day stack) lan phan con thieu cua cac stack cung loai.
     */
    private int fitCount(PlayerInventory inv, ItemStack out) {
        int per = Math.max(1, out.getAmount());
        int maxStack = Math.max(1, out.getMaxStackSize());
        long room = 0;

        ItemStack[] contents = inv.getStorageContents();
        for (ItemStack stack : contents) {
            if (stack == null || stack.getType().isAir()) room += maxStack;          // slot trong
            else if (stack.isSimilar(out)) room += Math.max(0, maxStack - stack.getAmount());
        }
        return (int) Math.min(room / per, Integer.MAX_VALUE);
    }

    /** Trao 'times' lan output, gop thanh stack day de do ton slot. */
    private void giveBulk(Player player, ItemStack output, int times) {
        int total = output.getAmount() * times;
        int maxStack = Math.max(1, output.getMaxStackSize());

        while (total > 0) {
            ItemStack give = output.clone();
            int amount = Math.min(maxStack, total);
            give.setAmount(amount);
            total -= amount;

            Map<Integer, ItemStack> leftover = player.getInventory().addItem(give);
            if (!leftover.isEmpty()) {       // hy huu: tui day giua chung -> thoi, khong lam mat item
                leftover.values().forEach(i ->
                        player.getWorld().dropItemNaturally(player.getLocation(), i));
                return;
            }
        }
    }

    /* ----------------- Nap / luu du lieu nguoi choi ----------------- */

    /** Goi khi nguoi choi vao server: khoi phuc che do + cac may da luu. */
    public void handleJoin(Player player) {
        UUID id = player.getUniqueId();
        PlayerStorage.PlayerData data = plugin.getPlayerStorage().load(id);
        if (data.crafts().isEmpty() && !data.mode()) return;

        Set<String> set = ConcurrentHashMap.newKeySet();
        for (String craftName : data.crafts())
            if (crafts.containsKey(craftName)) set.add(craftName);   // bo qua craft da bi xoa
        if (!set.isEmpty()) active.put(id, set);

        if (data.mode()) {
            modeOn.add(id);
            Map<String, Long> runs = nextRun.computeIfAbsent(id, k -> new ConcurrentHashMap<>());
            long now = System.currentTimeMillis();
            for (String craftName : set) {
                AutoCraft craft = crafts.get(craftName);
                if (craft != null) runs.put(craftName, now + effectiveSeconds(player, craft) * 1000L);
            }
            startTask(player);
        }
    }

    public void handleQuit(UUID id) {
        persist(id);          // luu lai truoc khi don bo nho
        modeOn.remove(id);
        cleanup(id);
    }

    /** Ghi trang thai hien tai cua nguoi choi xuong players.yml (async). */
    private void persist(UUID id) {
        plugin.getPlayerStorage().saveAsync(id, modeOn.contains(id),
                active.getOrDefault(id, Set.of()));
    }

    private void cleanup(UUID id) {
        TuTask task = tasks.remove(id);
        if (task != null) task.cancel();
        active.remove(id);
        nextRun.remove(id);
        warnedFull.remove(id);
    }

    /* ----------------- Autosave + shutdown ----------------- */

    public void startAutosave() {
        long ticks = Math.max(200L, plugin.getConfig().getLong("settings.autosave-ticks", 6000L));
        autosave = SchedulerAdapter.globalTimer(plugin,
                () -> plugin.getStorage().saveAllAsync(crafts.values()), ticks, ticks);
    }

    public void shutdown() {
        if (autosave != null) autosave.cancel();
        tasks.values().forEach(TuTask::cancel);
        tasks.clear();
        // Luu dong bo toan bo nguoi choi dang online -> tat server khong mat may
        for (UUID id : active.keySet())
            plugin.getPlayerStorage().save(id, modeOn.contains(id), active.getOrDefault(id, Set.of()));
        plugin.getPlayerStorage().flush();
        plugin.getStorage().saveAllSync(crafts.values());
    }
}
