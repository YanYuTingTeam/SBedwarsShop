package cn.mcyyt.sbedwarsshop;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

import cn.mcyyt.sbedwarsshop.shop.RelShopLoader;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 配置加载: config.yml (插件开关) / language.yml (提示) / shop.yml (商店内容).
 */
public class ShopConfig {

    private final Main plugin;

    public static YamlConfiguration shopYml;
    public static YamlConfiguration langYml;

    public static int indexSize = 54;
    public static int backSlot = 49;
    public static ItemStack backItem;

    public static boolean overrideBedwarsShop = true;
    /** 是否在商店界面右下角显示"铁桶/岩浆桶"切换按钮. */
    public static boolean showShiftModeButton = false;
    /** 铁桶(一次买一组)= true, 岩浆桶(一次买一个/买光)= false; 默认铁桶. */
    public static boolean shiftModeDefault = true;
    public static boolean npcStationary = true;
    public static boolean npcInvulnerable = true;
    public static boolean npcReverse = false;
    /** 按地图覆盖 NPC 行为: 地图名(小写) -> (键 -> 值). */
    public static final Map<String, Map<String, Boolean>> NPC_MAP_OVERRIDES = new LinkedHashMap<>();
    public static String xpPrice = "auto";

    /** 经验计价换算表: 1 单位货币 = 多少经验 (config.yml 的 xp-rate 段). */
    public static final Map<String, Integer> XP_RATE = new LinkedHashMap<>();

    /** 商店风格: bedwars1058 (1058/shop.yml) 或 bedwarsrel (rel/shop.yml). */
    public static String shopMode = "bedwars1058";
    /** 当前模式使用的商店文件. */
    public static File shopFile;

    public static final List<cn.mcyyt.sbedwarsshop.shop.ShopCategory> CATEGORIES = new ArrayList<>();
    public static final Map<Integer, cn.mcyyt.sbedwarsshop.shop.CategoryContent> QUICK_BUY = new LinkedHashMap<>();
    public static final Map<String, cn.mcyyt.sbedwarsshop.shop.CategoryContent> CONTENT_BY_PATH = new LinkedHashMap<>();

    public ShopConfig(Main plugin) {
        this.plugin = plugin;
    }

    public static String lang(String path, String def) {
        if (langYml == null) {
            return def;
        }
        String value = langYml.getString(path);
        return value == null ? def : value;
    }

    public static List<String> langList(String path) {
        if (langYml == null) {
            return new ArrayList<>();
        }
        List<String> list = langYml.getStringList(path);
        return list == null ? new ArrayList<>() : list;
    }

    public static String langString(String path, String def) {
        return lang(path, def);
    }

    public static boolean specialLoaded = false;

    /** 商品替换: 买到的原版物品换成 SBedwarsItem 的道具. 例如 TNT -> auto_tnt. */
    public static final Map<String, String> ITEM_REPLACEMENTS = new LinkedHashMap<>();

    /** 提示开关: messages.<key> = false 时不发对应提示. */
    public static boolean messageEnabled(String key) {
        try {
            return SHOP_MESSAGES.getOrDefault(key, Boolean.TRUE);
        } catch (Throwable ignored) {
            return true;
        }
    }

    private static final Map<String, Boolean> SHOP_MESSAGES = new LinkedHashMap<>();

    public static boolean isRelMode() {
        return "bedwarsrel".equals(shopMode) || "rel".equals(shopMode);
    }

    /**
     * 读取 NPC 行为配置: 先看该地图自己的设置, 没有就用全局默认.
     *
     * @param mapName 地图名, 可为 null
     * @param key     stationary / invulnerable / reverse
     */
    public static boolean npcOption(String mapName, String key, boolean fallback) {
        String option = key.toLowerCase(Locale.ROOT);
        if (mapName != null && !mapName.isEmpty()) {
            Map<String, Boolean> values = NPC_MAP_OVERRIDES.get(mapName.toLowerCase(Locale.ROOT));
            if (values != null && values.containsKey(option)) {
                Boolean value = values.get(option);
                if (value != null) {
                    return value;
                }
            }
        }
        switch (option) {
            case "stationary":
                return npcStationary;
            case "invulnerable":
                return npcInvulnerable;
            case "reverse":
                return npcReverse;
            default:
                return fallback;
        }
    }

    public void load() {
        File data = plugin.getDataFolder();
        if (!data.exists() && !data.mkdirs()) {
            plugin.getLogger().warning("无法创建插件数据目录: " + data);
        }
        plugin.saveDefaultConfig();
        plugin.reloadConfig();

        ConfigurationSection config = plugin.getConfig();
        overrideBedwarsShop = config.getBoolean("override-bedwars-shop", true);
        showShiftModeButton = config.getBoolean("shift-mode-button", false);
        shiftModeDefault = config.getBoolean("shift-mode-default", true);
        npcStationary = config.getBoolean("npc.stationary", true);
        npcInvulnerable = config.getBoolean("npc.invulnerable", true);
        npcReverse = config.getBoolean("npc.upside-down", config.getBoolean("npc.reverse", false));
        NPC_MAP_OVERRIDES.clear();
        ConfigurationSection mapSection = config.getConfigurationSection("npc.maps");
        if (mapSection != null) {
            for (String mapName : mapSection.getKeys(false)) {
                Map<String, Boolean> values = new LinkedHashMap<>();
                for (String key : mapSection.getConfigurationSection(mapName).getKeys(false)) {
                    values.put(key.toLowerCase(Locale.ROOT), mapSection.getBoolean(mapName + "." + key));
                }
                NPC_MAP_OVERRIDES.put(mapName.toLowerCase(Locale.ROOT), values);
            }
        }
        xpPrice = config.getString("xp-price", "auto");
        XP_RATE.clear();
        ConfigurationSection rate = config.getConfigurationSection("xp-rate");
        if (rate != null) {
            for (String key : rate.getKeys(false)) {
                int value = rate.getInt(key, 0);
                if (value > 0) {
                    XP_RATE.put(key.toLowerCase(Locale.ROOT), value);
                }
            }
        }
        shopMode = normalizeMode(config.getString("shop-mode", "bedwars1058"));
        SHOP_MESSAGES.clear();
        if (plugin.getConfig().isConfigurationSection("messages")) {
            for (String key : plugin.getConfig().getConfigurationSection("messages").getKeys(false)) {
                SHOP_MESSAGES.put(key.toLowerCase(java.util.Locale.ROOT),
                        plugin.getConfig().getBoolean("messages." + key, true));
            }
        }

        ITEM_REPLACEMENTS.clear();
        if (plugin.getConfig().isConfigurationSection("item-replacements")) {
            for (String key : plugin.getConfig().getConfigurationSection("item-replacements").getKeys(false)) {
                String value = plugin.getConfig().getString("item-replacements." + key);
                if (value != null && !value.trim().isEmpty()) {
                    ITEM_REPLACEMENTS.put(key.trim().toUpperCase(java.util.Locale.ROOT), value.trim().toLowerCase(java.util.Locale.ROOT));
                }
            }
        }
        cn.mcyyt.sbedwarsshop.npc.NpcConfig.load(plugin, data);

        langYml = loadFile(new File(data, "language.yml"));
        shopFile = loadModeShopFile(data);

        CATEGORIES.clear();
        QUICK_BUY.clear();
        CONTENT_BY_PATH.clear();

        if (isRelMode()) {
            plugin.getLogger().info("商店风格: BedwarsRel (" + shopFile.getName() + ")");
            RelShopLoader.load(shopYml);
        } else {
            plugin.getLogger().info("商店风格: BedWars1058 (" + shopFile.getName() + ")");
            load1058();
        }

        // 附加商店: 特殊道具(由 SBedwarsItem 提供), 两种风格都追加在后面
        tryLoadSpecial(plugin, data);

        int contentCount = 0;
        for (cn.mcyyt.sbedwarsshop.shop.ShopCategory category : CATEGORIES) {
            contentCount += category.getContents().size();
        }
        plugin.getLogger().info("已加载 " + CATEGORIES.size() + " 个分类 / " + contentCount + " 个商品 / "
                + QUICK_BUY.size() + " 个快速购买");

        if (config.getBoolean("debug-dump", false)) {
            for (cn.mcyyt.sbedwarsshop.shop.ShopCategory category : CATEGORIES) {
                plugin.getLogger().info("分类 " + category.getKey() + " 槽位 " + category.getSlot()
                        + " -> " + category.getContents().size() + " 个商品");
                for (cn.mcyyt.sbedwarsshop.shop.CategoryContent content : category.getContents()) {
                    StringBuilder prices = new StringBuilder();
                    if (!content.getTiers().isEmpty()) {
                        for (Map.Entry<String, Integer> entry : content.getTiers().get(0).getPrices().entrySet()) {
                            if (prices.length() > 0) {
                                prices.append(" + ");
                            }
                            prices.append(entry.getValue()).append(' ').append(entry.getKey());
                        }
                    }
                    org.bukkit.inventory.ItemStack icon = content.getTiers().isEmpty()
                            ? null : content.getTiers().get(0).getDisplay();
                    String potion = "";
                    if (icon != null && icon.getItemMeta() instanceof org.bukkit.inventory.meta.PotionMeta) {
                        org.bukkit.potion.PotionData potionData = ((org.bukkit.inventory.meta.PotionMeta) icon.getItemMeta())
                                .getBasePotionData();
                        potion = " [" + icon.getType().name() + " " + potionData.getType().name()
                                + (potionData.isExtended() ? " 延长" : "") + (potionData.isUpgraded() ? " II" : "") + "]";
                    }
                    plugin.getLogger().info("  " + content.getKey() + " 槽位 " + content.getSlot()
                            + " 首价 " + (prices.length() == 0 ? "免费" : prices) + " 档位 " + content.getTiers().size()
                            + potion);
                }
            }
        }
    }

    private static String normalizeMode(String raw) {
        if (raw == null) {
            return "bedwars1058";
        }
        String value = raw.trim().toLowerCase(Locale.ROOT).replace("-", "").replace("_", "");
        if (value.equals("rel") || value.equals("bedwarsrel") || value.equals("bwrel")) {
            return "bedwarsrel";
        }
        return "bedwars1058";
    }

    private File loadModeShopFile(File data) {
        String folder = isRelMode() ? "rel" : "1058";
        File dir = new File(data, folder);
        if (!dir.exists() && !dir.mkdirs()) {
            plugin.getLogger().warning("无法创建商店配置目录: " + dir);
        }
        File file = new File(dir, "shop.yml");
        if (!file.exists()) {
            plugin.saveResource(folder + "/shop.yml", false);
        }
        if (!file.exists()) {
            plugin.getLogger().warning("缺少商店配置 " + file.getPath() + ", 商店内容为空");
        }
        shopYml = YamlConfiguration.loadConfiguration(file);
        return file;
    }

    /**
     * 尝试追加 special.yml(需要 SBedwarsItem 已经启用).
     * 插件加载顺序不确定, 所以启动后还会再试一次.
     */
    public static void tryLoadSpecial(Main plugin, File data) {
        if (specialLoaded) {
            return;
        }
        File special = new File(data, "special.yml");
        if (!special.exists()) {
            plugin.saveResource("special.yml", false);
        }
        if (!special.exists()) {
            return;
        }
        if (!plugin.getServer().getPluginManager().isPluginEnabled("SBedwarsItem")) {
            return;
        }
        try {
            YamlConfiguration specialConfig = YamlConfiguration.loadConfiguration(special);
            RelShopLoader.load(specialConfig, true);
            specialLoaded = true;
            StringBuilder sizes = new StringBuilder();
            for (cn.mcyyt.sbedwarsshop.shop.ShopCategory category : CATEGORIES) {
                if (sizes.length() > 0) {
                    sizes.append(", ");
                }
                sizes.append(category.getKey()).append('=').append(category.getContents().size());
            }
            plugin.getLogger().info("已追加特殊道具商店: " + special.getName() + " (" + sizes + ")");
        } catch (Throwable throwable) {
            plugin.getLogger().warning("加载 special.yml 失败: " + throwable);
        }
    }

    private void load1058() {
        indexSize = clamp(shopYml.getInt("shop-settings.index-size", 54), 9, 54);
        backSlot = shopYml.getInt("shop-settings.back-slot", 49);
        backItem = readItem(shopYml.getConfigurationSection("shop-settings.back-item"), "ARROW", 1, 0);

        for (String key : shopYml.getKeys(false)) {
            ConfigurationSection category = shopYml.getConfigurationSection(key);
            if (category == null || key.equals("shop-settings") || !category.contains("category-slot")) {
                continue;
            }
            loadCategory(key, category);
        }

        ConfigurationSection quickBuy = shopYml.getConfigurationSection("shop-settings.quick-buy");
        if (quickBuy != null) {
            for (String entry : quickBuy.getKeys(false)) {
                ConfigurationSection section = quickBuy.getConfigurationSection(entry);
                if (section == null) {
                    continue;
                }
                String path = section.getString("path", "").replace(".category-content.", ".");
                int slot = section.getInt("slot", -1);
                cn.mcyyt.sbedwarsshop.shop.CategoryContent content = CONTENT_BY_PATH.get(path);
                if (content == null) {
                    content = CONTENT_BY_PATH.get(section.getString("path", ""));
                }
                if (content != null && slot >= 0) {
                    QUICK_BUY.put(slot, content);
                }
            }
        }
    }

    private void loadCategory(String key, ConfigurationSection section) {
        ConfigurationSection iconSection = section.getConfigurationSection("category-item");
        int slot = section.getInt("category-slot");
        String name = iconSection == null ? key : iconSection.getString("name", key);
        List<String> lore = iconSection == null ? new ArrayList<>() : iconSection.getStringList("lore");
        ItemStack icon = readItem(iconSection, "STONE", 1, 0);
        cn.mcyyt.sbedwarsshop.shop.ShopCategory category =
                new cn.mcyyt.sbedwarsshop.shop.ShopCategory(key, slot, icon, name, lore);
        cn.mcyyt.sbedwarsshop.util.Util.name(icon, name, lore);

        ConfigurationSection contents = section.getConfigurationSection("category-content");
        if (contents != null) {
            for (String contentKey : contents.getKeys(false)) {
                ConfigurationSection content = contents.getConfigurationSection(contentKey);
                if (content != null) {
                    loadContent(category, contentKey, content);
                }
            }
        }
        CATEGORIES.add(category);
    }

    private void loadContent(cn.mcyyt.sbedwarsshop.shop.ShopCategory category, String key, ConfigurationSection section) {
        ConfigurationSection settings = section.getConfigurationSection("content-settings");
        int slot = resolveSlot(settings, section);
        boolean permanent = settings != null && settings.getBoolean("is-permanent", false);
        int weight = settings == null ? 0 : settings.getInt("weight", 0);
        String displayName = section.getString("display-name");
        List<String> displayLore = section.getStringList("display-lore");

        cn.mcyyt.sbedwarsshop.shop.CategoryContent content =
                new cn.mcyyt.sbedwarsshop.shop.CategoryContent(category.getKey(), key, slot, permanent, weight,
                        displayName, displayLore);

        ConfigurationSection tiers = section.getConfigurationSection("content-tiers");
        if (tiers == null) {
            plugin.getLogger().warning("商品 " + category.getKey() + "." + key + " 没有 content-tiers, 已跳过");
            return;
        }
        for (String tierKey : tiers.getKeys(false)) {
            ConfigurationSection tier = tiers.getConfigurationSection(tierKey);
            if (tier == null) {
                continue;
            }
            int value;
            try {
                value = Integer.parseInt(tierKey.toLowerCase(Locale.ROOT).replace("tier", "").trim());
            } catch (NumberFormatException e) {
                value = content.getTiers().size() + 1;
            }
            ConfigurationSection tierSettings = tier.getConfigurationSection("tier-settings");
            int price = tierSettings == null ? 0 : tierSettings.getInt("cost", 0);
            String currency = tierSettings == null ? "iron" : tierSettings.getString("currency", "iron");
            ConfigurationSection tierItem = tier.getConfigurationSection("tier-item");
            ItemStack display = readItem(tierItem, "STONE", 1, 0);

            cn.mcyyt.sbedwarsshop.shop.ContentTier contentTier =
                    new cn.mcyyt.sbedwarsshop.shop.ContentTier(value, price, currency, display);

            ConfigurationSection buyItems = tier.getConfigurationSection("buy-items");
            if (buyItems != null) {
                for (String itemKey : buyItems.getKeys(false)) {
                    ConfigurationSection item = buyItems.getConfigurationSection(itemKey);
                    if (item == null || item.getString("material") == null) {
                        continue;
                    }
                    contentTier.getBuyItems().add(new cn.mcyyt.sbedwarsshop.shop.BuyItem(
                            item.getString("material", "STONE"),
                            item.getInt("amount", 1),
                            item.getInt("data", 0),
                            item.getString("enchants", ""),
                            item.getString("potion", ""),
                            item.getBoolean("auto-equip", false)));
                }
            }
            ConfigurationSection commands = tier.getConfigurationSection("buy-cmds");
            if (commands != null) {
                for (String commandKey : commands.getKeys(false)) {
                    contentTier.addCommand(commands.getString(commandKey));
                }
            }
            content.getTiers().add(contentTier);
        }
        content.getTiers().sort((a, b) -> Integer.compare(a.getValue(), b.getValue()));
        category.addContent(content);
        CONTENT_BY_PATH.put(content.getPath(), content);
    }

    private int resolveSlot(ConfigurationSection settings, ConfigurationSection section) {
        if (settings != null && settings.contains("content-slot")) {
            return clamp(settings.getInt("content-slot"), 0, 53);
        }
        int row = settings == null ? 0 : settings.getInt("content-row", 0);
        int column = settings == null ? 0 : settings.getInt("content-column", 0);
        if (row <= 0 || column <= 0) {
            row = section.getInt("content-row", 0);
            column = section.getInt("content-column", 0);
        }
        if (row > 0 && column > 0) {
            return clamp((row - 1) * 9 + (column - 1), 0, 53);
        }
        return clamp(section.getInt("content-slot", 0), 0, 53);
    }

    private ItemStack readItem(ConfigurationSection section, String defaultMaterial, int defaultAmount, int defaultData) {
        if (section == null) {
            return cn.mcyyt.sbedwarsshop.util.Util.item(defaultMaterial, defaultAmount, defaultData, false);
        }
        ItemStack item = cn.mcyyt.sbedwarsshop.util.Util.item(
                section.getString("material", defaultMaterial),
                section.getInt("amount", defaultAmount),
                section.contains("data") ? section.getInt("data") : defaultData,
                section.getBoolean("enchanted", false));
        return item;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private YamlConfiguration loadFile(File file) {
        if (!file.exists()) {
            plugin.saveResource(file.getName(), false);
        }
        return YamlConfiguration.loadConfiguration(file);
    }

    public static boolean exists() {
        return shopYml != null && !CATEGORIES.isEmpty();
    }

    public static void log(String message) {
        Main.getInstance().getLogger().info(message);
    }
}
