package cn.mcyyt.sbedwarsshop.shop;

import cn.mcyyt.sbedwarsshop.util.Util;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Locale;

/**
 * 买到之后真正发放的物品 (可能带附魔 / 药水效果 / 自动穿戴).
 */
public class BuyItem {

    private final String material;
    private final int amount;
    private final int data;
    private final String enchants;
    private final String potion;
    private final boolean autoEquip;
    /** BedwarsRel 模式: 直接给一个反序列化好的物品(带 meta). */
    private final ItemStack preset;

    public BuyItem(String material, int amount, int data, String enchants, String potion, boolean autoEquip) {
        this.material = material;
        this.amount = Math.max(1, amount);
        this.data = data;
        this.enchants = enchants;
        this.potion = potion;
        this.autoEquip = autoEquip;
        this.preset = null;
    }

    public BuyItem(ItemStack preset, boolean autoEquip) {
        this.preset = preset == null ? null : preset.clone();
        this.material = preset == null ? "STONE" : preset.getType().name();
        this.amount = preset == null ? 1 : Math.max(1, preset.getAmount());
        this.data = 0;
        this.enchants = "";
        this.potion = "";
        this.autoEquip = autoEquip;
    }

    public boolean isAutoEquip() {
        return autoEquip;
    }

    public int getAmount() {
        return amount;
    }

    public String getMaterial() {
        return material;
    }

    public ItemStack build(boolean unbreakable) {
        if (preset != null) {
            ItemStack clone = preset.clone();
            if (unbreakable) {
                ItemMeta meta = clone.getItemMeta();
                if (meta != null) {
                    meta.setUnbreakable(true);
                    clone.setItemMeta(meta);
                }
            }
            return clone;
        }
        ItemStack item = Util.item(material, amount, data, false);
        if (enchants != null && !enchants.isEmpty()) {
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                for (String part : enchants.split(",")) {
                    String[] bits = part.trim().split(" ");
                    if (bits.length == 0 || bits[0].isEmpty()) {
                        continue;
                    }
                    Enchantment enchantment = Enchantment.getByName(bits[0].toUpperCase(Locale.ROOT));
                    if (enchantment == null) {
                        continue;
                    }
                    int level = 1;
                    if (bits.length > 1) {
                        try {
                            level = Integer.parseInt(bits[1]);
                        } catch (NumberFormatException ignored) {
                            level = 1;
                        }
                    }
                    meta.addEnchant(enchantment, level, true);
                }
                item.setItemMeta(meta);
            }
        }
        if (potion != null && !potion.isEmpty() && item.getType() == Material.POTION) {
            ItemMeta meta = item.getItemMeta();
            if (meta instanceof org.bukkit.inventory.meta.PotionMeta) {
                org.bukkit.inventory.meta.PotionMeta potionMeta = (org.bukkit.inventory.meta.PotionMeta) meta;
                for (String part : potion.split(",")) {
                    String[] bits = part.trim().split(" ");
                    if (bits.length == 0) {
                        continue;
                    }
                    PotionEffectType type = PotionEffectType.getByName(bits[0].toUpperCase(Locale.ROOT));
                    if (type == null) {
                        continue;
                    }
                    int seconds = 30, amplifier = 0;
                    if (bits.length >= 3) {
                        try {
                            seconds = Integer.parseInt(bits[1]);
                            amplifier = Integer.parseInt(bits[2]);
                        } catch (NumberFormatException ignored) {
                            // keep default
                        }
                    }
                    potionMeta.addCustomEffect(new PotionEffect(type, seconds * 20, amplifier), true);
                }
                item.setItemMeta(potionMeta);
            }
        }
        if (unbreakable) {
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setUnbreakable(true);
                item.setItemMeta(meta);
            }
        }
        return item;
    }

    public void give(Player player, boolean unbreakable) {
        ItemStack item = build(unbreakable);
        // 皮革护甲染成队伍颜色
        Util.colorLeather(item, Util.teamColor(player));
        if (autoEquip) {
            equip(player, item);
        } else {
            giveToInventory(player, item);
        }
        player.updateInventory();
    }

    private void equip(Player player, ItemStack item) {
        String type = item.getType().name();
        if (type.endsWith("_HELMET")) {
            player.getInventory().setHelmet(item);
        } else if (type.endsWith("_CHESTPLATE") || type.equals("ELYTRA")) {
            player.getInventory().setChestplate(item);
        } else if (type.endsWith("_LEGGINGS")) {
            player.getInventory().setLeggings(item);
        } else if (type.endsWith("_BOOTS")) {
            player.getInventory().setBoots(item);
        } else {
            giveToInventory(player, item);
        }
    }

    static void giveToInventory(Player player, ItemStack item) {
        for (ItemStack overflow : player.getInventory().addItem(item).values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), overflow);
        }
    }
}
