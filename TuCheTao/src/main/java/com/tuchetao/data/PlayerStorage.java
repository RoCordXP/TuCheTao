package com.tuchetao.data;

import com.tuchetao.TuCheTao;
import com.tuchetao.util.SchedulerAdapter;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Luu trang thai cua tung nguoi choi trong players.yml:
 *   <uuid>.mode    : da bat /autocraft hay chua
 *   <uuid>.crafts  : danh sach AutoCraft da kich hoat (ben qua dang xuat / restart)
 * Nho vay vat pham nguoi choi dung de kich hoat KHONG BAO GIO bi mat trang.
 */
public class PlayerStorage {

    public record PlayerData(boolean mode, List<String> crafts) {}

    private final TuCheTao plugin;
    private final File file;
    private final YamlConfiguration yml;

    public PlayerStorage(TuCheTao plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "players.yml");
        if (!file.getParentFile().exists()) file.getParentFile().mkdirs();
        this.yml = YamlConfiguration.loadConfiguration(file);
    }

    public PlayerData load(UUID id) {
        String key = id.toString();
        return new PlayerData(
                yml.getBoolean(key + ".mode", false),
                new ArrayList<>(yml.getStringList(key + ".crafts")));
    }

    public synchronized void save(UUID id, boolean mode, Collection<String> crafts) {
        String key = id.toString();
        if (!mode && crafts.isEmpty()) {
            yml.set(key, null);                      // khong con gi -> don rac
        } else {
            yml.set(key + ".mode", mode);
            yml.set(key + ".crafts", new ArrayList<>(crafts));
        }
    }

    public void saveAsync(UUID id, boolean mode, Set<String> crafts) {
        List<String> snapshot = new ArrayList<>(crafts);   // copy truoc khi roi thread
        SchedulerAdapter.async(plugin, () -> {
            save(id, mode, snapshot);
            flush();
        });
    }

    /** Ghi that xuong dia. */
    public synchronized void flush() {
        try {
            yml.save(file);
        } catch (IOException ex) {
            plugin.getLogger().warning("Khong the luu players.yml: " + ex.getMessage());
        }
    }
}
