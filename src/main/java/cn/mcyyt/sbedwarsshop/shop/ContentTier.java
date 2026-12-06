package cn.mcyyt.sbedwarsshop.shop;

import cn.mcyyt.sbedwarsshop.util.Util;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 一个商品档位: 价格 (可以同时要多种货币) + 预览物品 + 实际给的东西.
 */
public class ContentTier {

    private final int value;
    private final Map<String, Integer> prices = new LinkedHashMap<>();
    private final ItemStack display;
    private final List<BuyItem> buyItems = new ArrayList<>();
    private final List<String> commands = new ArrayList<>();

    public ContentTier(int value, ItemStack display) {
        this.value = value;
        this.display = display;
    }

    /**
     * 1058 模式的单货币构造.
     */
    public ContentTier(int value, int price, String currency, ItemStack display) {
        this(value, display);
        addPrice(currency, price);
    }

    public int getValue() {
        return value;
    }

    public void addPrice(String currency, int amount) {
        if (amount <= 0) {
            return;
        }
        String key = currency == null || currency.isEmpty() ? "iron" : currency.toLowerCase();
        prices.merge(key, amount, Integer::sum);
    }

    public Map<String, Integer> getPrices() {
        return prices;
    }

    /** 第一种货币的数量 (兼容旧代码). */
    public int getPrice() {
        for (Integer amount : prices.values()) {
            return amount;
        }
        return 0;
    }

    /** 第一种货币. */
    public String getCurrency() {
        for (String currency : prices.keySet()) {
            return currency;
        }
        return "iron";
    }

    /** 所有货币数量之和, 经验计价时使用. */
    public int getTotalPrice() {
        int total = 0;
        for (Integer amount : prices.values()) {
            total += amount;
        }
        return total;
    }

    public boolean isFree() {
        return prices.isEmpty();
    }

    public ItemStack getDisplay() {
        return display == null ? null : display.clone();
    }

    public List<BuyItem> getBuyItems() {
        return buyItems;
    }

    public List<String> getCommands() {
        return commands;
    }

    public void addCommand(String command) {
        if (command != null && !command.isEmpty()) {
            commands.add(Util.color(command));
        }
    }
}
