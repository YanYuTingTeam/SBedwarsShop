package cn.mcyyt.sbedwarsshop.util;

import cn.mcyyt.sbedwarsshop.ShopConfig;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.screamingsandals.bedwars.api.BedwarsAPI;
import org.screamingsandals.bedwars.api.game.Game;

import java.lang.reflect.Method;
import java.util.Locale;

/**
 * 货币处理: 铁锭/金锭/钻石/绿宝石, 或 (检测到 SBedwarsXP 时) 经验.
 */
public final class Economy {

    private static final String XP_MANAGER = "ldcr.BedwarsXP.api.XPManager";
    private static final String XP_CONFIG = "ldcr.BedwarsXP.Config";

    private Economy() {
    }

    public static boolean xpPluginPresent() {
        return Bukkit.getPluginManager().getPlugin("SBedwarsXP") != null;
    }

    /**
     * 当前玩家是否使用经验计价.
     */
    public static boolean xpMode(Player player) {
        String mode = ShopConfig.xpPrice == null ? "auto" : ShopConfig.xpPrice.toLowerCase(Locale.ROOT);
        if (mode.equals("false") || !xpPluginPresent()) {
            return false;
        }
        if (mode.equals("true")) {
            return true;
        }
        // auto: 需要该地图开启了经验模式
        return xpGameEnabled(player);
    }

    public static boolean xpGameEnabled(Player player) {
        Game game = BedwarsAPI.getInstance().getGameOfPlayer(player);
        if (game == null) {
            return false;
        }
        try {
            Class<?> config = Class.forName(XP_CONFIG);
            Object full = config.getField("fullXPBedwars").get(null);
            if (full instanceof Boolean && !((Boolean) full)) {
                return false;
            }
            Method method = config.getMethod("isGameEnabledXP", String.class);
            Object result = method.invoke(null, game.getName());
            return result instanceof Boolean && (Boolean) result;
        } catch (Throwable t) {
            return false;
        }
    }

    public static Material currencyMaterial(String currency) {
        switch (currency == null ? "" : currency.toLowerCase(Locale.ROOT)) {
            case "gold":
                return Material.GOLD_INGOT;
            case "diamond":
                return Material.DIAMOND;
            case "emerald":
                return Material.EMERALD;
            case "bronze":
                return Material.CLAY_BRICK;
            case "iron":
                return Material.IRON_INGOT;
            default:
                Material material = Material.matchMaterial(currency == null ? "" : currency.toUpperCase(Locale.ROOT));
                return material == null ? Material.IRON_INGOT : material;
        }
    }

    /**
     * 玩家当前持有的货币数量.
     */
    public static int count(Player player, String currency) {
        if (xpMode(player)) {
            return getXP(player);
        }
        Material material = currencyMaterial(currency);
        int amount = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() == material) {
                amount += item.getAmount();
            }
        }
        return amount;
    }

    /**
     * 扣钱.
     */
    public static boolean take(Player player, String currency, int amount) {
        if (amount <= 0) {
            return true;
        }
        if (xpMode(player)) {
            return takeXP(player, amount);
        }
        Material material = currencyMaterial(currency);
        if (count(player, currency) < amount) {
            return false;
        }
        int left = amount;
        ItemStack[] contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length && left > 0; i++) {
            ItemStack item = contents[i];
            if (item == null || item.getType() != material) {
                continue;
            }
            int takeFromStack = Math.min(left, item.getAmount());
            item.setAmount(item.getAmount() - takeFromStack);
            left -= takeFromStack;
            if (item.getAmount() <= 0) {
                player.getInventory().setItem(i, null);
            }
        }
        player.updateInventory();
        return left == 0;
    }

    public static String currencyName(Player player, String currency, boolean plural) {
        String key = xpMode(player) ? "shop.currency.xp" : "shop.currency." + (currency == null ? "iron" : currency.toLowerCase(Locale.ROOT));
        java.util.List<String> names = ShopConfig.langList(key);
        if (names.isEmpty()) {
            return xpMode(player) ? "经验" : currency;
        }
        return names.get(plural && names.size() > 1 ? 1 : 0);
    }

    /**
     * 一单位货币折算成多少经验.
     * 先在 SBedwarsShop 的 config.yml 的 xp-rate 段里找, 找不到再读 SBedwarsXP 的资源价值表, 最后兜底 1.
     */
    public static int xpValue(String currency) {
        String key = currency == null ? "iron" : currency.toLowerCase(Locale.ROOT);
        Integer configured = ShopConfig.XP_RATE.get(key);
        if (configured != null && configured > 0) {
            return configured;
        }
        try {
            Class<?> config = Class.forName(XP_CONFIG);
            Object table = config.getField("resources").get(null);
            if (table instanceof java.util.Map) {
                Object value = ((java.util.Map<?, ?>) table).get(currencyMaterial(key));
                if (value instanceof Integer && (Integer) value > 0) {
                    return (Integer) value;
                }
            }
        } catch (Throwable ignored) {
            // SBedwarsXP 不在时忽略
        }
        return 1;
    }

    /**
     * 一件商品折算成多少经验.
     */
    public static int xpCost(cn.mcyyt.sbedwarsshop.shop.ContentTier tier) {
        if (tier == null) {
            return 0;
        }
        int total = 0;
        for (java.util.Map.Entry<String, Integer> entry : tier.getPrices().entrySet()) {
            total += entry.getValue() * xpValue(entry.getKey());
        }
        return total;
    }

    public static String currencyColor(String currency) {
        switch (currency == null ? "" : currency.toLowerCase(Locale.ROOT)) {
            case "gold":
                return "§6";
            case "diamond":
                return "§b";
            case "emerald":
                return "§a";
            case "bronze":
                return "§e";
            case "iron":
            default:
                return "§f";
        }
    }

    public static int getXP(Player player) {
        Game game = BedwarsAPI.getInstance().getGameOfPlayer(player);
        if (game == null) {
            return 0;
        }
        try {
            Object manager = xpManager(game.getName());
            if (manager == null) {
                return 0;
            }
            Method method = manager.getClass().getMethod("getXP", Player.class);
            Object result = method.invoke(manager, player);
            return result instanceof Integer ? (Integer) result : 0;
        } catch (Throwable t) {
            return 0;
        }
    }

    public static boolean takeXP(Player player, int amount) {
        Game game = BedwarsAPI.getInstance().getGameOfPlayer(player);
        if (game == null) {
            return false;
        }
        try {
            Object manager = xpManager(game.getName());
            if (manager == null) {
                return false;
            }
            Method method = manager.getClass().getMethod("takeXP", Player.class, int.class);
            Object result = method.invoke(manager, player, amount);
            return !(result instanceof Boolean) || (Boolean) result;
        } catch (Throwable t) {
            return false;
        }
    }

    private static Object xpManager(String gameName) throws Exception {
        Class<?> clazz = Class.forName(XP_MANAGER);
        Method method = clazz.getMethod("getXPManager", String.class);
        return method.invoke(null, gameName);
    }
}
