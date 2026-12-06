package cn.mcyyt.sbedwarsshop.util;

import cn.mcyyt.sbedwarsshop.ShopConfig;
import org.bukkit.entity.Player;

/**
 * 商店音效.
 *
 * <p>两种风格各用原版音效, 不做统一:</p>
 * <ul>
 *     <li>BedwarsRel 模式: 点击/翻页 {@code UI_BUTTON_CLICK}(原版 CLICK), 购买成功
 *         {@code ENTITY_ITEM_PICKUP}(原版 ITEM_PICKUP), 余额不足原版没有音效, 这里也保持安静.</li>
 *     <li>BedWars1058 模式: 购买成功 {@code ENTITY_VILLAGER_YES}, 余额不足/不能购买
 *         {@code ENTITY_VILLAGER_NO}, 点击原版没有音效, 这里也保持安静.</li>
 * </ul>
 */
public final class Sounds {

    private Sounds() {
    }

    /** 点击分类 / 翻页. */
    public static void click(Player player) {
        if (ShopConfig.isRelMode()) {
            Util.play(player, "UI_BUTTON_CLICK", "CLICK");
        }
    }

    /** 购买成功. */
    public static void bought(Player player) {
        if (ShopConfig.isRelMode()) {
            Util.play(player, "ENTITY_ITEM_PICKUP", "ITEM_PICKUP");
        } else {
            Util.play(player, "ENTITY_VILLAGER_YES", "VILLAGER_YES");
        }
    }

    /** 余额不足 / 前置未满足 / 已满级(两种模式都发声, 让玩家知道点到了). */
    public static void insufficient(Player player) {
        Util.play(player, "ENTITY_VILLAGER_NO", "VILLAGER_NO");
    }

    /** 是否一次买一组(shift 购买模式). */
    public static void toggle(Player player) {
        Util.play(player, "UI_BUTTON_CLICK", "CLICK");
    }
}
