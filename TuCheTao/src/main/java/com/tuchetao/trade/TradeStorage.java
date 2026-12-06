package com.tuchetao.trade;

import com.tuchetao.TuCheTao;
import com.tuchetao.craft.CraftRecipe;
import com.tuchetao.craft.RankTime;
import com.tuchetao.util.ItemUtil;
import com.tuchetao.util.SchedulerAdapter;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Luu tru YAML: moi Trade GUI 1 file trades/<ten>.yml (giu nguyen NBT item). */
public class TradeStorage {

    private final TuCheTao plugin;
    private final File folder;

    public TradeStorage(TuCheTao plugin) {
        this.plugin = plugin;
        this.folder = new File(plugin.getDataFolder(), "trades");
        if (!folder.exists()) folder.mkdirs();
    }

    public File fileOf(String name) { return new File(folder, name + ".yml"); }
    public boolean delete(String name) { return fileOf(name).delete(); }

    public Map<String, TradeShop> loadAll() {
        Map<String, TradeShop> out = new LinkedHashMap<>();
        File[] files = folder.listFiles((dir, name) -> name.endsWith(".yml") && !name.endsWith(".bak"));
        if (files == null) return out;

        for (File file : files) {
            try {
                String name = file.getName().substring(0, file.getName().length() - 4);
                YamlConfiguration yml = loadWithBackup(file);

                TradeShop shop = new TradeShop(name);
                shop.setTitle(yml.getString("title", ""));
                shop.setRows(yml.getInt("rows", 5));
                shop.setDefaultCooldown(yml.getLong("cooldown.default-seconds", 0L));

                for (Map<?, ?> map : yml.getMapList("cooldown.ranks")) {
                    shop.getRankCooldowns().add(new RankTime(
                            str(map.get("name")),
                            str(map.get("permission")),
                            map.get("seconds") instanceof Number n ? n.longValue() : 0L));
                }

                readOffers(yml, "offers", shop.getOffers());

                // Doc loi -> KHONG dua vao map => khong ai co the ghi de file tot nay
                int stored = yml.getInt("offers-count", -1);
                if (stored < 0) {
                    List<?> legacy = yml.getList("offers");
                    stored = legacy == null ? 0 : legacy.size();
                }
                if (stored > 0 && shop.getOffers().isEmpty()) {
                    plugin.getLogger().severe("CANNOT PARSE " + file.getName() + " ("
                            + stored + " offers) - GIU FILE NGUYEN, khong nap va khong ghi de. "
                            + "Du lieu con an toan, hay sua thu file .bak");
                    continue;
                }

                out.put(name, shop);
            } catch (Exception ex) {
                plugin.getLogger().severe("Loi khi doc trade " + file.getName() + ": " + ex);
            }
        }
        return out;
    }

    /** Doc danh sach offer - ho tro dinh dang MOI (phang) va CU (list of map). */
    private static void readOffers(YamlConfiguration yml, String root, List<CraftRecipe> out) {
        int count = yml.getInt(root + "-count", -1);
        if (count >= 0) {
            for (int i = 0; i < count; i++) {
                String p = root + "." + i;
                CraftRecipe offer = new CraftRecipe(yml.getString(p + ".name", "offer-" + i));
                offer.setOutput(ItemUtil.read(yml.get(p + ".output")));
                ItemUtil.readInputList(yml, p + ".input", offer.getInputs());
                offer.normalizeInputs();
                out.add(offer);
            }
            return;
        }

        List<?> raw = yml.getList(root);
        if (raw == null) return;
        for (Object o : raw) {
            if (!(o instanceof Map<?, ?> map)) continue;
            CraftRecipe offer = new CraftRecipe(str(map.get("name")));
            offer.setOutput(ItemUtil.read(map.get("output")));
            if (map.get("inputs") instanceof List<?> list)
                for (Object item : list) {
                    ItemStack stack = ItemUtil.read(item);
                    if (stack != null) offer.getInputs().add(stack);
                }
            offer.normalizeInputs();
            out.add(offer);
        }
    }

    /**
     * Doc file, neu file goc rong/ho hong thi tu dong doc lai tu file .bak
     * (YamlConfiguration.loadConfiguration nuot loi va tra config rong).
     */
    private YamlConfiguration loadWithBackup(File file) {
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        if (yml.getKeys(false).isEmpty() && file.isFile() && file.length() > 4) {
            File bak = new File(folder, file.getName() + ".bak");
            if (bak.isFile()) {
                plugin.getLogger().warning(file.getName() + " doc ra rong -> doc tu " + bak.getName());
                return YamlConfiguration.loadConfiguration(bak);
            }
        }
        return yml;
    }

    public void saveAsync(TradeShop shop) {
        SchedulerAdapter.async(plugin, () -> save(shop));
    }

    public synchronized void save(TradeShop shop) {
        File file = fileOf(shop.getName());

        // Sao luu file cu truoc khi ghi -> xay ra loi gi cung con du lieu cu de doc lai
        if (file.isFile() && file.length() > 4) {
            File bak = new File(folder, shop.getName() + ".yml.bak");
            try {
                java.nio.file.Files.copy(file.toPath(), bak.toPath(),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ignored) { /* khong tam duoc van phai ghi tiep */ }
        }

        YamlConfiguration yml = new YamlConfiguration();
        yml.set("title", shop.getTitle());
        yml.set("rows", shop.getRows());
        yml.set("cooldown.default-seconds", shop.getDefaultCooldown());

        List<Map<String, Object>> ranks = new ArrayList<>();
        for (RankTime rank : shop.getRankCooldowns()) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("name", rank.getName());
            map.put("permission", rank.getPermission());
            map.put("seconds", rank.getSeconds());
            ranks.add(map);
        }

        yml.set("cooldown.ranks", ranks);

        // Dinh dang MOI: section phang, tung item la 1 muc ro rang giu nguyen NBT
        List<CraftRecipe> offers = shop.getOffers();
        yml.set("offers-count", offers.size());
        for (int i = 0; i < offers.size(); i++) {
            CraftRecipe offer = offers.get(i);
            String p = "offers." + i;
            yml.set(p + ".name", offer.getName());
            ItemStack safeOut = ItemUtil.sanitize(offer.getOutput());
            if (safeOut != null) yml.set(p + ".output", safeOut);
            ItemUtil.writeInputList(yml, p + ".input", offer.getInputs());
        }

        try {
            yml.save(file);
        } catch (Throwable ex) {   // bat ca IllegalStateException (amount > 99)
            plugin.getLogger().severe("KHONG THE LUU trade " + shop.getName() + ": " + ex);
        }
    }

    public void saveAllSync(Collection<TradeShop> all) {
        for (TradeShop shop : all) save(shop);
    }

    private static String str(Object o) {
        return o == null ? "" : String.valueOf(o);
    }
}
