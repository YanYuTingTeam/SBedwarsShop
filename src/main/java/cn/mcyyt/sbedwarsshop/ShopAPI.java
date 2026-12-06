package cn.mcyyt.sbedwarsshop;

import org.bukkit.entity.Player;

/**
 * 提供给其它插件 (含 SBedwarsAddon) 调用的稳定入口.
 */
public final class ShopAPI {

    private ShopAPI() {
    }

    /**
     * 打开商店主界面.
     *
     * @return true 表示成功打开 (玩家在游戏中且配置正常)
     */
    public static boolean open(Player player) {
        if (player == null || !player.isOnline()) {
            return false;
        }
        if (!ShopConfig.exists()) {
            return false;
        }
        if (org.screamingsandals.bedwars.api.BedwarsAPI.getInstance().getGameOfPlayer(player) == null) {
            return false;
        }
        cn.mcyyt.sbedwarsshop.shop.ShopGui.openIndex(player);
        return true;
    }

    public static boolean available() {
        return ShopConfig.exists();
    }
}
