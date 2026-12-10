package cn.mcyyt.sbedwarsshop.shop;

import cn.mcyyt.sbedwarsshop.Main;
import cn.mcyyt.sbedwarsshop.ShopConfig;
import cn.mcyyt.sbedwarsshop.util.Util;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionData;
import org.bukkit.potion.PotionType;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * BedwarsRel 风格商店读取器.
 *
 * <p>BedwarsRel 只支持"排版顺序"(category order / offers 列表顺序), 没有坐标概念,
 * 因此本插件在 rel 模式的 shop.yml 里改成坐标定位: 分类与商品都可以写
 * {@code slot} 或者 {@code row} + {@code column}(都从 1 开始), 不写才按顺序自动排.</p>
 *
 * <p>价格与奖励沿用 BedwarsRel 写法: {@code price} 是 {@code [{type, amount}]} 列表,
 * {@code reward} 是 {@code [{type, amount, meta}]} 列表, 可以直接从 BedwarsRel 的
 * shop.yml 复制过来.</p>
 */
public final class RelShopLoader {

    private RelShopLoader() {
    }

    public static void load(FileConfiguration config) {
        load(config, false);
    }

    /**
     * @param append true 时把配置里的分类追加到已有分类后面(用于 special.yml 这种附加商店).
     */
    public static void load(FileConfiguration config, boolean append) {
        if (!append) {
            ShopConfig.CATEGORIES.clear();
            ShopConfig.CONTENT_BY_PATH.clear();
            ShopConfig.QUICK_BUY.clear();
        }

        ConfigurationSection settings = config.getConfigurationSection("shop-settings");
        int indexSize = settings == null ? 54 : settings.getInt("index-size", 54);
        indexSize = Math.max(9, Math.min(54, (indexSize + 8) / 9 * 9));
        ShopConfig.indexSize = indexSize;
        ShopConfig.backSlot = settings == null ? indexSize - 5 : settings.getInt("back-slot", indexSize - 5);
        ItemStack back = settings == null ? null : readStack(settings.getConfigurationSection("back-item"));
        if (back == null) {
            back = new ItemStack(Material.BARRIER);
            ItemMeta meta = back.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(Util.color(ShopConfig.lang("shop.back-name", "&c返回")));
                back.setItemMeta(meta);
            }
        }
        ShopConfig.backItem = back;

        ConfigurationSection categories = config.getConfigurationSection("categories");
        if (categories == null) {
            Main.getInstance().getLogger().warning("rel/shop.yml 里没有 categories 段, 商店将是空的");
            return;
        }

        int autoCategorySlot = 10;
        for (String categoryKey : categories.getKeys(false)) {
            ConfigurationSection section = categories.getConfigurationSection(categoryKey);
            if (section == null) {
                continue;
            }

            // target: 把商品直接追加进已经存在的分类(特殊道具用), 而不是新开一个分类
            // 支持用逗号写多个候选分类, 取第一个存在的(rel 用 usefulstuff, 1058 用 utility)
            String target = section.getString("target", "").trim();
            ShopCategory existing = null;
            if (!target.isEmpty()) {
                for (String candidate : target.split(",")) {
                    existing = findCategory(candidate.trim());
                    if (existing != null) {
                        break;
                    }
                }
                if (existing == null) {
                    Main.getInstance().getLogger().info("商店分类 " + target + " 不存在, 跳过 " + categoryKey + " 的商品");
                    continue;
                }
            }
            String effectiveKey = existing != null ? existing.getKey() : categoryKey;

            List<CategoryContent> contents = readOffers(section, effectiveKey);
            if (contents.isEmpty()) {
                Main.getInstance().getLogger().warning("rel/shop.yml 的分类 " + categoryKey + " 没有任何商品, 已跳过");
                continue;
            }

            if (existing != null) {
                for (CategoryContent content : contents) {
                    existing.addContent(content);
                    ShopConfig.CONTENT_BY_PATH.put(content.getPath(), content);
                }
                continue;
            }

            int slot = resolveSlot(section, autoCategorySlot);
            autoCategorySlot = Math.min(indexSize - 1, slot + 1);

            String name = section.getString("name", categoryKey);
            List<String> lore = new ArrayList<>(section.getStringList("lore"));
            ItemStack icon = decorate(readCategoryIcon(section), name, lore);

            ShopCategory category = new ShopCategory(categoryKey, slot, icon, name, lore);
            for (CategoryContent content : contents) {
                category.addContent(content);
                ShopConfig.CONTENT_BY_PATH.put(content.getPath(), content);
            }
            ShopConfig.CATEGORIES.add(category);
        }
    }

    private static ShopCategory findCategory(String key) {
        for (ShopCategory category : ShopConfig.CATEGORIES) {
            if (category.getKey().equalsIgnoreCase(key)) {
                return category;
            }
        }
        return null;
    }

    private static ItemStack readCategoryIcon(ConfigurationSection section) {
        ItemStack icon = null;
        if (section.isString("item")) {
            Material material = Material.matchMaterial(section.getString("item", "STONE").toUpperCase(Locale.ROOT));
            icon = new ItemStack(material == null ? Material.STONE : material);
        }
        if (icon == null) {
            icon = readStack(section.getConfigurationSection("item"));
        }
        if (icon == null) {
            icon = readStack(section.getConfigurationSection("icon"));
        }
        return icon == null ? new ItemStack(Material.STONE) : icon;
    }

    private static List<CategoryContent> readOffers(ConfigurationSection section, String categoryKey) {
        List<CategoryContent> contents = new ArrayList<>();
        int autoOfferSlot = 10;
        ConfigurationSection offers = section.getConfigurationSection("offers");
        if (offers != null) {
            for (String offerKey : offers.getKeys(false)) {
                ConfigurationSection offer = offers.getConfigurationSection(offerKey);
                if (offer == null) {
                    continue;
                }
                CategoryContent content = readOffer(categoryKey, offerKey, offer, autoOfferSlot);
                if (content == null) {
                    continue;
                }
                autoOfferSlot = Math.min(ShopConfig.indexSize - 1, content.getSlot() + 1);
                contents.add(content);
            }
        } else {
            int index = 1;
            for (Map<?, ?> raw : section.getMapList("offers")) {
                ConfigurationSection offer = toSection(raw);
                if (offer == null) {
                    continue;
                }
                CategoryContent content = readOffer(categoryKey, "offer" + index++, offer, autoOfferSlot);
                if (content == null) {
                    continue;
                }
                autoOfferSlot = Math.min(ShopConfig.indexSize - 1, content.getSlot() + 1);
                contents.add(content);
            }
        }
        return contents;
    }

    private static CategoryContent readOffer(String categoryKey, String offerKey, ConfigurationSection offer, int autoSlot) {
        // 可选: require-item 指定需要的道具 id, 没有安装对应插件/道具时直接跳过这个商品
        String requireItem = offer.getString("require-item", offer.getString("require-style"));
        if (requireItem != null && !requireItem.isEmpty()) {
            if (externalItem(requireItem) == null) {
                return null;
            }
        }
        int slot = resolveSlot(offer, autoSlot);
        boolean permanent = offer.getBoolean("permanent", false);
        int weight = offer.getInt("weight", 0);
        String displayName = offer.getString("name", offer.getString("display-name"));
        List<String> displayLore = offer.isList("lore") ? offer.getStringList("lore")
                : (offer.isList("display-lore") ? offer.getStringList("display-lore") : null);

        CategoryContent content = new CategoryContent(categoryKey, offerKey, slot, permanent, weight,
                displayName, displayLore);

        List<ItemStack> rewards = readStacks(offer, "reward");
        if (rewards.isEmpty()) {
            rewards = readStacks(offer, "rewards");
        }
        ItemStack display = rewards.isEmpty() ? readStack(offer.getConfigurationSection("item")) : rewards.get(0).clone();
        if (display == null) {
            display = readStack(offer.getConfigurationSection("icon"));
        }
        if (display == null) {
            display = new ItemStack(Material.STONE);
        }
        ContentTier tier = new ContentTier(1, display);

        for (Map.Entry<String, Integer> entry : readPrices(offer).entrySet()) {
            tier.addPrice(entry.getKey(), entry.getValue());
        }
        for (ItemStack reward : rewards) {
            tier.getBuyItems().add(new BuyItem(reward, false));
        }
        for (String command : offer.getStringList("buy-cmds")) {
            tier.addCommand(command);
        }
        for (String command : offer.getStringList("commands")) {
            tier.addCommand(command);
        }
        content.getTiers().add(tier);
        return content;
    }

    /* ------------------------------------------------------------------ */
    /* 工具方法                                                            */
    /* ------------------------------------------------------------------ */

    /** 读取 slot, 或 row/column(1 起算). 都没有则用 fallback. */
    private static int resolveSlot(ConfigurationSection section, int fallback) {
        if (section.isInt("slot")) {
            return Math.max(0, Math.min(ShopConfig.indexSize - 1, section.getInt("slot")));
        }
        if (section.isInt("content-slot")) {
            return Math.max(0, Math.min(ShopConfig.indexSize - 1, section.getInt("content-slot")));
        }
        int row = section.getInt("row", section.getInt("content-row", 0));
        int column = section.getInt("column", section.getInt("content-column", 0));
        if (row > 0 && column > 0) {
            int slot = (row - 1) * 9 + (column - 1);
            return Math.max(0, Math.min(ShopConfig.indexSize - 1, slot));
        }
        return Math.max(0, Math.min(ShopConfig.indexSize - 1, fallback));
    }

    /**
     * 从已启用的 SBedwarsItem 注册表读取道具.
     */
    private static Object externalItem(String id) {
        Plugin plugin = Bukkit.getPluginManager().getPlugin("SBedwarsItem");
        if (plugin == null || !plugin.isEnabled()) return null;
        try {
            Class<?> items = Class.forName("cn.mcyyt.sbedwarsitem.item.Items", true, plugin.getClass().getClassLoader());
            return items.getMethod("get", String.class).invoke(null, id);
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return null;
        }
    }

    static ItemStack buildExternalItem(String id, int amount) {
        Object item = externalItem(id);
        if (item == null) return null;
        try {
            return (ItemStack) item.getClass().getMethod("createItem", int.class).invoke(item, amount);
        } catch (ReflectiveOperationException | LinkageError ex) {
            return null;
        }
    }

    private static Map<String, Integer> readPrices(ConfigurationSection offer) {
        Map<String, Integer> prices = new LinkedHashMap<>();
        List<Map<?, ?>> list = offer.getMapList("price");
        if (!list.isEmpty()) {
            for (Map<?, ?> raw : list) {
                String type = null;
                int amount = 1;
                for (Map.Entry<?, ?> entry : raw.entrySet()) {
                    String key = String.valueOf(entry.getKey());
                    if (key.equalsIgnoreCase("type") || key.equalsIgnoreCase("material")
                            || key.equalsIgnoreCase("currency")) {
                        type = String.valueOf(entry.getValue());
                    } else if (key.equalsIgnoreCase("amount")) {
                        amount = toInt(entry.getValue(), 1);
                    }
                }
                if (type != null && amount > 0) {
                    prices.merge(currencyKey(type), amount, Integer::sum);
                }
            }
            return prices;
        }
        ConfigurationSection price = offer.getConfigurationSection("price");
        if (price != null) {
            String type = price.getString("type", price.getString("material", price.getString("currency")));
            int amount = price.getInt("amount", 1);
            if (type != null && amount > 0) {
                prices.put(currencyKey(type), amount);
            }
            return prices;
        }
        if (offer.isInt("cost")) {
            String currency = offer.getString("currency", "iron");
            prices.put(currencyKey(currency), offer.getInt("cost"));
        }
        return prices;
    }

    /** BedwarsRel 里价格写的是物品材质名, 这里映射到本插件的货币 key. */
    private static String currencyKey(String raw) {
        String name = raw == null ? "" : raw.trim().toUpperCase(Locale.ROOT);
        switch (name) {
            case "IRON_INGOT":
            case "IRON":
                return "iron";
            case "GOLD_INGOT":
            case "GOLD":
                return "gold";
            case "DIAMOND":
                return "diamond";
            case "EMERALD":
                return "emerald";
            case "CLAY_BRICK":
            case "BRICK":
            case "BRONZE":
                return "bronze";
            default:
                return name.toLowerCase(Locale.ROOT);
        }
    }

    private static List<ItemStack> readStacks(ConfigurationSection section, String path) {
        List<ItemStack> stacks = new ArrayList<>();
        List<Map<?, ?>> list = section.getMapList(path);
        for (Map<?, ?> raw : list) {
            ItemStack stack = deserialize(raw);
            if (stack != null) {
                stacks.add(stack);
            }
        }
        if (stacks.isEmpty()) {
            ItemStack single = readStack(section.getConfigurationSection(path));
            if (single != null) {
                stacks.add(single);
            }
        }
        return stacks;
    }

    private static ItemStack readStack(ConfigurationSection section) {
        if (section == null) {
            return null;
        }
        Map<String, Object> values = section.getValues(true);
        ItemStack stack = deserialize(values);
        applyLegacyPotion(stack, values);
        return stack;
    }

    /**
     * BedwarsRel 的商店是 1.8 时代的, 药水用 {@code damage}(8193 / 8197 / 8229 ...) 表示种类,
     * 1.9+ 之后要用 {@link PotionMeta#setBasePotionData}. 这里把旧格式翻译成现代药水数据,
     * 否则所有药水都会变成一瓶水.
     */
    private static void applyLegacyPotion(ItemStack stack, Map<?, ?> raw) {
        if (stack == null || raw == null) {
            return;
        }
        Material type = stack.getType();
        if (type != Material.POTION && type != Material.SPLASH_POTION && type != Material.LINGERING_POTION) {
            return;
        }
        Object rawDamage = null;
        for (Map.Entry<?, ?> entry : raw.entrySet()) {
            String key = String.valueOf(entry.getKey());
            if (key.equals("damage") || key.equals("data")) {
                rawDamage = entry.getValue();
                break;
            }
        }
        int damage = toInt(rawDamage, 0);
        if (damage <= 0) {
            return;
        }
        PotionType potionType = legacyPotionType(damage & 0x1F);
        if (potionType == null) {
            return;
        }
        boolean splash = (damage & 0x4000) != 0;
        boolean extended = (damage & 0x40) != 0;
        boolean upgraded = (damage & 0x20) != 0;
        if (splash) {
            stack.setType(Material.SPLASH_POTION);
        } else if (type == Material.SPLASH_POTION || type == Material.LINGERING_POTION) {
            stack.setType(Material.POTION);
        }
        ItemMeta meta = stack.getItemMeta();
        if (meta instanceof PotionMeta) {
            ((PotionMeta) meta).setBasePotionData(new PotionData(potionType, extended && !upgraded, splash));
            stack.setItemMeta(meta);
        }
    }

    /**
     * 1.8 药水 damage 的低 5 位对应的药水种类.
     */
    private static PotionType legacyPotionType(int id) {
        switch (id) {
            case 1: return PotionType.REGEN;
            case 2: return PotionType.SPEED;
            case 3: return PotionType.FIRE_RESISTANCE;
            case 4: return PotionType.POISON;
            case 5: return PotionType.INSTANT_HEAL;
            case 6: return PotionType.NIGHT_VISION;
            case 8: return PotionType.WEAKNESS;
            case 9: return PotionType.STRENGTH;
            case 10: return PotionType.SLOWNESS;
            case 11: return PotionType.JUMP;
            case 12: return PotionType.INSTANT_DAMAGE;
            case 13: return PotionType.WATER_BREATHING;
            case 14: return PotionType.INVISIBILITY;
            default: return null;
        }
    }

    /**
     * 用 Bukkit 自带的 ItemStack 反序列化, 这样 BedwarsRel 的 {@code meta} 段
     * (display-name / lore / enchants / meta-type / Unbreakable ...) 都能直接吃下.
     */
    private static ItemStack deserialize(Map<?, ?> raw) {
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        Map<String, Object> map = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : raw.entrySet()) {
            String key = String.valueOf(entry.getKey());
            if (key.equals("==") || key.equals("v")) {
                continue;
            }
            map.put(key, entry.getValue());
        }
        try {
            ItemStack stack = ItemStack.deserialize(map);
            if (stack != null && stack.getType() != Material.AIR) {
                return stack;
            }
        } catch (Throwable throwable) {
            String type = String.valueOf(map.get("type"));
            Main.getInstance().getLogger().warning("无法读取商店物品 " + type + ": " + throwable);
            Material material = Material.matchMaterial(type);
            if (material != null) {
                return new ItemStack(material, Math.max(1, toInt(map.get("amount"), 1)));
            }
        }
        return null;
    }

    private static ItemStack decorate(ItemStack item, String name, List<String> lore) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }
        meta.setDisplayName(Util.color(name));
        meta.setLore(Util.color(lore));
        item.setItemMeta(meta);
        return item;
    }

    private static ConfigurationSection toSection(Map<?, ?> raw) {
        YamlConfiguration temp = new YamlConfiguration();
        for (Map.Entry<?, ?> entry : raw.entrySet()) {
            temp.set(String.valueOf(entry.getKey()), entry.getValue());
        }
        return temp;
    }

    private static int toInt(Object value, int fallback) {
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
