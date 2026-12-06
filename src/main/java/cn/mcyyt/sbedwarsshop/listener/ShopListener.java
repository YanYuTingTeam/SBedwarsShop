package cn.mcyyt.sbedwarsshop.listener;

import cn.mcyyt.sbedwarsshop.ShopCache;
import cn.mcyyt.sbedwarsshop.ShopConfig;
import cn.mcyyt.sbedwarsshop.npc.ShopNpcManager;
import cn.mcyyt.sbedwarsshop.shop.ShopGui;
import cn.mcyyt.sbedwarsshop.shop.ShopHolder;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.InventoryHolder;
import org.screamingsandals.bedwars.api.events.BedwarsGameEndEvent;
import org.screamingsandals.bedwars.api.events.BedwarsOpenShopEvent;

/**
 * 商店界面的点击 / 村民右键 / 死亡补发等.
 */
public class ShopListener implements Listener {

    /* ------------------------------------------------------------------ */
    /* 界面点击                                                            */
    /* ------------------------------------------------------------------ */

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        if (!(holder instanceof ShopHolder)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Player player = (Player) event.getWhoClicked();
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= event.getInventory().getSize()) {
            return;
        }
        ShopHolder shopHolder = (ShopHolder) holder;
        boolean shift = event.isShiftClick();
        if (shopHolder.getType().equals(ShopGui.TYPE_INDEX)) {
            ShopGui.handleIndexClick(player, slot, shift);
        } else if (shopHolder.getType().equals(ShopGui.TYPE_CATEGORY)) {
            ShopGui.handleCategoryClick(player, shopHolder.getCategory(), slot, shift);
        } else if (shopHolder.getType().equals(ShopGui.TYPE_TABBED)) {
            ShopGui.handleTabbedClick(player, shopHolder.getCategory(), slot, shift);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof ShopHolder) {
            event.setCancelled(true);
        }
    }

    /* ------------------------------------------------------------------ */
    /* 村民交互 / 伤害                                                     */
    /* ------------------------------------------------------------------ */

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        if (!ShopConfig.overrideBedwarsShop) {
            return;
        }
        if (event.getRightClicked() == null || !ShopNpcManager.isShopNpc(event.getRightClicked())) {
            return;
        }
        event.setCancelled(true);
        if (alreadyOpen(event.getPlayer())) {
            return;
        }
        ShopGui.openIndex(event.getPlayer());
    }

    private static boolean alreadyOpen(Player player) {
        try {
            return player.getOpenInventory().getTopInventory().getHolder() instanceof ShopHolder;
        } catch (Throwable t) {
            return false;
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onEntityDamage(EntityDamageEvent event) {
        if (event.getEntity() != null && ShopNpcManager.isShopNpc(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        if (event.getEntity() != null && ShopNpcManager.isShopNpc(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    /* ------------------------------------------------------------------ */
    /* ScreamingBedwars 商店事件                                           */
    /* ------------------------------------------------------------------ */

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onOpenShop(BedwarsOpenShopEvent event) {
        if (!ShopConfig.overrideBedwarsShop) {
            return;
        }
        if (!(event.getPlayer() instanceof Player)) {
            return;
        }
        Player player = (Player) event.getPlayer();
        event.setCancelled(true);
        if (alreadyOpen(player)) {
            return;
        }
        ShopGui.openIndex(player);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onGameEnd(BedwarsGameEndEvent event) {
        ShopCache.clearAll();
        ShopNpcManager.clear();
    }

    /* ------------------------------------------------------------------ */
    /* 复活 / 退出                                                         */
    /* ------------------------------------------------------------------ */

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent event) {
        final Player player = event.getPlayer();
        Bukkit.getScheduler().runTask(cn.mcyyt.sbedwarsshop.Main.getInstance(),
                () -> ShopGui.givePermanentItems(player));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        ShopCache.remove(event.getPlayer().getUniqueId());
        ShopGui.resetMode(event.getPlayer());
    }
}
