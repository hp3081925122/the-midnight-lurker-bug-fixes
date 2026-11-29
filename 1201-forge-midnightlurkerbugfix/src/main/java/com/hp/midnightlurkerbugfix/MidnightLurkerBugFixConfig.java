package com.hp.midnightlurkerbugfix;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * The Midnight Lurker Bug Fixes 通用配置文件。
 * 所有涉及高影响性能节流、刷怪上限与破坏防护的修复均提供独立开关，
 * 并通过安全访问器保证配置未加载阶段不触发异常。
 */
public final class MidnightLurkerBugFixConfig {
    public static final ForgeConfigSpec SPEC;

    // 1. 核心、网络与容器安全
    public static final ForgeConfigSpec.BooleanValue FIX_CORE_AND_NETWORK;
    public static final ForgeConfigSpec.BooleanValue FIX_CONTAINER_AND_TRADES;
    public static final ForgeConfigSpec.BooleanValue FIX_STRUCTURE_FEATURE;

    // 2. 方块、挖掘与破坏防护
    public static final ForgeConfigSpec.BooleanValue FIX_BLOCKS_MINING_AND_MAP_COLORS;
    public static final ForgeConfigSpec.BooleanValue PROTECT_UNBREAKABLE_AND_CONTAINERS;
    public static final ForgeConfigSpec.BooleanValue RESPECT_MOB_GRIEFING;
    public static final ForgeConfigSpec.IntValue BLOCK_TICK_THROTTLE_INTERVAL;

    // 3. 实体、AI、刷怪与弹射物
    public static final ForgeConfigSpec.BooleanValue FIX_ENTITIES_AI_AND_PROJECTILES;
    public static final ForgeConfigSpec.BooleanValue ALLOW_BYPASS_INVULNERABILITY;
    public static final ForgeConfigSpec.BooleanValue FIX_ENTITY_TRACKING_AND_CATEGORIES;
    public static final ForgeConfigSpec.BooleanValue FIX_SPAWN_CONDITIONS;
    public static final ForgeConfigSpec.IntValue MAX_NEARBY_SUMMONED_ENTITIES;

    // 4. 服务端 TPS 热点与联机优化
    public static final ForgeConfigSpec.BooleanValue FIX_TPS_HOTSPOTS;
    public static final ForgeConfigSpec.BooleanValue FIX_MULTIPLAYER_STOPSOUND_AND_SHADER;
    public static final ForgeConfigSpec.BooleanValue FIX_TORCH_CONFIG_AND_THROTTLE;
    public static final ForgeConfigSpec.IntValue SCAN_THROTTLE_TICKS;
    public static final ForgeConfigSpec.IntValue MAX_ENTITY_SCAN_RADIUS;
    public static final ForgeConfigSpec.IntValue TORCH_SCAN_RADIUS;
    public static final ForgeConfigSpec.IntValue TORCH_SCAN_COOLDOWN_TICKS;

    // 5. 客户端渲染、遮罩与内存泄漏
    public static final ForgeConfigSpec.BooleanValue FIX_CLIENT_RENDERING_AND_LEAKS;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.comment("核心框架、网络包安全、便携容器与结构生成修复").push("core_and_network");
        FIX_CORE_AND_NETWORK = b
                .comment("修复延迟队列异常/停服清理、42个网络包并发注册、MenuStateUpdateMessage S2C NPE、玩家变量克隆/空包/假玩家NPE与GUI越权校验")
                .define("fixCoreAndNetwork", true);
        FIX_CONTAINER_AND_TRADES = b
                .comment("修复 OutcastTradesMenu 客户端扣料白嫖与刷经验漏洞、UmbralOakBarrel 结构战利品解包(MCR-63)、stillValid、moveItemStackTo 错参及 BE 能力泄漏")
                .define("fixContainerAndTrades", true);
        FIX_STRUCTURE_FEATURE = b
                .comment("修复 StructureFeature 镜像遗漏、getServer判空、getOrCreate缓存污染与 WorldGenRegion 越界裁剪")
                .define("fixStructureFeature", true);
        b.pop();

        b.comment("方块地图色、挖掘工具兼容、碰撞照明与破坏防护").push("blocks_and_griefing");
        FIX_BLOCKS_MINING_AND_MAP_COLORS = b
                .comment("补齐26个可见方块地图色、修复3种树叶空手/剪刀0掉落、解除虚空玛瑙矿石/斧/剪刀硬编码工具限制及按钮/压力板碰撞")
                .define("fixBlocksMiningAndMapColors", true);
        PROTECT_UNBREAKABLE_AND_CONTAINERS = b
                .comment("防止潜伏者破墙/火把替换/工具3x3连锁/传送门点火破坏不可破坏方块(硬度<0如基岩)或含方块实体的容器(箱子等)")
                .define("protectUnbreakableAndContainers", true);
        RESPECT_MOB_GRIEFING = b
                .comment("潜伏者破墙、拆门/活板门/玻璃、旋转方块与熄灭火把遵守游戏规则 mobGriefing")
                .define("respectMobGriefing", true);
        BLOCK_TICK_THROTTLE_INTERVAL = b
                .comment("高频自调度方块(Beholder/EchoingBeholder/EyerisActive)的降频周期(tick)，原版为1")
                .defineInRange("blockTickThrottleInterval", 5, 1, 40);
        b.pop();

        b.comment("实体、刷怪、AI寻路、弹射物与战斗修复").push("entities_and_combat");
        FIX_ENTITIES_AI_AND_PROJECTILES = b
                .comment("修复 VoidEye/Pickaxe/Scythe 除零崩服、Omineye/Disciple/PhantomHead 目标判空NPE、OnyxArrow单例与扫描、Stalker/PhantomLurker等逻辑故障")
                .define("fixEntitiesAiAndProjectiles", true);
        ALLOW_BYPASS_INVULNERABILITY = b
                .comment("允许 /kill 与虚空伤害(BYPASSES_INVULNERABILITY)正常击杀潜伏者与Boss，禁止拦截 /kill 时反杀300格内玩家")
                .define("allowBypassInvulnerability", true);
        FIX_ENTITY_TRACKING_AND_CATEGORIES = b
                .comment("修正40个实体追踪半径(由64~256区块改为合理区块值)与错配的 MobCategory/持久标记")
                .define("fixEntityTrackingAndCategories", true);
        FIX_SPAWN_CONDITIONS = b
                .comment("修复自然与自定义刷怪条件缺失和平/光照判定、Surveyor温度公式错误、隐形实体排重反写与埋墙坐标故障")
                .define("fixSpawnConditions", true);
        MAX_NEARBY_SUMMONED_ENTITIES = b
                .comment("Boss/Disciple/自定义刷怪在附近允许的同类召唤物密度上限")
                .defineInRange("maxNearbySummonedEntities", 12, 2, 128);
        b.pop();

        b.comment("服务端 TPS 热点、联机隔离与火把配置修复").push("performance_and_multiplayer");
        FIX_TPS_HOTSPOTS = b
                .comment("修复 PlayerEntersVoid 2700万格循环冻结、LurkerSpawningTimer 多维倍速与80包/秒风暴、AggroPotion反写与700格扫描、Creep 2250次/tick扫描、Boss射线5000次扫描等TPS热点")
                .define("fixTpsHotspots", true);
        FIX_MULTIPLAYER_STOPSOUND_AND_SHADER = b
                .comment("将全服23处 /stopsound @a 改为仅对目标玩家定向停音，并隔离多人客户端 PlayerTickEvent 避免着色器/雾效/图腾互相串扰")
                .define("fixMultiplayerStopsoundAndShader", true);
        FIX_TORCH_CONFIG_AND_THROTTLE = b
                .comment("修复关闭 LURKER_EXTINGUISH_TORCHES / LURKER_FLICKER_TORCHES 后仍熄灭火把的重复调用Bug，并对24^3火把循环降频限域")
                .define("fixTorchConfigAndThrottle", true);
        SCAN_THROTTLE_TICKS = b
                .comment("高频大范围实体扫描的最小采样间隔(tick)")
                .defineInRange("scanThrottleTicks", 10, 1, 40);
        MAX_ENTITY_SCAN_RADIUS = b
                .comment("高频 tick 过程中超大实体扫描(如300~4500格)的最大允许半径(格)")
                .defineInRange("maxEntityScanRadius", 96, 24, 512);
        TORCH_SCAN_RADIUS = b
                .comment("潜伏者熄灭/闪烁火把的单边扫描半径(格，原模组为12即24x24x24)")
                .defineInRange("torchScanRadius", 8, 2, 16);
        TORCH_SCAN_COOLDOWN_TICKS = b
                .comment("单个潜伏者触发火把扫描的冷却间隔(tick)")
                .defineInRange("torchScanCooldownTicks", 40, 1, 200);
        b.pop();

        b.comment("客户端渲染、HUD 遮罩与内存泄漏修复").push("client_rendering");
        FIX_CLIENT_RENDERING_AND_LEAKS = b
                .comment("修复3个Overlay空玩家NPE、54个Overlay空切GL状态、DestroytexRenderer每帧bakeLayer、17个渲染器隐身层及6处静态事件对象内存泄漏")
                .define("fixClientRenderingAndLeaks", true);
        b.pop();

        SPEC = b.build();
    }

    private MidnightLurkerBugFixConfig() {
    }

    public static boolean getBool(ForgeConfigSpec.BooleanValue value, boolean fallback) {
        try {
            return SPEC.isLoaded() ? value.get() : fallback;
        } catch (Throwable t) {
            return fallback;
        }
    }

    public static int getInt(ForgeConfigSpec.IntValue value, int fallback) {
        try {
            return SPEC.isLoaded() ? value.get() : fallback;
        } catch (Throwable t) {
            return fallback;
        }
    }
}
