package com.tuchetao.data;

import com.tuchetao.TuCheTao;
import com.tuchetao.util.ChatUtil;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class LanguageManager {

    private final TuCheTao plugin;
    private YamlConfiguration yml;

    public LanguageManager(TuCheTao plugin) {
        this.plugin = plugin;
    }

    public void load() {
        File file = new File(plugin.getDataFolder(), "language.yml");
        yml = YamlConfiguration.loadConfiguration(file);
    }

    public void reload() { load(); }

    private String replace(String raw, String... placeholders) {
        raw = raw.replace("{prefix}", yml.getString("prefix", ""));
        for (int i = 0; i + 1 < placeholders.length; i += 2)
            raw = raw.replace("{" + placeholders[i] + "}", placeholders[i + 1]);
        return raw;
    }

    /** Lay 1 dong, da thay placeholder + convert small caps + ma mau section. */
    public String get(String key, String... placeholders) {
        return ChatUtil.convert(replace(yml.getString(key, key), placeholders));
    }

    public List<String> getList(String key, String... placeholders) {
        List<String> out = new ArrayList<>();
        for (String line : yml.getStringList(key))
            out.add(ChatUtil.convert(replace(line, placeholders)));
        return out;
    }

    public void send(CommandSender to, String key, String... placeholders) {
        to.sendMessage(get(key, placeholders));
    }
}
