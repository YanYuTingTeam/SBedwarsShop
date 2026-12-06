package cn.mcyyt.sbedwarsshop.shop;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

/**
 * 用于识别本插件打开的界面.
 */
public class ShopHolder implements InventoryHolder {

    private final String type;
    private final ShopCategory category;
    private Inventory inventory;

    public ShopHolder(String type, ShopCategory category) {
        this.type = type;
        this.category = category;
    }

    public String getType() {
        return type;
    }

    public ShopCategory getCategory() {
        return category;
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
