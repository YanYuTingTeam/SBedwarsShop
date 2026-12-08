package cn.mcyyt.sbedwarsshop.npc;

import cn.mcyyt.sbedwarsshop.ShopConfig;
import cn.mcyyt.sbedwarsshop.util.Util;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.screamingsandals.bedwars.api.BedwarsAPI;
import org.screamingsandals.bedwars.api.game.Game;
import org.screamingsandals.bedwars.api.game.GameStatus;
import org.screamingsandals.bedwars.api.game.GameStore;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 商店村民管理: 按 npc.yml 的"地图 + 编号"配置固定 / 无敌 / 倒立 / 自定义名字.
 *
 * 倒立用的是原版彩蛋: 把村民自定义名字设成 Dinnerbone 并隐藏名字,
 * 同时在村民头顶生成一个无碰撞箱(Marker)的隐形盔甲架来显示「商店」或自定义名字,
 * 实现「倒立 + 头顶显示商店」两全其美.
 */
public final class ShopNpcManager {

    private static final double LABEL_Y_OFFSET = 2.05D;
    private static final String DEFAULT_SHOP_LABEL = "&e商店";
    private static final String HIDE_TAG_TEAM = "sbw_hide_npc";

    /** 已经应用过的状态, 避免每 2 秒重复设置导致名字闪烁. */
    private static final Map<UUID, String> APPLIED = new HashMap<>();
    /** 倒立村民头顶对应的隐形盔甲架(展示名字用). */
    private static final Map<UUID, ArmorStand> LABELS = new HashMap<>();
    /** 需要彻底隐藏本体名牌(Dinnerbone)的倒立村民 UUID. */
    private static final Set<UUID> HIDDEN_NAMETAG_NPCS = new HashSet<>();

    private ShopNpcManager() {
    }

    public static void tick() {
        if (!Bukkit.getPluginManager().isPluginEnabled("BedWars")) {
            return;
        }
        Set<UUID> activeVillagers = new HashSet<>();
        try {
            for (Game game : BedwarsAPI.getInstance().getGames()) {
                if (game == null || game.getStatus() != GameStatus.RUNNING) {
                    continue;
                }
                int index = 0;
                for (GameStore store : game.getGameStores()) {
                    index++;
                    Entity entity = store.getEntity();
                    if (entity instanceof Villager && !entity.isDead()) {
                        activeVillagers.add(entity.getUniqueId());
                        apply((Villager) entity, store, game.getName(), index);
                    }
                }
            }
        } catch (Throwable ignored) {
            // API 版本差异时静默跳过
        }

        // 清理已结束对局或已消失村民对应的头顶盔甲架
        Iterator<Map.Entry<UUID, ArmorStand>> it = LABELS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, ArmorStand> entry = it.next();
            if (!activeVillagers.contains(entry.getKey())) {
                ArmorStand stand = entry.getValue();
                if (stand != null && stand.isValid()) {
                    stand.remove();
                }
                APPLIED.remove(entry.getKey());
                HIDDEN_NAMETAG_NPCS.remove(entry.getKey());
                it.remove();
            }
        }
        HIDDEN_NAMETAG_NPCS.retainAll(activeVillagers);

        // 同步到所有在线玩家的记分板队伍(NAME_TAG_VISIBILITY=NEVER), 确保准星对准倒立村民时也不显示 Dinnerbone
        if (!HIDDEN_NAMETAG_NPCS.isEmpty()) {
            syncHiddenNameTags();
        }
    }

    private static void syncHiddenNameTags() {
        Set<Scoreboard> boards = new HashSet<>();
        if (Bukkit.getScoreboardManager() != null) {
            boards.add(Bukkit.getScoreboardManager().getMainScoreboard());
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            Scoreboard sb = player.getScoreboard();
            if (sb != null) {
                boards.add(sb);
            }
        }
        for (Scoreboard board : boards) {
            try {
                Team team = board.getTeam(HIDE_TAG_TEAM);
                if (team == null) {
                    team = board.registerNewTeam(HIDE_TAG_TEAM);
                }
                team.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.NEVER);
                for (UUID uuid : HIDDEN_NAMETAG_NPCS) {
                    String entry = uuid.toString();
                    if (!team.hasEntry(entry)) {
                        team.addEntry(entry);
                    }
                }
            } catch (Throwable ignored) {
            }
        }
    }

    private static void apply(Villager villager, GameStore store, String mapName, int npcIndex) {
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
        String label = resolveLabel(customName, store);

        villager.setAI(!stationary);
        villager.setInvulnerable(invulnerable);
        villager.setCollidable(false);
        villager.setSilent(true);

        UUID uuid = villager.getUniqueId();
        String state = stationary + "|" + invulnerable + "|" + upsideDown + "|" + label;
        boolean stateChanged = !state.equals(APPLIED.get(uuid));
        if (stateChanged) {
            APPLIED.put(uuid, state);
            if (upsideDown) {
                // Dinnerbone 原版彩蛋让村民倒立, 隐藏 Dinnerbone 字样
                villager.setCustomName("Dinnerbone");
                villager.setCustomNameVisible(false);
            } else {
                removeLabel(uuid);
                if (label != null && !label.isEmpty()) {
                    villager.setCustomName(Util.color(label));
                    villager.setCustomNameVisible(true);
                } else {
                    villager.setCustomName(null);
                    villager.setCustomNameVisible(false);
                }
            }
        }

        // 倒立时用头顶隐形 Marker 盔甲架显示「商店」/自定义名(无碰撞箱, 不挡右键), 并加入隐藏名牌队伍
        if (upsideDown) {
            HIDDEN_NAMETAG_NPCS.add(uuid);
            if (label != null && !label.isEmpty()) {
                ensureLabel(villager, Util.color(label));
            } else {
                removeLabel(uuid);
            }
        } else {
            HIDDEN_NAMETAG_NPCS.remove(uuid);
        }
    }

    private static String resolveLabel(String customName, GameStore store) {
        if (customName != null && !customName.trim().isEmpty()) {
            String trimmed = customName.trim();
            if ("none".equalsIgnoreCase(trimmed) || "-".equals(trimmed)) {
                return "";
            }
            return trimmed;
        }
        try {
            String storeName = store.getShopCustomName();
            if (storeName != null && !storeName.trim().isEmpty()
                    && !"Dinnerbone".equalsIgnoreCase(storeName.trim())
                    && !"Grumm".equalsIgnoreCase(storeName.trim())) {
                return storeName.trim();
            }
        } catch (Throwable ignored) {
        }
        return DEFAULT_SHOP_LABEL;
    }

    private static void ensureLabel(Villager villager, String coloredName) {
        UUID uuid = villager.getUniqueId();
        Location targetLoc = villager.getLocation().clone().add(0.0D, LABEL_Y_OFFSET, 0.0D);
        ArmorStand stand = LABELS.get(uuid);
        if (stand == null || !stand.isValid() || stand.getWorld() != targetLoc.getWorld()) {
            if (stand != null && stand.isValid()) {
                stand.remove();
            }
            stand = targetLoc.getWorld().spawn(targetLoc, ArmorStand.class);
            stand.setVisible(false);
            stand.setGravity(false);
            stand.setSmall(true);
            stand.setMarker(true);
            stand.setInvulnerable(true);
            stand.setBasePlate(false);
            stand.setArms(false);
            stand.setCanPickupItems(false);
            stand.setRemoveWhenFarAway(false);
            stand.setCustomName(coloredName);
            stand.setCustomNameVisible(true);
            LABELS.put(uuid, stand);
        } else {
            if (!coloredName.equals(stand.getCustomName())) {
                stand.setCustomName(coloredName);
            }
            if (!stand.isCustomNameVisible()) {
                stand.setCustomNameVisible(true);
            }
            if (stand.getLocation().distanceSquared(targetLoc) > 0.04D) {
                stand.teleport(targetLoc);
            }
        }
    }

    private static void removeLabel(UUID uuid) {
        ArmorStand stand = LABELS.remove(uuid);
        if (stand != null && stand.isValid()) {
            stand.remove();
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
        for (ArmorStand stand : LABELS.values()) {
            if (stand != null && stand.isValid()) {
                stand.remove();
            }
        }
        LABELS.clear();
        APPLIED.clear();
        HIDDEN_NAMETAG_NPCS.clear();
    }
}
