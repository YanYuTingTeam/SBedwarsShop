package cn.mcyyt.sbedwarsshop;

import cn.mcyyt.sbedwarsshop.listener.ShopListener;
import cn.mcyyt.sbedwarsshop.npc.ShopNpcManager;
import cn.mcyyt.sbedwarsshop.util.Util;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * SBedwarsShop - BedWars1058 style shop for ScreamingBedwars.
 *
 * @author NanChi765
 */
public class Main extends JavaPlugin {

    private static Main instance;
    private ShopConfig shopConfig;

    public static Main getInstance() {
        return instance;
    }

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();
        // 老版本的 shop.yml 在最外层, 迁移到 1058/ 里, 避免用户改过的内容丢失
        java.io.File legacy = new java.io.File(getDataFolder(), "shop.yml");
        java.io.File migrated = new java.io.File(getDataFolder(), "1058/shop.yml");
        if (legacy.exists() && !migrated.exists()) {
            migrated.getParentFile().mkdirs();
            try {
                java.nio.file.Files.copy(legacy.toPath(), migrated.toPath());
                getLogger().info("已把旧的 shop.yml 迁移到 1058/shop.yml");
            } catch (java.io.IOException e) {
                getLogger().warning("迁移 shop.yml 失败: " + e);
            }
        }
        // 两套商店配置各放在独立文件夹里, 切换 shop-mode 时互不覆盖
        for (String path : new String[]{"1058/shop.yml", "rel/shop.yml", "language.yml", "special.yml"}) {
            if (!new java.io.File(getDataFolder(), path).exists()) {
                saveResource(path, false);
            }
        }

        this.shopConfig = new ShopConfig(this);
        try {
            this.shopConfig.load();
        } catch (Throwable t) {
            getLogger().severe("商店配置加载失败: " + t);
            t.printStackTrace();
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        getServer().getPluginManager().registerEvents(new ShopListener(), this);

        // 周期把商店村民改成固定/无敌 (地图里由 ScreamingBedwars 生成的村民)
        getServer().getScheduler().runTaskTimer(this, ShopNpcManager::tick, 40L, 40L);

        // SBedwarsItem 可能比本插件晚启用, 启动后再补一次特殊道具商店
        getServer().getScheduler().runTaskLater(this, new Runnable() {
            @Override
            public void run() {
                ShopConfig.tryLoadSpecial(Main.this, getDataFolder());
            }
        }, 40L);

        getLogger().info("SBedwarsShop v" + getDescription().getVersion() + " 已加载 | 作者: NanChi765 (原作者: Andrei1058 / BedwarsRel)");
        String bw = getServer().getPluginManager().getPlugin("BedWars") == null ? "未找到" : "已找到";
        getLogger().info("ScreamingBedwars: " + bw);
        if (getServer().getPluginManager().getPlugin("SBedwarsXP") != null) {
            getLogger().info("已检测到 SBedwarsXP, 开启经验模式下价格将使用经验结算");
        }
    }

    @Override
    public void onDisable() {
        ShopNpcManager.clear();
        getLogger().info("SBedwarsShop 已卸载");
    }

    public ShopConfig getShopConfig() {
        return shopConfig;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0 || !args[0].equalsIgnoreCase("reload")) {
            sender.sendMessage(Util.color(ShopConfig.lang("command.usage", "&e/sbwshop reload")));
            return true;
        }
        if (!sender.hasPermission("sbedwarsshop.reload")) {
            sender.sendMessage(Util.color(ShopConfig.lang("command.no-permission", "&c没有权限")));
            return true;
        }
        try {
            reloadConfig();
            ShopNpcManager.clear();
            ShopConfig.specialLoaded = false;
            shopConfig.load();
            ShopConfig.tryLoadSpecial(this, getDataFolder());
            ShopNpcManager.tick();
            sender.sendMessage(Util.color(ShopConfig.lang("command.reloaded", "&a配置已重新加载")));
        } catch (Throwable t) {
            sender.sendMessage(Util.color("&c重新加载失败: " + t));
        }
        return true;
    }

    public static void message(Player player, String key) {
        String msg = ShopConfig.lang(key, "");
        if (msg != null && !msg.isEmpty()) {
            player.sendMessage(Util.color(msg));
        }
    }
}
