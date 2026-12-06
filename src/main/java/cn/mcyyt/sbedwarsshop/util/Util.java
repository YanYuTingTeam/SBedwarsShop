package cn.mcyyt.sbedwarsshop.util;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 通用工具: 颜色 / 物品构建 / 音效.
 */
public final class Util {

    private Util() {
    }

    public static String color(String text) {
        if (text == null) {
            return "";
        }
        return ChatColor.translateAlternateColorCodes('&', text);
    }

    public static List<String> color(List<String> list) {
        List<String> out = new ArrayList<>();
        if (list == null) {
            return out;
        }
        for (String s : list) {
            out.add(color(s));
        }
        return out;
    }

    public static List<String> replace(List<String> list, String... pairs) {
        List<String> out = new ArrayList<>();
        if (list == null) {
            return out;
        }
        for (String s : list) {
            out.add(replace(s, pairs));
        }
        return out;
    }

    public static String replace(String text, String... pairs) {
        if (text == null) {
            return "";
        }
        String out = text;
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            out = out.replace(pairs[i], pairs[i + 1] == null ? "" : pairs[i + 1]);
        }
        return out;
    }

    public static Material material(String name) {
        if (name == null || name.isEmpty()) {
            return Material.STONE;
        }
        Material material = Material.matchMaterial(name.trim().toUpperCase(Locale.ROOT));
        return material == null ? Material.STONE : material;
    }

    public static ItemStack item(String materialName, int amount, int data, boolean enchanted) {
        Material material = material(materialName);
        ItemStack item = new ItemStack(material, Math.max(1, amount));
        if (data != 0) {
            //noinspection deprecation
            item.setDurability((short) data);
        }
        if (enchanted) {
            glow(item);
        }
        return item;
    }

    public static void glow(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.addEnchant(Enchantment.DURABILITY, 1, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            item.setItemMeta(meta);
        }
    }

    public static void name(ItemStack item, String name, List<String> lore) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return;
        }
        if (name != null && !name.isEmpty()) {
            meta.setDisplayName(color(name));
        }
        if (lore != null && !lore.isEmpty()) {
            meta.setLore(color(lore));
        }
        item.setItemMeta(meta);
    }

    public static void play(Player player, String... sounds) {
        if (player == null) {
            return;
        }
        for (String name : sounds) {
            try {
                Sound sound = Sound.valueOf(name);
                player.playSound(player.getLocation(), sound, 1.0F, 1.0F);
                return;
            } catch (IllegalArgumentException ignored) {
                // try next name
            }
        }
    }

    /**
     * 物品的显示名称: 优先自定义名称, 否则用材质名(去掉下划线并转小写).
     */
    private static final java.util.Map<String, String> CN_NAMES = new java.util.HashMap<>();

    static {
        // 方块
        add("STONE", "石头"); add("COBBLESTONE", "圆石"); add("MOSSY_COBBLESTONE", "苔石");
        add("SANDSTONE", "砂岩"); add("RED_SANDSTONE", "红砂岩"); add("WOOD", "木板");
        add("LOG", "原木"); add("LOG_2", "原木"); add("LEAVES", "树叶");
        add("ENDER_STONE", "末地石"); add("OBSIDIAN", "黑曜石"); add("CLAY", "粘土");
        add("CLAY_BRICK", "粘土砖"); add("BRICK", "砖块"); add("GLASS", "玻璃");
        add("STAINED_GLASS", "染色玻璃"); add("STAINED_GLASS_PANE", "玻璃板");
        add("GLASS_PANE", "玻璃板"); add("THIN_GLASS", "玻璃板"); add("WOOL", "羊毛");
        add("CARPET", "地毯"); add("LADDER", "梯子"); add("CHEST", "箱子");
        add("ENDER_CHEST", "末影箱"); add("TNT", "TNT"); add("WEB", "蜘蛛网");
        add("ICE", "冰"); add("PACKED_ICE", "浮冰"); add("SNOW_BLOCK", "雪块");
        add("SOUL_SAND", "灵魂沙"); add("NETHERRACK", "地狱岩"); add("QUARTZ_BLOCK", "石英块");
        add("GLOWSTONE", "萤石"); add("HAY_BLOCK", "干草块"); add("SPONGE", "海绵");
        add("SLIME_BLOCK", "粘液块"); add("IRON_BLOCK", "铁块"); add("GOLD_BLOCK", "金块");
        add("DIAMOND_BLOCK", "钻石块"); add("EMERALD_BLOCK", "绿宝石块"); add("COAL_BLOCK", "煤炭块");
        add("LAPIS_BLOCK", "青金石块"); add("REDSTONE_BLOCK", "红石块"); add("IRON_BARS", "铁栏杆");
        add("FENCE", "栅栏"); add("FENCE_GATE", "栅栏门"); add("SMOOTH_BRICK", "石砖");
        add("STEP", "台阶"); add("WOOD_STEP", "木台阶"); add("WOOD_STAIRS", "木楼梯");
        add("SMOOTH_STAIRS", "石砖楼梯"); add("COBBLESTONE_STAIRS", "圆石楼梯");
        add("BRICK_STAIRS", "砖块楼梯"); add("SANDSTONE_STAIRS", "砂岩楼梯");
        add("QUARTZ_STAIRS", "石英楼梯"); add("PURPUR_BLOCK", "紫珀块"); add("PURPUR_STAIRS", "紫珀楼梯");
        add("END_BRICKS", "末地石砖"); add("PRISMARINE", "海晶石"); add("SEA_LANTERN", "海晶灯");
        add("BEACON", "信标"); add("ANVIL", "铁砧"); add("HOPPER", "漏斗");
        add("DROPPER", "投掷器"); add("DISPENSER", "发射器"); add("TORCH", "火把");
        add("STONE_BUTTON", "按钮"); add("LEVER", "拉杆"); add("TRIPWIRE_HOOK", "绊线钩");
        // 武器
        add("WOOD_SWORD", "木剑"); add("STONE_SWORD", "石剑"); add("IRON_SWORD", "铁剑");
        add("GOLD_SWORD", "金剑"); add("DIAMOND_SWORD", "钻石剑"); add("BOW", "弓");
        add("ARROW", "箭"); add("FISHING_ROD", "钓鱼竿"); add("SHIELD", "盾牌");
        add("IRON_AXE", "铁斧"); add("DIAMOND_AXE", "钻石斧"); add("GOLD_AXE", "金斧");
        add("STONE_AXE", "石斧"); add("WOOD_AXE", "木斧");
        // 工具
        add("WOOD_PICKAXE", "木镐"); add("STONE_PICKAXE", "石镐"); add("IRON_PICKAXE", "铁镐");
        add("GOLD_PICKAXE", "金镐"); add("DIAMOND_PICKAXE", "钻石镐"); add("SHEARS", "剪刀");
        add("FLINT_AND_STEEL", "打火石"); add("FIREWORK", "烟花"); add("FIREWORK_CHARGE", "烟花火箭");
        // 护甲
        add("LEATHER_HELMET", "皮革帽子"); add("LEATHER_CHESTPLATE", "皮革外套");
        add("LEATHER_LEGGINGS", "皮革裤子"); add("LEATHER_BOOTS", "皮革靴子");
        add("CHAINMAIL_HELMET", "锁链头盔"); add("CHAINMAIL_CHESTPLATE", "锁链胸甲");
        add("CHAINMAIL_LEGGINGS", "锁链护腿"); add("CHAINMAIL_BOOTS", "锁链靴子");
        add("IRON_HELMET", "铁头盔"); add("IRON_CHESTPLATE", "铁胸甲");
        add("IRON_LEGGINGS", "铁护腿"); add("IRON_BOOTS", "铁靴子");
        add("GOLD_HELMET", "金头盔"); add("GOLD_CHESTPLATE", "金胸甲");
        add("GOLD_LEGGINGS", "金护腿"); add("GOLD_BOOTS", "金靴子");
        add("DIAMOND_HELMET", "钻石头盔"); add("DIAMOND_CHESTPLATE", "钻石胸甲");
        add("DIAMOND_LEGGINGS", "钻石护腿"); add("DIAMOND_BOOTS", "钻石靴子");
        // 食物 / 消耗品
        add("APPLE", "苹果"); add("GOLDEN_APPLE", "金苹果"); add("BREAD", "面包");
        add("COOKED_BEEF", "牛排"); add("GRILLED_PORK", "熟猪排"); add("PORK", "生猪排");
        add("COOKED_CHICKEN", "熟鸡肉"); add("COOKED_FISH", "熟鱼"); add("CAKE", "蛋糕");
        add("MUSHROOM_SOUP", "蘑菇煲"); add("POTION", "药水"); add("SPLASH_POTION", "喷溅药水");
        add("EXP_BOTTLE", "附魔之瓶"); add("ENDER_PEARL", "末影珍珠"); add("EGG", "蛋");
        add("SNOW_BALL", "雪球"); add("BLAZE_ROD", "烈焰棒"); add("STICK", "木棍");
        add("BUCKET", "桶"); add("WATER_BUCKET", "水桶"); add("LAVA_BUCKET", "岩浆桶");
        add("IRON_INGOT", "铁锭"); add("GOLD_INGOT", "金锭"); add("DIAMOND", "钻石");
        add("EMERALD", "绿宝石"); add("COAL", "煤炭"); add("FLINT", "燧石");
        add("STRING", "线"); add("FEATHER", "羽毛"); add("BONE", "骨头");
        add("SLIME_BALL", "粘液球"); add("SULPHUR", "火药"); add("REDSTONE", "红石");
        add("GLOWSTONE_DUST", "萤石粉"); add("SUGAR", "糖"); add("PAPER", "纸");
        add("BOOK", "书"); add("ENCHANTED_BOOK", "附魔书"); add("NAME_TAG", "命名牌");
        add("SADDLE", "鞍"); add("FIREBALL", "火焰弹"); add("COMPASS", "指南针");
        add("WATCH", "时钟"); add("MAP", "地图"); add("BED", "床");
        add("MONSTER_EGG", "怪物蛋"); add("INK_SACK", "染料"); add("PRISMARINE_SHARD", "海晶碎片");
        add("PRISMARINE_CRYSTALS", "海晶砂粒"); add("END_CRYSTAL", "末影水晶");
        add("DRAGON_EGG", "龙蛋"); add("IRON_DOOR", "铁门"); add("WOOD_DOOR", "木门");
        add("SIGN", "告示牌"); add("ITEM_FRAME", "物品展示框"); add("PAINTING", "画");
        add("BARRIER", "屏障"); add("STAINED_CLAY", "染色粘土"); add("HARD_CLAY", "硬化粘土");
        add("STAINED_GLASS", "染色玻璃"); add("STAINED_GLASS_PANE", "染色玻璃板");
    }

    private static void add(String material, String chinese) {
        CN_NAMES.put(material, chinese);
    }

    /**
     * 材质的中文名, 找不到时回退英文名.
     */
    public static String chineseName(org.bukkit.Material material) {
        if (material == null) {
            return "";
        }
        String name = CN_NAMES.get(material.name());
        if (name != null) {
            return name;
        }
        return material.name().toLowerCase(Locale.ROOT).replace('_', ' ');
    }

    public static String itemName(org.bukkit.inventory.ItemStack item) {
        if (item == null) {
            return "";
        }
        org.bukkit.inventory.meta.ItemMeta meta = item.getItemMeta();
        if (meta != null && meta.hasDisplayName() && !meta.getDisplayName().isEmpty()) {
            return meta.getDisplayName();
        }
        return chineseName(item.getType());
    }

    /**
     * 玩家所在队伍的颜色(用于皮革护甲染色), 不在队伍里返回 null.
     */
    public static org.bukkit.Color teamColor(Player player) {
        try {
            org.screamingsandals.bedwars.api.game.Game game =
                    org.screamingsandals.bedwars.api.BedwarsAPI.getInstance().getGameOfPlayer(player);
            if (game == null) {
                return null;
            }
            org.screamingsandals.bedwars.api.Team team = game.getTeamOfPlayer(player);
            if (team == null || team.getColor() == null) {
                return null;
            }
            switch (team.getColor()) {
                case WHITE: return org.bukkit.Color.fromRGB(0xFFFFFF);
                case ORANGE: return org.bukkit.Color.fromRGB(0xD87F33);
                case MAGENTA: return org.bukkit.Color.fromRGB(0xB24CD8);
                case LIGHT_BLUE: return org.bukkit.Color.fromRGB(0x6699D8);
                case YELLOW: return org.bukkit.Color.fromRGB(0xE5E533);
                case LIME: return org.bukkit.Color.fromRGB(0x7FCC19);
                case PINK: return org.bukkit.Color.fromRGB(0xF27FA5);
                case GRAY: return org.bukkit.Color.fromRGB(0x4C4C4C);
                case LIGHT_GRAY: return org.bukkit.Color.fromRGB(0x999999);
                case CYAN: return org.bukkit.Color.fromRGB(0x4C7F99);
                case BLUE: return org.bukkit.Color.fromRGB(0x334CB2);
                case BROWN: return org.bukkit.Color.fromRGB(0x664C33);
                case GREEN: return org.bukkit.Color.fromRGB(0x667F33);
                case RED: return org.bukkit.Color.fromRGB(0xB02E26);
                case BLACK: return org.bukkit.Color.fromRGB(0x1D1D21);
                default: return null;
            }
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * 给皮革护甲染上队伍颜色.
     */
    public static org.bukkit.inventory.ItemStack colorLeather(org.bukkit.inventory.ItemStack item, org.bukkit.Color color) {
        if (item == null || color == null) {
            return item;
        }
        if (!item.getType().name().startsWith("LEATHER_")) {
            return item;
        }
        org.bukkit.inventory.meta.ItemMeta meta = item.getItemMeta();
        if (meta instanceof org.bukkit.inventory.meta.LeatherArmorMeta) {
            ((org.bukkit.inventory.meta.LeatherArmorMeta) meta).setColor(color);
            item.setItemMeta(meta);
        }
        return item;
    }

    public static String roman(int number) {
        switch (number) {
            case 1: return "I";
            case 2: return "II";
            case 3: return "III";
            case 4: return "IV";
            case 5: return "V";
            case 6: return "VI";
            case 7: return "VII";
            case 8: return "VIII";
            case 9: return "IX";
            case 10: return "X";
            default: return String.valueOf(number);
        }
    }
}
