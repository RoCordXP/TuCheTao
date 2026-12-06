package com.tuchetao.data;

import com.tuchetao.TuCheTao;
import com.tuchetao.craft.AutoCraft;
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

/** Luu tru YAML: moi AutoCraft 1 file crafts/<ten>.yml. */
public class CraftStorage {

    private final TuCheTao plugin;
    private final File folder;

    public CraftStorage(TuCheTao plugin) {
        this.plugin = plugin;
        this.folder = new File(plugin.getDataFolder(), "crafts");
        if (!folder.exists()) folder.mkdirs();
    }

    public File fileOf(String name) { return new File(folder, name + ".yml"); }
    public boolean exists(String name) { return fileOf(name).isFile(); }
    public boolean delete(String name) { return fileOf(name).delete(); }

    public Map<String, AutoCraft> loadAll() {
        Map<String, AutoCraft> out = new LinkedHashMap<>();
        File[] files = folder.listFiles((dir, name) -> name.endsWith(".yml") && !name.endsWith(".bak"));
        if (files == null) return out;

        for (File file : files) {
            try {
                String name = file.getName().substring(0, file.getName().length() - 4);
                YamlConfiguration yml = loadWithBackup(file);

                AutoCraft craft = new AutoCraft(name);
                craft.setIcon(ItemUtil.read(yml.get("icon")));          // doc an toan (khac getItemStack)
                craft.setDefaultSeconds(yml.getLong("time.default-seconds", 60L));

                List<?> rawRanks = yml.getList("time.ranks");
                if (rawRanks != null)
                    for (Object o : rawRanks)
                        if (o instanceof Map<?, ?> map)
                            craft.getRankTimes().add(new RankTime(
                                    str(map.get("name")),
                                    str(map.get("permission")),
                                    map.get("seconds") instanceof Number n ? n.longValue() : 30L));

                readRecipes(yml, "recipes", craft.getRecipes());

                // Neu file co du lieu ma doc ra 0 recipe -> THAT BAI parse.
                // Khong dua vao map => autosave/khong the ghi de file tot = khong mat du lieu.
                int stored = yml.getInt("recipes-count", -1);
                if (stored < 0) {
                    List<?> legacy = yml.getList("recipes");
                    stored = legacy == null ? 0 : legacy.size();
                }
                if (stored > 0 && craft.getRecipes().isEmpty()) {
                    plugin.getLogger().severe("CANNOT PARSE " + file.getName() + " ("
                            + stored + " recipes) - GIU FILE NGUYEN, khong nap va khong ghi de. "
                            + "Du lieu con an toan, hay sua thu file .bak");
                    continue;
                }

                out.put(name, craft);
            } catch (Exception ex) {
                plugin.getLogger().severe("Loi khi doc " + file.getName() + ": " + ex);
            }
        }
        return out;
    }

    /**
     * Doc danh sach cong thuc - ho tro ca dinh dang MOI (section phang)
     * va dinh dang CU (list of map) do cac ban truoc luu lai.
     */
    private static void readRecipes(YamlConfiguration yml, String root, List<CraftRecipe> out) {
        int count = yml.getInt(root + "-count", -1);
        if (count >= 0) {
            for (int i = 0; i < count; i++) {
                String p = root + "." + i;
                CraftRecipe recipe = new CraftRecipe(yml.getString(p + ".name", "recipe-" + i));
                recipe.setOutput(ItemUtil.read(yml.get(p + ".output")));
                ItemUtil.readInputList(yml, p + ".input", recipe.getInputs());
                recipe.normalizeInputs();
                out.add(recipe);
            }
            return;
        }

        // Legacy format: root -> List<Map> (co the gom thuc te Map hoac Item da deserialize)
        List<?> raw = yml.getList(root);
        if (raw == null) return;
        for (Object o : raw) {
            if (!(o instanceof Map<?, ?> map)) continue;
            CraftRecipe recipe = new CraftRecipe(str(map.get("name")));
            recipe.setOutput(ItemUtil.read(map.get("output")));
            if (map.get("inputs") instanceof List<?> list)
                for (Object item : list) {
                    ItemStack stack = ItemUtil.read(item);
                    if (stack != null) recipe.getInputs().add(stack);
                }
            recipe.normalizeInputs();
            out.add(recipe);
        }
    }

    /**
     * Doc file, neu file goc rong/ho hong thi tu dong lay file .bak.
     * YamlConfiguration.loadConfiguration nuot loi va tra config rong ->
     * neu khong chay, sau do autosave se ghi de bang du lieu rong = MAT HET.
     */
    private YamlConfiguration loadWithBackup(File file) {
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        boolean empty = yml.getKeys(false).isEmpty();
        if (empty && file.isFile() && file.length() > 4) {
            File bak = new File(folder, file.getName() + ".bak");
            if (bak.isFile()) {
                plugin.getLogger().warning(file.getName() + " doc ra rong -> doc tu " + bak.getName());
                return YamlConfiguration.loadConfiguration(bak);
            }
        }
        return yml;
    }

    public void saveAsync(AutoCraft craft) {
        SchedulerAdapter.async(plugin, () -> save(craft));
    }

    public synchronized void save(AutoCraft craft) {
        File file = fileOf(craft.getName());

        // Sao luu file cu truoc khi ghi -> xay ra loi gi cung con du lieu cu de doc lai
        if (file.isFile() && file.length() > 4) {
            File bak = new File(folder, craft.getName() + ".yml.bak");
            try {
                java.nio.file.Files.copy(file.toPath(), bak.toPath(),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ignored) { /* khong tam duoc van phai ghi tiep */ }
        }

        YamlConfiguration yml = new YamlConfiguration();
        ItemStack safeIcon = ItemUtil.sanitize(craft.getIcon());
        if (safeIcon != null) yml.set("icon", safeIcon);
        yml.set("time.default-seconds", craft.getDefaultSeconds());

        List<Map<String, Object>> ranks = new ArrayList<>();
        for (RankTime rank : craft.getRankTimes()) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("name", rank.getName());
            map.put("permission", rank.getPermission());
            map.put("seconds", rank.getSeconds());
            ranks.add(map);
        }
        yml.set("time.ranks", ranks);

        // Dinh dang MOI: section phang - tung item la 1 muc ro rang,
        // khong nho vao Map nua nen khong con bi "instanceof ItemStack" fail
        List<CraftRecipe> recipes = craft.getRecipes();
        yml.set("recipes-count", recipes.size());
        for (int i = 0; i < recipes.size(); i++) {
            CraftRecipe recipe = recipes.get(i);
            String p = "recipes." + i;
            yml.set(p + ".name", recipe.getName());
            ItemStack safeOut = ItemUtil.sanitize(recipe.getOutput());
            if (safeOut != null) yml.set(p + ".output", safeOut);
            ItemUtil.writeInputList(yml, p + ".input", recipe.getInputs());
        }

        try {
            yml.save(file);
        } catch (Throwable ex) {   // bat ca IllegalStateException (amount > 99)
            plugin.getLogger().severe("KHONG THE LUU " + craft.getName() + ": " + ex);
        }
    }

    public void saveAllSync(Collection<AutoCraft> all) {
        for (AutoCraft craft : all) save(craft);
    }

    public void saveAllAsync(Collection<AutoCraft> all) {
        SchedulerAdapter.async(plugin, () -> saveAllSync(all));
    }

    private static String str(Object o) {
        return o == null ? "" : String.valueOf(o);
    }
}
