package cn.mcyyt.sbedwarsshop.shop;

import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 商店主页上的一个分类 (方块/近战/护甲/工具/远程/药水/实用).
 */
public class ShopCategory {

    private final String key;
    private final int slot;
    private final ItemStack icon;
    private final String name;
    private final List<String> lore;
    private final List<CategoryContent> contents = new ArrayList<>();
    private final Map<Integer, CategoryContent> contentBySlot = new LinkedHashMap<>();

    public ShopCategory(String key, int slot, ItemStack icon, String name, List<String> lore) {
        this.key = key;
        this.slot = slot;
        this.icon = icon;
        this.name = name;
        this.lore = lore;
    }

    public String getKey() {
        return key;
    }

    public int getSlot() {
        return slot;
    }

    public ItemStack getIcon() {
        return icon == null ? null : icon.clone();
    }

    public String getName() {
        return name;
    }

    public List<String> getLore() {
        return lore;
    }

    public List<CategoryContent> getContents() {
        return contents;
    }

    public void addContent(CategoryContent content) {
        contents.add(content);
        if (!contentBySlot.containsKey(content.getSlot())) {
            contentBySlot.put(content.getSlot(), content);
        }
    }

    public CategoryContent contentAt(int slot) {
        return contentBySlot.get(slot);
    }
}
