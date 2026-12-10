package cn.mcyyt.sbedwarsshop;

import org.bukkit.entity.Player;
import org.screamingsandals.bedwars.api.BedwarsAPI;
import org.screamingsandals.bedwars.api.game.Game;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 玩家购买状态: 已买到第几档、分类权重、永久物品列表 (死亡后自动补发).
 */
public class ShopCache {

    private static final Map<UUID, ShopCache> CACHE = new ConcurrentHashMap<>();
    private String gameName;

    private final Map<String, Integer> tiers = new ConcurrentHashMap<>();
    private final Map<String, Integer> weights = new ConcurrentHashMap<>();
    private final List<String> permanents = new ArrayList<>();

    public static ShopCache get(Player player) {
        Game game = BedwarsAPI.getInstance().getGameOfPlayer(player);
        String gameName = game == null ? null : game.getName();
        return CACHE.compute(player.getUniqueId(), (uuid, current) -> {
            if (current != null && Objects.equals(current.gameName, gameName)) return current;
            ShopCache cache = new ShopCache();
            cache.gameName = gameName;
            return cache;
        });
    }

    public static ShopCache getIfPresent(UUID uuid) {
        return CACHE.get(uuid);
    }

    public static void remove(UUID uuid) {
        CACHE.remove(uuid);
    }

    public static void clearAll() {
        CACHE.clear();
    }

    public static void clearGame(Game game) {
        CACHE.values().removeIf(cache -> game.getName().equals(cache.gameName));
    }

    public int getTier(String path) {
        Integer value = tiers.get(path);
        return value == null ? 0 : value;
    }

    public void setTier(String path, int tier) {
        tiers.put(path, tier);
    }

    public int getWeight(String categoryKey) {
        Integer value = weights.get(categoryKey);
        return value == null ? 0 : value;
    }

    public void setWeight(String categoryKey, int weight) {
        weights.put(categoryKey, weight);
    }

    public boolean hasReachedWeight(String categoryKey, int weight) {
        Integer reached = weights.get(categoryKey);
        return reached != null && reached >= weight;
    }

    public List<String> getPermanents() {
        return permanents;
    }

    public void addPermanent(String path) {
        if (!permanents.contains(path)) {
            permanents.add(path);
        }
    }

    public void reset() {
        tiers.clear();
        weights.clear();
        permanents.clear();
    }
}
