package cn.mcyyt.sbedwarsshop.shop;

import cn.mcyyt.sbedwarsshop.Main;
import cn.mcyyt.sbedwarsshop.ShopCache;
import cn.mcyyt.sbedwarsshop.ShopConfig;
import cn.mcyyt.sbedwarsshop.util.Economy;
import cn.mcyyt.sbedwarsshop.util.Sounds;
import cn.mcyyt.sbedwarsshop.util.Util;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 商店界面渲染与购买逻辑 (BedWars1058 普通商店的移植).
 */
public final class ShopGui {

    public static final String TYPE_INDEX = "index";
    public static final String TYPE_CATEGORY = "category";
    /** rel 模式: 第一排分类, 第二排玻璃高亮, 第三~六排商品. */
    public static final String TYPE_TABBED = "tabbed";

    /** rel 模式下玻璃条所在的行 (0 起算). */
    private static final int TAB_GLASS_ROW = 1;
    /** 分类图标所在行. */
    private static final int TAB_BAR_ROW = 0;
    /** 商品区起始槽位. */
    private static final int TAB_CONTENT_START = 18;

    /** 每个玩家的购买模式: true = 铁桶(一次买一组), false = 岩浆桶(买光); 没记录时用配置默认值. */
    private static final Map<UUID, Boolean> STACK_MODE = new java.util.concurrent.ConcurrentHashMap<>();

    private ShopGui() {
    }

    /* ------------------------------------------------------------------ */
    /* Shift 购买模式 (床战原版商店的铁桶按钮)                              */
    /* ------------------------------------------------------------------ */

    /** 是否一次买一整组(铁桶状态). */
    public static boolean isStackMode(Player player) {
        Boolean value = STACK_MODE.get(player.getUniqueId());
        return value != null ? value : ShopConfig.shiftModeDefault;
    }

    /** 切换"一次买一组 / 一次买一个". */
    public static void toggleStackMode(Player player) {
        STACK_MODE.put(player.getUniqueId(), !isStackMode(player));
    }

    /** 模式按钮所在槽位(界面最后一格). */
    private static int modeSlot(int size) {
        return Math.max(0, size - 1);
    }

    /** 玩家退出时清掉模式状态. */
    public static void resetMode(Player player) {
        STACK_MODE.remove(player.getUniqueId());
    }

    /** 铁桶 = 一次买一组, 岩浆桶 = 一次买一个. */
    public static ItemStack modeButton(Player player) {
        boolean stack = isStackMode(player);
        Material material = stack ? Material.BUCKET : Material.LAVA_BUCKET;
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            String state = stack
                    ? ShopConfig.lang("shop.mode.stack", "&a一次买一组")
                    : ShopConfig.lang("shop.mode.single", "&e一次买一个");
            meta.setDisplayName(Util.color(ShopConfig.lang("shop.mode.name", "&b购买模式: &f{state}")
                    .replace("{state}", state)));
            meta.setLore(Util.color(java.util.Arrays.asList(
                    ShopConfig.lang("shop.mode.lore1", "&7点击切换: 一组 / 一个"),
                    ShopConfig.lang("shop.mode.lore2", "&7Shift+左键 按当前模式购买"))));
            item.setItemMeta(meta);
        }
        return item;
    }

    /* ------------------------------------------------------------------ */
    /* 打开界面                                                            */
    /* ------------------------------------------------------------------ */

    public static void openIndex(Player player) {
        if (ShopConfig.isRelMode()) {
            openTabbed(player, null);
            return;
        }
        if (!ensureInGame(player)) {
            return;
        }
        String title = Util.color(ShopConfig.lang("shop.index-title", "&8商店"));
        ShopHolder holder = new ShopHolder(TYPE_INDEX, null);
        Inventory inventory = Bukkit.createInventory(holder, ShopConfig.indexSize, title);
        holder.setInventory(inventory);

        for (ShopCategory category : ShopConfig.CATEGORIES) {
            if (category.getSlot() < 0 || category.getSlot() >= ShopConfig.indexSize) {
                continue;
            }
            ItemStack icon = category.getIcon();
            if (icon == null) {
                continue;
            }
            Util.name(icon, category.getName(), category.getLore());
            inventory.setItem(category.getSlot(), icon);
        }

        for (java.util.Map.Entry<Integer, CategoryContent> entry : ShopConfig.QUICK_BUY.entrySet()) {
            int slot = entry.getKey();
            if (slot < 0 || slot >= ShopConfig.indexSize) {
                continue;
            }
            ItemStack item = buildContentItem(player, entry.getValue());
            if (item != null) {
                inventory.setItem(slot, item);
            }
        }

        player.openInventory(inventory);
    }

    public static void openCategory(Player player, ShopCategory category) {
        if (ShopConfig.isRelMode()) {
            openTabbed(player, category);
            return;
        }
        if (!ensureInGame(player) || category == null) {
            return;
        }
        String title = Util.color(Util.replace(ShopConfig.lang("shop.category-title", "&8{category}"),
                "{category}", category.getName()));
        ShopHolder holder = new ShopHolder(TYPE_CATEGORY, category);
        Inventory inventory = Bukkit.createInventory(holder, ShopConfig.indexSize, title);
        holder.setInventory(inventory);

        for (CategoryContent content : category.getContents()) {
            int slot = content.getSlot();
            if (slot < 0 || slot >= ShopConfig.indexSize) {
                continue;
            }
            ItemStack item = buildContentItem(player, content);
            if (item != null) {
                inventory.setItem(slot, item);
            }
        }
        if (ShopConfig.backItem != null && ShopConfig.backSlot >= 0 && ShopConfig.backSlot < ShopConfig.indexSize) {
            ItemStack back = ShopConfig.backItem.clone();
            Util.name(back, ShopConfig.lang("shop.back-name", "&c返回"), null);
            inventory.setItem(ShopConfig.backSlot, back);
        }
        player.openInventory(inventory);
    }

    /**
     * BedwarsRel 风格的标签页界面: 第一排分类图标, 第二排玻璃板(当前分类下方为绿色),
     * 第三~六排是该分类的商品.
     */
    public static void openTabbed(Player player, ShopCategory selected) {
        if (!ensureInGame(player)) {
            return;
        }
        if (ShopConfig.CATEGORIES.isEmpty()) {
            player.sendMessage(Util.color(ShopConfig.lang("shop.message.no-category", "&c商店还没有配置任何分类")));
            return;
        }
        if (selected == null) {
            selected = ShopConfig.CATEGORIES.get(0);
        }
        int size = Math.max(27, Math.min(54, ShopConfig.indexSize));
        String title = Util.color(Util.replace(ShopConfig.lang("shop.category-title", "&8{category}"),
                "{category}", selected.getName()));
        ShopHolder holder = new ShopHolder(TYPE_TABBED, selected);
        Inventory inventory = Bukkit.createInventory(holder, size, title);
        holder.setInventory(inventory);

        int barSlot = tabBarSlot(selected);
        for (ShopCategory category : ShopConfig.CATEGORIES) {
            int slot = tabBarSlot(category);
            if (slot < 0 || slot > 8) {
                continue;
            }
            ItemStack icon = category.getIcon();
            if (icon == null) {
                continue;
            }
            Util.name(icon, category.getName(), category.getLore());
            inventory.setItem(slot, icon);
        }

        for (int i = 0; i < 9; i++) {
            int slot = TAB_GLASS_ROW * 9 + i;
            if (slot >= size) {
                break;
            }
            inventory.setItem(slot, glass(i == barSlot));
        }

        for (CategoryContent content : selected.getContents()) {
            int slot = content.getSlot();
            if (slot < TAB_CONTENT_START || slot >= size) {
                continue;
            }
            ItemStack item = buildContentItem(player, content);
            if (item != null) {
                inventory.setItem(slot, item);
            }
        }

        // 最后一格: 铁桶/岩浆桶 切换购买模式(可在 config.yml 的 shift-mode-button 关闭, 默认关闭)
        int mode = modeSlot(size);
        if (ShopConfig.showShiftModeButton && mode >= TAB_CONTENT_START) {
            inventory.setItem(mode, modeButton(player));
        }

        player.openInventory(inventory);
    }

    /** 分类在第一排的列号: 优先用配置的槽位(0~8), 否则按顺序. */
    private static int tabBarSlot(ShopCategory category) {
        int slot = category.getSlot();
        if (slot >= 0 && slot <= 8) {
            return slot;
        }
        int index = ShopConfig.CATEGORIES.indexOf(category);
        return index < 0 || index > 8 ? -1 : index;
    }

    /** 第二排玻璃板: 当前分类下为绿色(浅绿), 其它为灰色. */
    private static ItemStack glass(boolean green) {
        Material material = Material.matchMaterial(green ? "LIME_STAINED_GLASS_PANE" : "GRAY_STAINED_GLASS_PANE");
        if (material != null) {
            return new ItemStack(material);
        }
        return new ItemStack(Material.STAINED_GLASS_PANE, 1, (short) (green ? 5 : 7));
    }

    /* ------------------------------------------------------------------ */
    /* 商品图标                                                            */
    /* ------------------------------------------------------------------ */

    public static ItemStack buildContentItem(Player player, CategoryContent content) {
        ShopCache cache = ShopCache.get(player);
        ContentTier tier = content.currentTier(cache);
        if (tier == null) {
            return null;
        }
        ItemStack item = tier.getDisplay();
        if (item == null) {
            item = new ItemStack(Material.STONE);
        }
        item = Util.colorLeather(item.clone(), Util.teamColor(player));
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }

        boolean xp = Economy.xpMode(player);
        boolean plural = tier.getPrice() != 1;
        String currencyName = Economy.currencyName(player, tier.getCurrency(), plural);
        String color = xp ? "§b" : Economy.currencyColor(tier.getCurrency());
        String priceText = priceText(player, tier);
        boolean canAfford = canAfford(player, tier);
        String missing = missingText(player, tier);
        String tierText = Util.roman(tier.getValue());

        String status;
        if (content.isMaxed(cache)) {
            status = ShopConfig.lang("shop.item.maxed", "&a已购买最高等级");
        } else if (!canBuyWeight(content, cache)) {
            status = ShopConfig.lang("shop.message.weight", "&c请先购买前置商品");
        } else if (canAfford) {
            status = ShopConfig.lang("shop.status.can-buy", "&a可以购买");
        } else {
            status = Util.replace(ShopConfig.lang("shop.status.cant-afford", "&c缺少 {color}{missing} {currency}"),
                    "{color}", color, "{missing}", missing, "{currency}", currencyName);
        }

        // 名字来源: 商品 display-name -> 物品自身的 meta 名字(rel 商店的中文名) -> 材质名
        String name = content.getDisplayName();
        if ((name == null || name.isEmpty()) && meta.hasDisplayName()) {
            name = meta.getDisplayName();
        }
        if (name == null || name.isEmpty()) {
            name = Util.replace(ShopConfig.lang("shop.item.name", "&f{name}"),
                    "{name}", Util.chineseName(item.getType()));
        }
        meta.setDisplayName(Util.color(Util.replace(name,
                "{cost}", priceText,
                "{currency}", currencyName,
                "{color}", color,
                "{tier}", tierText)));

        List<String> lore = new ArrayList<>();
        List<String> configured = content.getDisplayLore();
        if (configured != null && !configured.isEmpty()) {
            lore.addAll(configured);
        } else {
            lore.addAll(ShopConfig.langList("shop.item.lore"));
        }
        List<String> out = new ArrayList<>();
        for (String line : lore) {
            if (line == null) {
                continue;
            }
            // 按用户要求不再做"可以购买/材料不足"的判断
            if (line.contains("{status}")) {
                continue;
            }
            String rendered = Util.color(Util.replace(line,
                    "{cost}", priceText,
                    "{currency}", currencyName,
                    "{color}", color,
                    "{tier}", tierText));
            if (!out.contains(rendered)) {
                out.add(rendered);
            }
        }
        if (out.isEmpty()) {
            out.add(Util.color("&7价格: " + priceText));
        }
        if (content.getTiers().size() > 1) {
            String tierLine = Util.color(Util.replace(ShopConfig.lang("shop.item.tier", "&7当前等级: &e{tier}"),
                    "{tier}", tierText));
            if (!out.contains(tierLine)) {
                out.add(tierLine);
            }
        }
        String clickLine = Util.color(ShopConfig.lang("shop.item.click", "&e左键点击 &7购买"));
        boolean hasClick = false;
        for (String line : out) {
            if (line.contains(clickLine) || line.contains("左键")) {
                hasClick = true;
                break;
            }
        }
        if (!hasClick) {
            out.add(clickLine);
        }
        meta.setLore(Util.color(out));
        item.setItemMeta(meta);
        return item;
    }

    private static String pretty(Material material) {
        String name = material.name().toLowerCase(java.util.Locale.ROOT).replace('_', ' ');
        return name;
    }

    /* ------------------------------------------------------------------ */
    /* 价格 (支持多货币与经验计价)                                          */
    /* ------------------------------------------------------------------ */

    public static String priceText(Player player, ContentTier tier) {
        if (Economy.xpMode(player)) {
            int total = Economy.xpCost(tier);
            return "§b" + total + " " + Economy.currencyName(player, "xp", total != 1);
        }
        StringBuilder builder = new StringBuilder();
        for (java.util.Map.Entry<String, Integer> entry : tier.getPrices().entrySet()) {
            if (builder.length() > 0) {
                builder.append(" §7+ ");
            }
            builder.append(Economy.currencyColor(entry.getKey())).append(entry.getValue()).append(' ')
                    .append(Economy.currencyName(player, entry.getKey(), entry.getValue() != 1));
        }
        if (builder.length() == 0) {
            return ShopConfig.lang("shop.item.free", "&a免费");
        }
        return builder.toString();
    }

    public static boolean canAfford(Player player, ContentTier tier) {
        return canAfford(player, tier, 1);
    }

    public static boolean canAfford(Player player, ContentTier tier, int times) {
        int count = Math.max(1, times);
        if (Economy.xpMode(player)) {
            return Economy.count(player, "xp") >= Economy.xpCost(tier) * count;
        }
        for (java.util.Map.Entry<String, Integer> entry : tier.getPrices().entrySet()) {
            if (Economy.count(player, entry.getKey()) < entry.getValue() * count) {
                return false;
            }
        }
        return true;
    }

    public static String missingText(Player player, ContentTier tier) {
        return missingText(player, tier, 1);
    }

    /** 最多能买几个(按最缺的那种材料算), 至少返回 0. */
    public static int maxAffordable(Player player, ContentTier tier) {
        if (tier.isFree()) {
            return 576;
        }
        int result = Integer.MAX_VALUE;
        if (Economy.xpMode(player)) {
            int cost = Math.max(1, Economy.xpCost(tier));
            result = Economy.count(player, "xp") / cost;
        } else {
            for (java.util.Map.Entry<String, Integer> entry : tier.getPrices().entrySet()) {
                int price = Math.max(1, entry.getValue());
                result = Math.min(result, Economy.count(player, entry.getKey()) / price);
            }
        }
        return result == Integer.MAX_VALUE ? 0 : Math.max(0, result);
    }

    public static String missingText(Player player, ContentTier tier, int times) {
        int count = Math.max(1, times);
        if (Economy.xpMode(player)) {
            int missing = Economy.xpCost(tier) * count - Economy.count(player, "xp");
            if (missing <= 0) {
                return "";
            }
            return "§b" + missing + " " + Economy.currencyName(player, "xp", missing != 1);
        }
        StringBuilder builder = new StringBuilder();
        for (java.util.Map.Entry<String, Integer> entry : tier.getPrices().entrySet()) {
            int missing = entry.getValue() * count - Economy.count(player, entry.getKey());
            if (missing <= 0) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append(" §7+ ");
            }
            builder.append(Economy.currencyColor(entry.getKey())).append(missing).append(' ')
                    .append(Economy.currencyName(player, entry.getKey(), missing != 1));
        }
        return builder.toString();
    }

    public static boolean pay(Player player, ContentTier tier) {
        return pay(player, tier, 1);
    }

    public static boolean pay(Player player, ContentTier tier, int times) {
        int count = Math.max(1, times);
        if (tier.isFree()) {
            return true;
        }
        if (Economy.xpMode(player)) {
            return Economy.take(player, "xp", Economy.xpCost(tier) * count);
        }
        for (java.util.Map.Entry<String, Integer> entry : tier.getPrices().entrySet()) {
            if (!Economy.take(player, entry.getKey(), entry.getValue() * count)) {
                return false;
            }
        }
        return true;
    }

    /* ------------------------------------------------------------------ */
    /* 点击 / 购买                                                         */
    /* ------------------------------------------------------------------ */

    public static void handleIndexClick(Player player, int slot) {
        handleIndexClick(player, slot, false);
    }

    public static void handleIndexClick(Player player, int slot, boolean shift) {
        CategoryContent quickBuy = ShopConfig.QUICK_BUY.get(slot);
        if (quickBuy != null) {
            if (buy(player, quickBuy, shift)) {
                openIndex(player);
            }
            return;
        }
        for (ShopCategory category : ShopConfig.CATEGORIES) {
            if (category.getSlot() == slot) {
                openCategory(player, category);
                return;
            }
        }
    }

    public static void handleCategoryClick(Player player, ShopCategory category, int slot) {
        handleCategoryClick(player, category, slot, false);
    }

    public static void handleCategoryClick(Player player, ShopCategory category, int slot, boolean shift) {
        if (slot == ShopConfig.backSlot) {
            openIndex(player);
            return;
        }
        CategoryContent content = category.contentAt(slot);
        if (content != null && buy(player, content, shift)) {
            openCategory(player, category);
        }
    }

    /** 标签页界面点击: 第一排切分类, 第二排玻璃板只拦截, 其余为购买区. */
    public static void handleTabbedClick(Player player, ShopCategory selected, int slot) {
        handleTabbedClick(player, selected, slot, false);
    }

    public static void handleTabbedClick(Player player, ShopCategory selected, int slot, boolean shift) {
        if (slot < 0) {
            return;
        }
        if (slot < 9) {
            for (ShopCategory category : ShopConfig.CATEGORIES) {
                if (tabBarSlot(category) == slot) {
                    Sounds.click(player);
                    openTabbed(player, category);
                    return;
                }
            }
            return;
        }
        if (slot < TAB_CONTENT_START) {
            return;
        }
        int size = Math.max(27, Math.min(54, ShopConfig.indexSize));
        if (ShopConfig.showShiftModeButton && slot == modeSlot(size)) {
            toggleStackMode(player);
            Sounds.toggle(player);
            openTabbed(player, selected);
            return;
        }
        if (selected == null) {
            return;
        }
        CategoryContent content = selected.contentAt(slot);
        if (content != null && buy(player, content, shift)) {
            openTabbed(player, selected);
        }
    }

    public static boolean buy(Player player, CategoryContent content) {
        return buy(player, content, false);
    }

    public static boolean buy(Player player, CategoryContent content, boolean shift) {
        ShopCache cache = ShopCache.get(player);
        if (content.isMaxed(cache)) {
            player.sendMessage(Util.color(ShopConfig.lang("shop.message.already-max", "&c已经拥有最高等级")));
            Sounds.insufficient(player);
            return false;
        }
        if (!canBuyWeight(content, cache)) {
            player.sendMessage(Util.color(ShopConfig.lang("shop.message.weight", "&c请先购买前置商品")));
            Sounds.insufficient(player);
            return false;
        }
        ContentTier tier = content.currentTier(cache);
        if (tier == null) {
            return false;
        }
        // Shift 点击: 和床战原版一致 —— 一直买到材料不够为止; 铁桶模式下最多买一组(64 个物品)
        int times = 1;
        if (shift && !content.isPermanent()) {
            int perPurchase = 1;
            for (BuyItem buyItem : tier.getBuyItems()) {
                perPurchase = Math.max(perPurchase, Math.max(1, buyItem.getAmount()));
            }
            int affordable = maxAffordable(player, tier);
            if (!ShopConfig.isRelMode()) {
                times = Math.max(1, tier.getDisplay().getType().getMaxStackSize() / perPurchase);
            } else if (isStackMode(player)) {
                // 一次给多个的商品(例如砂岩 x2): 买 32 次正好 64 个, 而不是买 64 次变 128 个
                times = Math.min(Math.max(1, 64 / perPurchase), affordable);
            } else {
                times = Math.min(576 / perPurchase, affordable);
            }
        }
        String currencyName = Economy.currencyName(player, tier.getCurrency(), tier.getPrice() != 1);
        String color = Economy.xpMode(player) ? "§b" : Economy.currencyColor(tier.getCurrency());
        if (!canAfford(player, tier, times)) {
            player.sendMessage(Util.color(Util.replace(ShopConfig.lang("shop.message.no-money", "&c材料不足"),
                    "{color}", color, "{missing}", missingText(player, tier, times), "{currency}", currencyName)));
            Sounds.insufficient(player);
            return false;
        }
        Map<BuyItem, ItemStack> replacements = new HashMap<>();
        if (Bukkit.getPluginManager().isPluginEnabled("SBedwarsItem")) {
            for (BuyItem buyItem : tier.getBuyItems()) {
                String id = ShopConfig.ITEM_REPLACEMENTS.get(buyItem.getMaterial().toUpperCase(java.util.Locale.ROOT));
                if (id == null) continue;
                ItemStack replacement = RelShopLoader.buildExternalItem(id, buyItem.getAmount() * times);
                if (replacement == null) {
                    player.sendMessage(Util.color(ShopConfig.lang("shop.message.item-unavailable", "&c该道具当前不可购买")));
                    return false;
                }
                replacements.put(buyItem, replacement);
            }
        }
        if (!pay(player, tier, times)) return false;

        for (BuyItem buyItem : tier.getBuyItems()) {
            ItemStack replacement = replacements.get(buyItem);
            if (replacement != null) {
                BuyItem.giveToInventory(player, replacement);
            } else {
                for (int i = 0; i < times; i++) {
                    buyItem.give(player, content.isPermanent());
                }
            }
        }
        for (String command : tier.getCommands()) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command.replace("{player}", player.getName()));
        }

        cache.setTier(content.getPath(), cache.getTier(content.getPath()) + 1);
        if (!cache.hasReachedWeight(content.getCategoryKey(), content.getWeight())) {
            cache.setWeight(content.getCategoryKey(), content.getWeight());
        }
        if (content.isPermanent()) {
            cache.addPermanent(content.getPath());
        }

        String displayName = content.getDisplayName();
        if (displayName == null || displayName.isEmpty()) {
            displayName = Util.itemName(tier.getDisplay());
        }
        if (ShopConfig.messageEnabled("buy")) {
            player.sendMessage(Util.color(Util.replace(ShopConfig.lang("shop.message.bought", "&a成功购买 &f{item}"),
                    "{item}", displayName == null || displayName.isEmpty() ? content.getKey() : displayName)));
        }
        Sounds.bought(player);
        return true;
    }

    private static boolean canBuyWeight(CategoryContent content, ShopCache cache) {
        for (CategoryContent other : ShopConfig.CONTENT_BY_PATH.values()) {
            if (other.getCategoryKey().equals(content.getCategoryKey()) && other.getWeight() < content.getWeight()
                    && !cache.hasReachedWeight(content.getCategoryKey(), other.getWeight())) {
                return false;
            }
        }
        return true;
    }

    /* ------------------------------------------------------------------ */
    /* 永久物品补发                                                        */
    /* ------------------------------------------------------------------ */

    public static void givePermanentItems(Player player) {
        if (!ensureInGame(player)) {
            return;
        }
        ShopCache cache = ShopCache.get(player);
        for (String path : new ArrayList<>(cache.getPermanents())) {
            CategoryContent content = ShopConfig.CONTENT_BY_PATH.get(path);
            if (content == null) {
                continue;
            }
            int bought = cache.getTier(path);
            if (bought <= 0 || content.getTiers().isEmpty()) {
                continue;
            }
            ContentTier tier = content.getTiers().get(Math.min(bought, content.getTiers().size()) - 1);
            for (BuyItem buyItem : tier.getBuyItems()) {
                buyItem.give(player, true);
            }
        }
    }

    public static boolean ensureInGame(Player player) {
        if (org.screamingsandals.bedwars.api.BedwarsAPI.getInstance().getGameOfPlayer(player) == null) {
            player.sendMessage(Util.color(ShopConfig.lang("shop.message.only-in-game", "&c你必须在游戏中才能打开商店")));
            return false;
        }
        return true;
    }

    public static void reloadCategory(Player player, ShopCategory category) {
        if (category != null) {
            openCategory(player, category);
        } else {
            openIndex(player);
        }
    }

    public static void info(String message) {
        Main.getInstance().getLogger().info(message);
    }
}
