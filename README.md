# SBedwarsShop

适用于 **ScreamingBedwars** 的商店插件（SBedwars 系列插件之一），同时内置两套商店风格：

- **BedWars1058 风格**（`1058/shop.yml`）：分类 / 多档升级 / 快速购买，商品用「第几排第几列」摆放。
- **BedwarsRel 风格**（`rel/shop.yml`）：BedwarsRel 1.3.6 新版 GUI 商店（不是村民交易界面）的分类 + offers 结构，商品同样用坐标摆放。

- 作者：**NanChi765**
- 描述：Shop Addon for ScreamingBedwars - Visit mc.mcyyt.cn for more info
- 适配：ScreamingBedwars（插件名 `BedWars`）0.2.x

## 功能

- 两套商店配置分别放在 `1058/` 与 `rel/` 两个文件夹，`config.yml` 的 `shop-mode` 决定加载哪一套，切换不会互相覆盖。
- 两套界面各自还原原版布局：rel 模式是「第一排分类 / 第二排玻璃高亮 / 第三~六排商品」的标签页，1058 模式是「主页分类 + 快速购买 / 分类页商品」。
- 分类界面用「第几排第几列」或直接写槽位来摆放商品，位置完全可自定义。
- 音效跟随原版：rel 模式点击 `UI_BUTTON_CLICK`、购买 `ENTITY_ITEM_PICKUP`；1058 模式购买 `ENTITY_VILLAGER_YES`、余额不足 `ENTITY_VILLAGER_NO`。
- 商店村民：固定不动、不可攻击、不可被推动，可选反向（旋转 180°）。
- 接管 ScreamingBedwars 自带的商店 NPC：右键任意 BedWars 商店直接打开本商店。
- **经验计价**：检测到 SBedwarsXP 且当前地图开启经验模式时，价格自动显示成经验并按经验扣费。
- 永久商品（护甲、工具等）死亡后自动补发。
- 支持余额不足提示、前置商品权重限制、购买命令。

## 目录结构

```
SBedwarsShop/
├── build.gradle / settings.gradle      Gradle 构建（Java 8，离线依赖放在 lib/）
├── lib/                               编译期依赖
│   ├── BedWars-API-0.2.42.2.jar
│   └── spigot-api-1.12.2.jar
└── src/main/
    ├── java/cn/mcyyt/sbedwarsshop/
    │   ├── Main.java                  插件入口 / 指令 / 旧配置迁移
    │   ├── ShopConfig.java            config.yml / language.yml / 模式选择 / 1058 解析
    │   ├── ShopCache.java             玩家购买存档（档位 / 权重 / 永久物品）
    │   ├── ShopAPI.java               给其它插件调用的入口
    │   ├── listener/ShopListener.java 界面点击、村民交互、事件转接
    │   ├── npc/ShopNpcManager.java    商店村民固定 / 无敌 / 反向
    │   ├── shop/                      ShopGui、ShopCategory、CategoryContent、ContentTier、BuyItem、RelShopLoader
    │   └── util/                      Util、Economy（材料 / 经验计价）
    └── resources/
        ├── plugin.yml
        ├── config.yml                 主开关、商店风格、村民行为、经验计价
        ├── language.yml               全部提示文本
        ├── 1058/shop.yml              BedWars1058 风格商店内容
        └── rel/shop.yml               BedwarsRel 风格商店内容（由 BedwarsRel 1.3.6 的 shop.yml 转换）
```

## 构建

```bash
export JAVA_HOME="C:\Program Files\Java\jdk-17"
gradle build --offline --no-daemon
# 产物: build/libs/SBedwarsShop-1.0.jar
```

本仓库依赖全部放在 `lib/` 下，因此可以在离线环境构建。

## 安装

1. 服务端需要 ScreamingBedwars（`BedWars` 插件），可选 SBedwarsXP、SBedwarsAddon。
2. 把 `SBedwarsShop-1.0.jar` 放进 `plugins/`。
3. 首次启动生成 `plugins/SBedwarsShop/{config.yml, language.yml, 1058/shop.yml, rel/shop.yml}`。
   旧版本的 `shop.yml` 若还在插件根目录，会自动迁移到 `1058/shop.yml`（不覆盖已有文件）。

## 配置说明

### config.yml

| 键 | 说明 |
| --- | --- |
| `shop-mode` | `bedwars1058`（默认，用 `1058/shop.yml`）或 `bedwarsrel`（用 `rel/shop.yml`） |
| `override-bedwars-shop` | `true` 时右键任意 BedWars 商店 NPC 都打开本插件界面 |
| `npc.stationary` | 关闭村民 AI，固定原地 |
| `npc.invulnerable` | 村民无敌，无法被攻击 |
| `npc.reverse` | 村民朝向旋转 180° |
| `xp-price` | `auto` / `true` / `false`：是否用经验计价 |
| `debug-dump` | `true` 时启动打印每个商品的实际槽位与首价，便于核对位置 |

### rel/shop.yml（BedwarsRel 风格）

界面排版与 BedwarsRel 新版 GUI 一致：**第一排是分类图标，第二排是玻璃板（选中分类正下方是绿色，其余灰色），第三~六排是该分类的商品**。

```yaml
shop-settings:
  index-size: 54
categories:
  armor:
    row: 1                   # 第一排: 分类
    column: 1
    item: DIAMOND_CHESTPLATE
    name: '&b护甲'
    lore:
      - '&7点击打开'
    offers:
      offer1:
        row: 3               # 第三排起: 商品
        column: 1
        price:
          - type: IRON_INGOT
            amount: 6
          - type: GOLD_INGOT
        reward:
          - type: LEATHER_HELMET
            meta:
              ==: ItemMeta
              meta-type: LEATHER_ARMOR
              enchants:
                PROTECTION_ENVIRONMENTAL: 1
```

- 分类只认第一排（`row: 1`，`column` 1~9），商品放在 `row: 3` 及以下，`row: 2` 留给玻璃高亮条。
- `price` 里的 `IRON_INGOT` / `GOLD_INGOT` / `DIAMOND` / `EMERALD` / `CLAY_BRICK` 会分别对应铁、金、钻石、绿宝石、铜锭（`bronze`）。
- `reward` 里的 `meta` 段完整沿用 BedwarsRel / Bukkit 的物品序列化格式，附魔、改名、lore、耐久都能直接复制。
- rel 模式音效沿用 BedwarsRel 原版：点击分类 `UI_BUTTON_CLICK`，购买成功 `ENTITY_ITEM_PICKUP`，余额不足原版没有音效。
- rel 模式没有「档位升级」，一个 `offer` 就是一件固定商品；需要多档商店请用 `bedwars1058` 模式。

### 1058/shop.yml（BedWars1058 风格，节选）

```yaml
shop-settings:
  index-size: 54        # 界面总槽位（9 的倍数）
  back-slot: 49         # 返回按钮槽位
  quick-buy:            # 主页快速购买
    slot1:
      path: "blocks-category.wool"
      slot: 28

blocks-category:
  category-slot: 10     # 分类图标在主页的位置
  category-item:
    material: WOOL
    name: "&b方块"
    lore: [ "&7点击打开" ]
  category-content:
    wool:
      content-settings:
        content-row: 2      # 第 2 排
        content-column: 2   # 第 2 列 -> 槽位 10
        is-permanent: false
        weight: 0
      content-tiers:
        tier1:
          tier-settings:
            cost: 4
            currency: iron  # iron / gold / diamond / emerald
          tier-item:
            material: WOOL
            amount: 16
          buy-items:
            buy-item1:
              material: WOOL
              amount: 16
```

- `content-slot` 可以直接写 0-53 的绝对槽位；也可以写 `content-row` + `content-column`（从 1 开始，槽位 = (row-1)*9 + (column-1)）。
- `buy-items` 支持 `enchants: "DAMAGE_ALL 1, DURABILITY 2"`、`potion: "SPEED 45 1"`、`auto-equip: true`（护甲自动穿戴）。
- `buy-cmds` 会在购买后以控制台身份执行，可用 `{player}` 占位。

## 与其它插件的联动

- **SBedwarsAddon**：其装饰商店 NPC 被右键时优先通过反射调用 `ShopAPI.open(player)` 打开本商店；未安装本插件时回退到 ScreamingBedwars 默认商店。
- **SBedwarsXP**：本插件用反射读取 `XPManager` 与 `Config.isGameEnabledXP`，经验计价不会强制依赖 XP 插件。

## 指令与权限

- `/sbwshop reload` / `/sbedwarsshop reload`：重载全部配置。权限 `sbedwarsshop.reload`。

## 已知限制

- 队伍升级 / 陷阱等 ScreamingBedwars 特殊条目没有移植，本商店只售卖普通商品。
- 皮肤（Citizens 皮肤）未实现，村民使用原版外观。

## 经验计价与 xp-rate

- xp-price: auto 时，只要装有 SBedwarsXP 且当前地图开启了经验模式，商店价格就显示/扣除经验。
- 换算表在 config.yml 的 xp-rate（1 个货币 = 多少经验），留空则自动读取 SBedwarsXP 的 XP 表。
- 例：iron: 4、gold: 10、diamond: 100，那么 3 铁 + 1 金 = 12 + 10 = 22 经验。

## 特殊道具商店（special.yml）

- special.yml 是一个附加商店，会作为"特殊道具"分类追加到分类栏最后一个位置，两种商店风格都生效。
- 每个商品用 equire-item: <道具id> 绑定 SBedwarsItem 里的道具，没装/没启用该道具时商品自动隐藏。
- 购买动作为 uy-cmds: ["sbwitem give {player} <道具id>"]，商品本身只是图标。
- 想改价格就改每个 offer 的 price 列表；想移动位置就改 ow / column。

## 药水与旧式 damage

- BedwarsRel 的 shop.yml 用 damage: 8193/8197/8229... 表示药水种类，el 模式导入时会自动转换成 1.12 的 PotionData（含延长/II 级/喷溅），不会变成"一瓶水"。

## 界面细节(rel 模式)

- **第一排**:分类图标(槽位 0~8)
- **第二排**:玻璃板,选中分类下方那块是绿色,其余灰色
- **第三排及以后**:该分类的商品;商品**第一列和最后一列留空**,只放在第 2~8 列
- 换行写法:商品用 `row` + `column`(都从 1 开始),`slot = (row - 1) * 9 + (column - 1)`

## 中文名与队伍染色

- `rel/shop.yml` 里每一个 `offer` 都已经写好 `name: '中文名'`(按原 BedwarsRel 商店的物品名/材质名生成),
  想改名字直接改这一行,不需要动源码。
- 没写 `name` 的商品才回退到"材质中文表 → 材质英文名",因此正常情况不会出现英文。
- 皮革护甲会自动染成购买者所在队伍的颜色,商店图标预览和买到的物品都是队伍色。
- 特殊道具(SBedwarsItem)商品用 `item.name` 写中文名,例如 `&e救援平台`。

## 商店村民:按地图配置

`config.yml`:

```yaml
npc:
  stationary: true     # 关闭 AI,固定原地
  invulnerable: true   # 无敌
  reverse: true        # 朝向转 180 度
  maps:
    运输小队:            # 地图名(BedWars 里的 arena name)
      reverse: false    # 这张图不转身
    沙漠: 
      stationary: false
```

> 关于"倒立":Minecraft 1.12 客户端没有倒立生物的模型动画,服务端无法让村民真的头下脚上
> (能翻转的只有护甲架/掉落物这类实体)。所以 `reverse` 实现的是"原地转 180 度背对玩家";
> 真要看起来倒立,只能用材质包把村民模型翻转。

## 和 SBedwarsItem 联动:把原商店的道具接成可用道具

`special.yml` 里的商品会**追加进原来的「道具」分类(usefulstuff)**,不新开分类,
位置沿用 BedwarsRel 商店「道具」页的排版。每个商品用 `require-item` 绑定道具 id,
购买时执行 `buy-cmds: sbwitem give {player} <id>`,发出去的就是能右键使用的道具。

| 商店里的物品 | 道具 id | 版本 | 原价 |
| --- | --- | --- | --- |
| 神秘之物 (烈焰棒) | `rescue_platform` 紧急救援平台 | rel | 15 金 |
| 陷阱 (线) | `trap` 陷阱 | rel | 3 金 |
| 守卫墙 (红砖) | `protection_wall` 保护墙 | rel | 32 铁 |
| TNT 羊 (怪物蛋) | `tnt_sheep` TNT 羊 | screaming | 10 钻 |
| 回城卷轴 (火药) | `warp_powder` 传送粉 | rel | 1 钻 |
| 追踪器 (指南针) | `tracker` 追踪器 | rel | 5 金 |
| 剑气立场 (海晶碎片) | `arrow_blocker` 竖盾挡箭 | rel | 3 钻 |
| 搭桥蛋 (蛋) | `bridge_egg` 搭桥蛋 | screaming | 5 钻 |

原商店里的 TNT 和传送球(末影珍珠)保持原版行为,不需要特殊处理,
所以它们还留在 `rel/shop.yml` 的 `usefulstuff` 里。

SBedwarsItem 额外提供的道具(磁铁鞋、自动点燃TNT、铁傀儡、幸运方块、弹出塔、投掷火球)
现在默认也是 `enabled: true`,但 `special.yml` 里暂时只配了 8 条 offer;
想要哪个就照着已有条目复制一条,`require-item` 写道具 id、`buy-cmds` 写 `sbwitem give {player} <id>` 即可。
---

## 近期改动(第 7 轮反馈)

### 商店村民: 用 npc.yml 按地图 / 按 NPC 配置

`plugins/SBedwarsShop/npc.yml`:

```yaml
npc:
  stationary: true          # 全局默认: 关 AI 不乱走
  invulnerable: true        # 全局默认: 打不掉
  upside-down: true         # 全局默认: 倒立(命名牌 Dinnerbone)

maps:
  '运输小队':               # 地图名 = /bw 列表里的名字
    default:                # 这张图的默认值(可选)
      upside-down: true
    1:                      # 第 1 个商店 NPC(按 BedWars stores 顺序, 从 1 开始)
      upside-down: true
      custom-name: '&e道具商店'
    2:
      upside-down: false    # 这张图的第 2 个 NPC 不倒立
```

查找顺序: `maps.<地图>.<编号>` → `maps.<地图>.default` → config.yml 里的全局默认。

> 倒立做法: 给村民设置自定义名 `Dinnerbone`(或 `Grumm`), 客户端会自动把它上下翻转, 这是原版特性; 名字本身设置成不可见。

### 特殊道具的图标改回原版材质

| 商品 | 图标 |
|---|---|
| 神秘之物(救援平台) | 烈焰棒 BLAZE_ROD |
| 陷阱 | 线 STRING |
| 守卫墙 | 砖块 BRICK |
| TNT 羊 | 刷怪蛋 MONSTER_EGG(91) |
| 回城卷轴 | 火药 SULPHUR |
| 追踪器 | 指南针 COMPASS |
| 剑气立场 | 海晶碎片 PRISMARINE_SHARD |
| 搭桥蛋 | 鸡蛋 EGG |

### 商品位置: 只用中间列

`rel/shop.yml` 与 `special.yml` 的商品都在 `column: 2..8`(第 1 列与第 9 列空着), 分类图标在第 1 排, 第 2 排是玻璃高亮条。

## 第 8 轮反馈相关

- config.yml 新增 messages.buy: 设为 false 后不再显示左下角"成功购买 xxx"(音效保留)。
- config.yml 新增 item-replacements: 把商店卖的原版物品换成 SBedwarsItem 的道具, 默认 `TNT: auto_tnt`,
  这样买到的 TNT 会走道具系统的引信/威力/是否破坏地形参数, 也有道具冷却。
- 商品只排在第 3~6 排的第 2~8 列(第 1 列与第 9 列留空), 见 `rel/shop.yml` 的 `column`。
- 商店村民倒立用原版 Dinnerbone 彩蛋, 单图/单 NPC 的覆盖写在 `npc.yml`。
## 第 10 轮更新(道具替换 / 提示开关)

- `item-replacements` 现在是两张映射：`TNT: auto_tnt`（商店买的 TNT 变成 hyt/rel TNT 道具）与 `EGG: bridge_egg`（鸡蛋变成搭桥蛋道具），商店里购买时会直接走 `sbwitem give` 发货。
- `messages.buy` 控制"成功购买"这类左下角提示（默认 true，改成 false 就只剩物品到手）。