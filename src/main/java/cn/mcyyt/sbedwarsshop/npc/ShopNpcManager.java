package cn.mcyyt.sbedwarsshop.npc;

import cn.mcyyt.sbedwarsshop.ShopConfig;
import cn.mcyyt.sbedwarsshop.util.Util;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Villager;
import org.screamingsandals.bedwars.api.BedwarsAPI;
import org.screamingsandals.bedwars.api.game.Game;
import org.screamingsandals.bedwars.api.game.GameStatus;
import org.screamingsandals.bedwars.api.game.GameStore;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 商店村民管理: 按 npc.yml 的"地图 + 编号"配置固定 / 无敌 / 倒立 / 自定义名字.
 *
 * 我们不自己生成村民, 而是接管 ScreamingBedwars 地图里已配置的商店 NPC,
 * 这样商店位置完全由 `/bw` 地图设置决定, 不会出现两个村民.
 *
 * 倒立用的是原版彩蛋: 把自定义名字设成 Dinnerbone / Grumm, 生物模型会上下颠倒.
 */
public final class ShopNpcManager {

    /** 已经应用过的状态, 避免每 2 秒重复设置导致名字闪烁. */
    private static final Map<UUID, String> APPLIED = new HashMap<>();

    private ShopNpcManager() {
    }

    public static void tick() {
        if (!Bukkit.getPluginManager().isPluginEnabled("BedWars")) {
            return;
        }
        try {
            for (Game game : BedwarsAPI.getInstance().getGames()) {
                if (game == null || game.getStatus() != GameStatus.RUNNING) {
                    continue;
                }
                int index = 0;
                for (GameStore store : game.getGameStores()) {
                    index++;
                    Entity entity = store.getEntity();
                    if (entity instanceof Villager) {
                        apply((Villager) entity, game.getName(), index);
                    }
                }
            }
        } catch (Throwable ignored) {
            // API 版本差异时静默跳过
        }
    }

    private static void apply(Villager villager, String mapName, int npcIndex) {
        if (villager.isDead()) {
            return;
        }
        boolean stationary = NpcConfig.option(mapName, npcIndex, "stationary",
                ShopConfig.npcOption(mapName, "stationary", true));
        boolean invulnerable = NpcConfig.option(mapName, npcIndex, "invulnerable",
                ShopConfig.npcOption(mapName, "invulnerable", true));
        boolean upsideDown = NpcConfig.option(mapName, npcIndex, "upside-down",
                ShopConfig.npcReverse);
        String customName = NpcConfig.text(mapName, npcIndex, "custom-name");

        villager.setAI(!stationary);
        villager.setInvulnerable(invulnerable);
        villager.setCollidable(false);
        villager.setSilent(true);

        String state = stationary + "|" + invulnerable + "|" + upsideDown + "|" + customName;
        if (state.equals(APPLIED.get(villager.getUniqueId()))) {
            return;
        }
        APPLIED.put(villager.getUniqueId(), state);

        if (upsideDown) {
            // Dinnerbone / Grumm: 原版彩蛋, 生物会倒过来渲染
            villager.setCustomName("Dinnerbone");
            villager.setCustomNameVisible(false);
        } else if (customName != null && !customName.isEmpty()) {
            villager.setCustomName(Util.color(customName));
            villager.setCustomNameVisible(true);
        } else {
            villager.setCustomName(null);
            villager.setCustomNameVisible(false);
        }
    }

    /**
     * 判断实体是否是某个运行中地图的商店村民.
     */
    public static boolean isShopNpc(Entity entity) {
        if (!(entity instanceof LivingEntity) || !Bukkit.getPluginManager().isPluginEnabled("BedWars")) {
            return false;
        }
        try {
            for (Game game : BedwarsAPI.getInstance().getGames()) {
                if (game == null || game.getStatus() != GameStatus.RUNNING) {
                    continue;
                }
                for (GameStore store : game.getGameStores()) {
                    Entity storeEntity = store.getEntity();
                    if (storeEntity != null && storeEntity.getUniqueId().equals(entity.getUniqueId())) {
                        return true;
                    }
                }
            }
        } catch (Throwable ignored) {
            return false;
        }
        return false;
    }

    public static void clear() {
        APPLIED.clear();
    }
}
