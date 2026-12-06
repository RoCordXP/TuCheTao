package com.tuchetao.util;

import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

/**
 * Cau noi scheduler da nen tang.
 * - Folia  : EntityScheduler / GlobalRegionScheduler / AsyncScheduler
 * - Khac   : BukkitRunnable truyen thong (Spigot, Paper, Purpur)
 * Phat hien Folia bang reflection => cung 1 file .jar chay duoc moi noi.
 */
public final class SchedulerAdapter {

    public interface TuTask { void cancel(); }

    private static final boolean FOLIA = detect();

    private SchedulerAdapter() {}

    private static boolean detect() {
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            return true;
        } catch (ClassNotFoundException ignored) {
            return false;
        }
    }

    public static boolean isFolia() { return FOLIA; }

    /** Task lap lai gan voi 1 entity (nguoi choi) - an toan region tren Folia. */
    public static TuTask entityTimer(Plugin plugin, Entity entity, Runnable run, long delay, long period) {
        if (FOLIA) return Folia.entityTimer(plugin, entity, run, delay, period);
        BukkitTask task = new BukkitRunnable() {
            @Override public void run() { run.run(); }
        }.runTaskTimer(plugin, delay, period);
        return task::cancel;
    }

    /** Chay 1 lan tren thread so huu entity. */
    public static void entity(Plugin plugin, Entity entity, Runnable run) {
        if (FOLIA) { Folia.entity(plugin, entity, run); return; }
        Bukkit.getScheduler().runTask(plugin, run);
    }

    /** Chay 1 lan tren global region (Folia) hoac main thread. */
    public static void global(Plugin plugin, Runnable run) {
        if (FOLIA) { Folia.global(plugin, run); return; }
        Bukkit.getScheduler().runTask(plugin, run);
    }

    /** Task lap lai tren global region - dung cho autosave. */
    public static TuTask globalTimer(Plugin plugin, Runnable run, long delay, long period) {
        if (FOLIA) return Folia.globalTimer(plugin, run, delay, period);
        BukkitTask task = new BukkitRunnable() {
            @Override public void run() { run.run(); }
        }.runTaskTimer(plugin, delay, period);
        return task::cancel;
    }

    /** Cong viec bat dong bo (ghi file yml...). */
    public static void async(Plugin plugin, Runnable run) {
        if (FOLIA) { Folia.async(plugin, run); return; }
        Bukkit.getScheduler().runTaskAsynchronously(plugin, run);
    }

    /** Lop nay chi duoc nap khi that su dang chay Folia. */
    private static final class Folia {

        static TuTask entityTimer(Plugin plugin, Entity entity, Runnable run, long delay, long period) {
            var task = entity.getScheduler().runAtFixedRate(plugin, t -> run.run(), null, delay, period);
            return task == null ? () -> {} : task::cancel;
        }

        static void entity(Plugin plugin, Entity entity, Runnable run) {
            entity.getScheduler().run(plugin, t -> run.run(), null);
        }

        static void global(Plugin plugin, Runnable run) {
            plugin.getServer().getGlobalRegionScheduler().execute(plugin, run);
        }

        static TuTask globalTimer(Plugin plugin, Runnable run, long delay, long period) {
            var task = plugin.getServer().getGlobalRegionScheduler().runAtFixedRate(plugin, t -> run.run(), delay, period);
            return task::cancel;
        }

        static void async(Plugin plugin, Runnable run) {
            plugin.getServer().getAsyncScheduler().runNow(plugin, t -> run.run());
        }
    }
}
