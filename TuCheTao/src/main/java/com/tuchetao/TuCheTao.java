package com.tuchetao;

import com.tuchetao.command.TradeCommand;
import com.tuchetao.command.TuCommand;
import com.tuchetao.craft.CraftManager;
import com.tuchetao.data.CraftStorage;
import com.tuchetao.data.LanguageManager;
import com.tuchetao.data.PlayerStorage;
import com.tuchetao.listener.ChatInputManager;
import com.tuchetao.listener.GuiListener;
import com.tuchetao.listener.InteractListener;
import com.tuchetao.trade.TradeManager;
import com.tuchetao.trade.TradeStorage;
import com.tuchetao.util.ItemUtil;
import com.tuchetao.util.SchedulerAdapter;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;

public final class TuCheTao extends JavaPlugin {

    private static TuCheTao instance;

    private LanguageManager languageManager;
    private CraftStorage storage;
    private PlayerStorage playerStorage;
    private CraftManager craftManager;
    private TradeStorage tradeStorage;
    private TradeManager tradeManager;
    private ChatInputManager chatInput;

    public static TuCheTao getInstance() { return instance; }

    @Override
    public void onEnable() {
        instance = this;

        saveDefaultConfig();
        if (!new File(getDataFolder(), "language.yml").exists())
            saveResource("language.yml", false);

        ItemUtil.init(this);
        languageManager = new LanguageManager(this);
        languageManager.load();

        storage = new CraftStorage(this);
        playerStorage = new PlayerStorage(this);
        craftManager = new CraftManager(this);
        tradeStorage = new TradeStorage(this);
        tradeManager = new TradeManager(this);
        chatInput = new ChatInputManager(this);

        // Nguoi choi dang online san (reload plugin) -> khoi phuc ngay
        getServer().getOnlinePlayers().forEach(craftManager::handleJoin);

        getServer().getPluginManager().registerEvents(new InteractListener(this), this);
        getServer().getPluginManager().registerEvents(new GuiListener(), this);
        getServer().getPluginManager().registerEvents(chatInput, this);

        TuCommand executor = new TuCommand(this);
        for (String name : new String[]{"createcraft", "editcraft", "givecraft", "delcraft", "autocraft"}) {
            PluginCommand command = getCommand(name);
            if (command != null) {
                command.setExecutor(executor);
                command.setTabCompleter(executor);
            }
        }

        TradeCommand tradeExecutor = new TradeCommand(this);
        for (String name : new String[]{"createtrade", "edittrade", "deltrade", "tradegui"}) {
            PluginCommand command = getCommand(name);
            if (command != null) {
                command.setExecutor(tradeExecutor);
                command.setTabCompleter(tradeExecutor);
            }
        }

        craftManager.startAutosave();
        getLogger().info("TuCheTao da bat! Folia = " + SchedulerAdapter.isFolia());
    }

    @Override
    public void onDisable() {
        if (craftManager != null) craftManager.shutdown();
        if (tradeManager != null) tradeManager.saveAll();
    }

    public LanguageManager lang() { return languageManager; }
    public CraftStorage getStorage() { return storage; }
    public PlayerStorage getPlayerStorage() { return playerStorage; }
    public CraftManager getCraftManager() { return craftManager; }
    public TradeStorage getTradeStorage() { return tradeStorage; }
    public TradeManager getTradeManager() { return tradeManager; }
    public ChatInputManager getChatInput() { return chatInput; }
}
