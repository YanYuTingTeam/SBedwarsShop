package cn.mcyyt.sbedwarsshop.shop;

import cn.mcyyt.sbedwarsshop.ShopCache;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * 一个商品 (同一个商品可以有多个价格档位, 例如镐子 I-IV).
 */
public class CategoryContent {

    private final String key;
    private final String categoryKey;
    private final int slot;
    private final boolean permanent;
    private final int weight;
    private final String displayName;
    private final List<String> displayLore;
    private final List<ContentTier> tiers = new ArrayList<>();

    public CategoryContent(String categoryKey, String key, int slot, boolean permanent, int weight,
                           String displayName, List<String> displayLore) {
        this.categoryKey = categoryKey;
        this.key = key;
        this.slot = slot;
        this.permanent = permanent;
        this.weight = weight;
        this.displayName = displayName;
        this.displayLore = displayLore;
    }

    /** 唯一标识, 例如 blocks-category.wool */
    public String getPath() {
        return categoryKey + "." + key;
    }

    public String getKey() {
        return key;
    }

    public String getCategoryKey() {
        return categoryKey;
    }

    public int getSlot() {
        return slot;
    }

    public boolean isPermanent() {
        return permanent;
    }

    public int getWeight() {
        return weight;
    }

    public String getDisplayName() {
        return displayName;
    }

    public List<String> getDisplayLore() {
        return displayLore;
    }

    public List<ContentTier> getTiers() {
        return tiers;
    }

    /**
     * 玩家当前应该看到/购买的档位.
     */
    public ContentTier currentTier(ShopCache cache) {
        int bought = cache.getTier(getPath());
        int index = Math.min(bought, tiers.size() - 1);
        return tiers.isEmpty() ? null : tiers.get(Math.max(0, index));
    }

    public boolean isMaxed(ShopCache cache) {
        return permanent && cache.getTier(getPath()) >= tiers.size();
    }

    public ItemStack preview() {
        ContentTier tier = tiers.isEmpty() ? null : tiers.get(0);
        return tier == null ? null : tier.getDisplay();
    }
}
