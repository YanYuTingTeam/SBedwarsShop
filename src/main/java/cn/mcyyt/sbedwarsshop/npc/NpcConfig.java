package cn.mcyyt.sbedwarsshop.npc;

import cn.mcyyt.sbedwarsshop.Main;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;

/**
 * npc.yml: 按"地图 + 商店 NPC 编号"单独配置每个商店村民.
 *
 * 查找顺序: maps.<地图>.<编号>.<键> -> maps.<地图>.default.<键> -> config.yml 的 npc 全局值.
 */
public final class NpcConfig {

    private static YamlConfiguration yml = new YamlConfiguration();
    private static File file;

    private NpcConfig() {
    }

    public static void load(Main plugin, File dataFolder) {
        file = new File(dataFolder, "npc.yml");
        if (!file.exists()) {
            try {
                plugin.saveResource("npc.yml", false);
            } catch (Throwable ignored) {
                // 资源缺失时用空配置
            }
        }
        yml = YamlConfiguration.loadConfiguration(file);
    }

    public static boolean reload(Main plugin, File dataFolder) {
        load(plugin, dataFolder);
        return file != null && file.exists();
    }

    public static File getFile() {
        return file;
    }

    public static boolean option(String mapName, int npcIndex, String key, boolean fallback) {
        Boolean value = read(mapName, npcIndex, key);
        if (value != null) {
            return value;
        }
        return fallback;
    }

    public static String text(String mapName, int npcIndex, String key) {
        String value = readText(mapName, npcIndex, key);
        return value == null ? "" : value;
    }

    private static Boolean read(String mapName, int npcIndex, String key) {
        String single = path(mapName, npcIndex, key);
        if (single != null && yml.isBoolean(single)) {
            return yml.getBoolean(single);
        }
        String def = "maps." + quote(mapName) + ".default." + key;
        if (yml.isBoolean(def)) {
            return yml.getBoolean(def);
        }
        return null;
    }

    private static String readText(String mapName, int npcIndex, String key) {
        String single = path(mapName, npcIndex, key);
        if (single != null && yml.isString(single)) {
            return yml.getString(single);
        }
        String def = "maps." + quote(mapName) + ".default." + key;
        if (yml.isString(def)) {
            return yml.getString(def);
        }
        return null;
    }

    private static String path(String mapName, int npcIndex, String key) {
        ConfigurationSection mapSection = mapSection(mapName);
        if (mapSection == null) {
            return null;
        }
        ConfigurationSection npcSection = mapSection.getConfigurationSection(String.valueOf(npcIndex));
        if (npcSection == null) {
            return null;
        }
        return npcSection.contains(key) ? "maps." + quote(mapName) + "." + npcIndex + "." + key : null;
    }

    private static ConfigurationSection mapSection(String mapName) {
        ConfigurationSection maps = yml.getConfigurationSection("maps");
        if (maps == null) {
            return null;
        }
        for (String key : maps.getKeys(false)) {
            if (key.equalsIgnoreCase(mapName)) {
                return maps.getConfigurationSection(key);
            }
        }
        return null;
    }

    private static String quote(String name) {
        return "'" + name.replace("'", "''") + "'";
    }
}
