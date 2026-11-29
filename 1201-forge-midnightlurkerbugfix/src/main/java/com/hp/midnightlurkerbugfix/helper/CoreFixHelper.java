package com.hp.midnightlurkerbugfix.helper;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixMod;
import com.mojang.brigadier.Command;
import it.unimi.dsi.fastutil.ints.IntObjectPair;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Queue;
import java.util.Set;
import java.util.function.Supplier;
import net.mcreator.midnightlurker.block.entity.GloomstoneAlterBlockEntity;
import net.mcreator.midnightlurker.block.entity.LurkerRegenBlockBlockEntity;
import net.mcreator.midnightlurker.block.entity.ShatteredGlassBlockEntity;
import net.mcreator.midnightlurker.block.entity.ShatteredGlassPaneBlockEntity;
import net.mcreator.midnightlurker.block.entity.UmbralOakBarrelBlockEntity;
import net.mcreator.midnightlurker.entity.VillagerOutcastEntity;
import net.mcreator.midnightlurker.init.MidnightlurkerModBlocks;
import net.mcreator.midnightlurker.init.MidnightlurkerModMenus;
import net.mcreator.midnightlurker.network.MidnightlurkerModVariables;
import net.mcreator.midnightlurker.procedures.OutcastRemoveTradeCostProcedure;
import net.mcreator.midnightlurker.procedures.SetOutcastPageTradesProcedure;
import net.mcreator.midnightlurker.world.inventory.LurkerBookAbyssGuiMenu;
import net.mcreator.midnightlurker.world.inventory.LurkerBookAbyssGuiOutLangMenu;
import net.mcreator.midnightlurker.world.inventory.LurkerBookAlterGuiMenu;
import net.mcreator.midnightlurker.world.inventory.LurkerBookAlterGuiOutLangMenu;
import net.mcreator.midnightlurker.world.inventory.LurkerBookAncientGuiMenu;
import net.mcreator.midnightlurker.world.inventory.LurkerBookAncientGuiOutLangMenu;
import net.mcreator.midnightlurker.world.inventory.LurkerBookAnguishGuiMenu;
import net.mcreator.midnightlurker.world.inventory.LurkerBookAnguishGuiOutLangMenu;
import net.mcreator.midnightlurker.world.inventory.LurkerBookBedrockGuiMenu;
import net.mcreator.midnightlurker.world.inventory.LurkerBookBedrockGuiOutLangMenu;
import net.mcreator.midnightlurker.world.inventory.LurkerBookExperienceGuiMenu;
import net.mcreator.midnightlurker.world.inventory.LurkerBookExperienceGuiOutLangMenu;
import net.mcreator.midnightlurker.world.inventory.LurkerBookFinalityGuiMenu;
import net.mcreator.midnightlurker.world.inventory.LurkerBookFinalityGuiOutLangMenu;
import net.mcreator.midnightlurker.world.inventory.LurkerBookGuiMenu;
import net.mcreator.midnightlurker.world.inventory.LurkerBookGuiOutLangMenu;
import net.mcreator.midnightlurker.world.inventory.LurkerBookNetherGuiMenu;
import net.mcreator.midnightlurker.world.inventory.LurkerBookNetherGuiOutLangMenu;
import net.mcreator.midnightlurker.world.inventory.LurkerBookOriginsGuiMenu;
import net.mcreator.midnightlurker.world.inventory.LurkerBookOriginsGuiOutLangMenu;
import net.mcreator.midnightlurker.world.inventory.LurkerBookRavagersGuiMenu;
import net.mcreator.midnightlurker.world.inventory.LurkerBookRavagersGuiOutLangMenu;
import net.mcreator.midnightlurker.world.inventory.LurkerBookSculkGuiMenu;
import net.mcreator.midnightlurker.world.inventory.LurkerBookSculkGuiOutLangMenu;
import net.mcreator.midnightlurker.world.inventory.LurkerBookVoidGuiMenu;
import net.mcreator.midnightlurker.world.inventory.LurkerBookVoidGuiOutLangMenu;
import net.mcreator.midnightlurker.world.inventory.LurkerBookWardenGuiMenu;
import net.mcreator.midnightlurker.world.inventory.LurkerBookWardenGuiOutLangMenu;
import net.mcreator.midnightlurker.world.inventory.LurkerBookWitherGuiMenu;
import net.mcreator.midnightlurker.world.inventory.LurkerBookWitherGuiOutLangMenu;
import net.mcreator.midnightlurker.world.inventory.OutcastPageApalloGuiMenu;
import net.mcreator.midnightlurker.world.inventory.OutcastPageBasiliskGuiMenu;
import net.mcreator.midnightlurker.world.inventory.OutcastPageCeresGuiMenu;
import net.mcreator.midnightlurker.world.inventory.OutcastPageDiogenesGuiMenu;
import net.mcreator.midnightlurker.world.inventory.OutcastPageEnosGuiMenu;
import net.mcreator.midnightlurker.world.inventory.OutcastTradesMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkEvent;

/**
 * 核心框架、网络包安全、容器与交易、方块实体与指令修复共享工具类。
 * 所有由多个 Mixin 复用的逻辑与常量均集中于此，避免在 mixin 包内声明跨 Mixin 公共成员。
 */
public final class CoreFixHelper {
    /** 用于串行化网络消息注册，消除并行 FMLCommonSetupEvent 下 messageID 竞态。 */
    public static final Object NETWORK_REGISTER_LOCK = new Object();

    /** 用于保护延迟任务队列与停服清理钩子之间的同步访问。 */
    public static final Object WORK_QUEUE_LOCK = new Object();

    /** GUI 与交易交互允许的最大平方距离（8 格）。 */
    public static final double MAX_MENU_DISTANCE_SQR = 64.0;

    /** 0 槽位容器缓存槽位数组，避免每次 getSlotsForFace 重复分配。 */
    public static final int[] EMPTY_SLOTS = new int[0];

    /** 27 槽位容器（幽影橡木桶）缓存槽位数组。 */
    public static final int[] SLOTS_27 = buildSlotIndices(27);

    /** 全部 35 个书本与残页菜单类集合，用于 C2S 按钮包状态机校验。 */
    private static final Set<Class<?>> BOOK_AND_PAGE_MENUS = Set.of(
            LurkerBookAbyssGuiMenu.class,
            LurkerBookAbyssGuiOutLangMenu.class,
            LurkerBookAlterGuiMenu.class,
            LurkerBookAlterGuiOutLangMenu.class,
            LurkerBookAncientGuiMenu.class,
            LurkerBookAncientGuiOutLangMenu.class,
            LurkerBookAnguishGuiMenu.class,
            LurkerBookAnguishGuiOutLangMenu.class,
            LurkerBookBedrockGuiMenu.class,
            LurkerBookBedrockGuiOutLangMenu.class,
            LurkerBookExperienceGuiMenu.class,
            LurkerBookExperienceGuiOutLangMenu.class,
            LurkerBookFinalityGuiMenu.class,
            LurkerBookFinalityGuiOutLangMenu.class,
            LurkerBookGuiMenu.class,
            LurkerBookGuiOutLangMenu.class,
            LurkerBookNetherGuiMenu.class,
            LurkerBookNetherGuiOutLangMenu.class,
            LurkerBookOriginsGuiMenu.class,
            LurkerBookOriginsGuiOutLangMenu.class,
            LurkerBookRavagersGuiMenu.class,
            LurkerBookRavagersGuiOutLangMenu.class,
            LurkerBookSculkGuiMenu.class,
            LurkerBookSculkGuiOutLangMenu.class,
            LurkerBookVoidGuiMenu.class,
            LurkerBookVoidGuiOutLangMenu.class,
            LurkerBookWardenGuiMenu.class,
            LurkerBookWardenGuiOutLangMenu.class,
            LurkerBookWitherGuiMenu.class,
            LurkerBookWitherGuiOutLangMenu.class,
            OutcastPageApalloGuiMenu.class,
            OutcastPageBasiliskGuiMenu.class,
            OutcastPageCeresGuiMenu.class,
            OutcastPageDiogenesGuiMenu.class,
            OutcastPageEnosGuiMenu.class
    );

    private CoreFixHelper() {
    }

    private static int[] buildSlotIndices(int size) {
        int[] indices = new int[size];
        for (int i = 0; i < size; i++) {
            indices[i] = i;
        }
        return indices;
    }

    /**
     * 按容器槽位数返回缓存或对应长度的槽位索引数组。
     */
    public static int[] getSlotsForSize(int size) {
        if (size <= 0) {
            return EMPTY_SLOTS;
        }
        if (size == 27) {
            return SLOTS_27;
        }
        return buildSlotIndices(size);
    }

    /**
     * 停服时安全清空延迟任务待入队列表与优先队列，防止跨存档残留旧世界与实体强引用。
     */
    public static void clearServerWorkQueues(Queue<IntObjectPair<Runnable>> workToBeScheduled, PriorityQueue<TickTask> workQueue) {
        synchronized (WORK_QUEUE_LOCK) {
            if (workToBeScheduled != null) {
                workToBeScheduled.clear();
            }
            if (workQueue != null) {
                workQueue.clear();
            }
        }
    }

    /**
     * 停服时重置原模组 6 个静态雾效与计时变量，防止单机切档残留上一存档状态。
     */
    public static void resetStaticVariables() {
        MidnightlurkerModVariables.InsanityFogDensity = 0.0;
        MidnightlurkerModVariables.InsanityFogDensityLock = 0.0;
        MidnightlurkerModVariables.InsanityFogColorAmount = 0.0;
        MidnightlurkerModVariables.InsanityFogStartingDensity = 0.0;
        MidnightlurkerModVariables.CreditsTimer = 0.0;
        MidnightlurkerModVariables.VoidMusicTime = 0.0;
    }

    /**
     * 判断玩家是否应跳过变量发包同步（空实体、FakePlayer 或网络连接未就绪）。
     */
    public static boolean shouldSkipPlayerSync(Entity entity) {
        if (entity == null || entity instanceof FakePlayer) {
            return true;
        }
        if (entity instanceof ServerPlayer serverPlayer) {
            return !isConnectionReady(serverPlayer);
        }
        return false;
    }

    /**
     * 判断服务端玩家的网络连接是否处于有效可发包状态。
     */
    public static boolean isConnectionReady(ServerPlayer player) {
        return player != null
                && !(player instanceof FakePlayer)
                && player.connection != null
                && player.connection.connection != null
                && player.connection.connection.isConnected();
    }

    /**
     * 安全处理 MenuStateUpdateMessage：
     * - 校验名称与字符串长度，超限时同样标记 packetHandled；
     * - S2C 方向不再解引用恒为 null 的 context.getSender()，分流至客户端桥接器安全更新；
     * - C2S 方向判空 sender 并更新当前菜单状态。
     */
    public static void handleMenuStateUpdate(
            int elementType,
            String name,
            Object elementState,
            Supplier<NetworkEvent.Context> contextSupplier) {
        if (contextSupplier == null) {
            return;
        }
        NetworkEvent.Context context = contextSupplier.get();
        if (context == null) {
            return;
        }
        if (name == null || name.length() > 256) {
            context.setPacketHandled(true);
            return;
        }
        if (elementState instanceof String str && str.length() > 8192) {
            context.setPacketHandled(true);
            return;
        }
        context.enqueueWork(() -> {
            if (context.getDirection().getReceptionSide().isServer()) {
                ServerPlayer sender = context.getSender();
                if (sender != null && sender.containerMenu instanceof MidnightlurkerModMenus.MenuAccessor menu) {
                    menu.getMenuState().put(elementType + ":" + name, elementState);
                }
            } else if (FMLEnvironment.dist == Dist.CLIENT) {
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                        ClientMenuBridge.updateClientMenuState(elementType, name, elementState));
            }
        });
        context.setPacketHandled(true);
    }

    /**
     * 在指定坐标附近查找最近的存活放逐者村民，用于绑定 OutcastTradesMenu 的实体校验。
     */
    public static Entity findNearestOutcast(Level world, int x, int y, int z) {
        if (world == null) {
            return null;
        }
        BlockPos pos = new BlockPos(x, y, z);
        if (!world.isLoaded(pos)) {
            return null;
        }
        AABB box = new AABB(x - 4.0, y - 4.0, z - 4.0, x + 4.0, y + 4.0, z + 4.0);
        List<VillagerOutcastEntity> list = world.getEntitiesOfClass(VillagerOutcastEntity.class, box, Entity::isAlive);
        VillagerOutcastEntity nearest = null;
        double bestDist = Double.MAX_VALUE;
        double cx = x + 0.5;
        double cy = y + 0.5;
        double cz = z + 0.5;
        for (VillagerOutcastEntity candidate : list) {
            double dist = candidate.distanceToSqr(cx, cy, cz);
            if (dist < bestDist) {
                bestDist = dist;
                nearest = candidate;
            }
        }
        return nearest;
    }

    /**
     * 校验实体绑定的容器是否仍有效（目标存活、同维度、距离不超过 8 格）。
     */
    public static boolean isValidEntityMenuTarget(Player player, Entity target) {
        return player != null
                && target != null
                && target.isAlive()
                && target.level() == player.level()
                && player.distanceToSqr(target) <= MAX_MENU_DISTANCE_SQR;
    }

    /**
     * 校验玩家是否在指定世界坐标的合法交互范围内（同维度、区块已加载、距离不超过 8 格）。
     */
    public static boolean isWithinMenuRange(Player player, Level menuWorld, int x, int y, int z) {
        if (player == null || menuWorld == null || player.level() != menuWorld) {
            return false;
        }
        BlockPos pos = new BlockPos(x, y, z);
        return menuWorld.isLoaded(pos) && player.distanceToSqr(x + 0.5, y + 0.5, z + 0.5) <= MAX_MENU_DISTANCE_SQR;
    }

    /**
     * 校验幽暗石祭坛菜单是否有效（同维度、区块已加载、方块仍为祭坛、距离不超过 8 格）。
     */
    public static boolean isValidGloomstoneAltarMenu(Player player, Level menuWorld, int x, int y, int z) {
        if (!isWithinMenuRange(player, menuWorld, x, y, z)) {
            return false;
        }
        BlockPos pos = new BlockPos(x, y, z);
        return menuWorld.getBlockState(pos).is(MidnightlurkerModBlocks.GLOOMSTONE_ALTER.get());
    }

    /**
     * 校验未绑定方块实体的幽影橡木桶菜单回退有效性（同维度、目标仍为木桶、距离不超过 8 格）。
     */
    public static boolean isValidUmbralBarrelFallback(Player player, Level menuWorld, int x, int y, int z) {
        if (!isWithinMenuRange(player, menuWorld, x, y, z)) {
            return false;
        }
        BlockPos pos = new BlockPos(x, y, z);
        return menuWorld.getBlockState(pos).is(MidnightlurkerModBlocks.UMBRAL_OAK_BARREL.get());
    }

    /**
     * 校验玩家是否正打开 35 个书本/残页菜单之一。
     */
    public static boolean isBookOrPageMenu(AbstractContainerMenu menu) {
        return menu != null && BOOK_AND_PAGE_MENUS.contains(menu.getClass());
    }

    /**
     * 校验 C2S 书本/残页按钮包的发送者是否为合法服务端玩家且已打开对应菜单。
     */
    public static boolean isValidBookOrPageMenuPlayer(Player entity) {
        return entity instanceof ServerPlayer sp
                && sp.isAlive()
                && isBookOrPageMenu(sp.containerMenu);
    }

    /**
     * 在服务端校验放逐者交易槽 0 是否拥有当前选中交易档位所需的足够原料。
     */
    public static boolean hasEnoughOutcastTradeCost(OutcastTradesMenu menu, Player player) {
        if (menu == null || player == null) {
            return false;
        }
        double buttonNumber = player.getCapability(MidnightlurkerModVariables.PLAYER_VARIABLES)
                .map(vars -> vars.OutcastTradeButtonNumber)
                .orElse(0.0);
        int displayCostSlot;
        int requiredCount;
        if (buttonNumber == 1.0) {
            displayCostSlot = 6;
            requiredCount = 1;
        } else if (buttonNumber == 2.0) {
            displayCostSlot = 7;
            requiredCount = 1;
        } else if (buttonNumber == 3.0) {
            displayCostSlot = 8;
            requiredCount = 64;
        } else if (buttonNumber == 4.0) {
            displayCostSlot = 9;
            requiredCount = 48;
        } else if (buttonNumber == 5.0) {
            displayCostSlot = 11;
            requiredCount = 48;
        } else if (buttonNumber == 6.0) {
            displayCostSlot = 13;
            requiredCount = 48;
        } else {
            return false;
        }
        Slot inputSlot = menu.getSlots().get(0);
        Slot costTemplateSlot = menu.getSlots().get(displayCostSlot);
        if (inputSlot == null || costTemplateSlot == null) {
            return false;
        }
        ItemStack inputStack = inputSlot.getItem();
        ItemStack costTemplate = costTemplateSlot.getItem();
        if (inputStack.isEmpty() || costTemplate.isEmpty()) {
            return false;
        }
        return inputStack.getItem() == costTemplate.getItem() && inputStack.getCount() >= requiredCount;
    }

    /**
     * 服务端权威处理 OutcastTradesMenu 槽位变化与交易扣料（MCR-56）：
     * - 槽 0 变动时在服务端刷新交易产出；
     * - 槽 1 被取出时由服务端直接校验原料、扣除原料并生成经验球，再刷新槽位。
     */
    public static void handleServerOutcastSlotChanged(OutcastTradesMenu menu, int slotId, int changeType) {
        if (menu == null || menu.world == null || menu.world.isClientSide() || !(menu.entity instanceof ServerPlayer player)) {
            return;
        }
        if (player.containerMenu != menu || !menu.stillValid(player)) {
            return;
        }
        if (slotId == 0 && changeType == 0) {
            SetOutcastPageTradesProcedure.execute(menu.world, player);
            return;
        }
        if (slotId == 1 && changeType == 1) {
            if (hasEnoughOutcastTradeCost(menu, player)) {
                OutcastRemoveTradeCostProcedure.execute(menu.world, player.getX(), player.getY(), player.getZ(), player);
            }
            SetOutcastPageTradesProcedure.execute(menu.world, player);
        }
    }

    /**
     * 释放方块实体的全部物品能力句柄。
     */
    public static void invalidateItemHandlers(LazyOptional<?>[] handlers) {
        if (handlers == null) {
            return;
        }
        for (LazyOptional<?> handler : handlers) {
            if (handler != null) {
                handler.invalidate();
            }
        }
    }

    /**
     * 返回 5 个模组容器方块实体对应的本地化翻译键（MCR-43）。
     */
    public static String getContainerTranslationKey(BlockEntity blockEntity) {
        if (blockEntity instanceof UmbralOakBarrelBlockEntity) {
            return "container.midnightlurker.umbral_oak_barrel";
        }
        if (blockEntity instanceof GloomstoneAlterBlockEntity) {
            return "container.midnightlurker.gloomstone_alter";
        }
        if (blockEntity instanceof LurkerRegenBlockBlockEntity) {
            return "container.midnightlurker.lurker_regen_block";
        }
        if (blockEntity instanceof ShatteredGlassBlockEntity) {
            return "container.midnightlurker.shattered_glass";
        }
        if (blockEntity instanceof ShatteredGlassPaneBlockEntity) {
            return "container.midnightlurker.shattered_glass_pane";
        }
        return "container.midnightlurker.unknown";
    }

    /**
     * 包装匿名 MenuProvider，将其硬编码英文标题替换为本地化翻译组件（MCR-43）。
     */
    public static MenuProvider wrapMenuProviderTitle(MenuProvider original, String translationKey) {
        if (original == null) {
            return null;
        }
        return new MenuProvider() {
            @Override
            public Component getDisplayName() {
                return Component.translatable(translationKey);
            }

            @Override
            public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
                return original.createMenu(id, inventory, player);
            }
        };
    }

    /**
     * 包装 Brigadier 指令执行器，使原模组成功执行但固定返回 0 的子命令改为返回 1。
     */
    public static <S> Command<S> wrapCommandReturnOne(Command<S> original) {
        if (original == null) {
            return null;
        }
        return context -> {
            int result = original.run(context);
            if (result == 0 && MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_CORE_AND_NETWORK, true)) {
                return 1;
            }
            return result;
        };
    }

    /**
     * 安全记录延迟任务异常日志。
     */
    public static void logServerWorkError(Throwable t) {
        MidnightLurkerBugFixMod.LOGGER.error("Uncaught exception in MidnightlurkerMod scheduled server work task", t);
    }

    /**
     * 纯客户端桥接内部类，仅在 Dist.CLIENT 下由 DistExecutor 懒加载，避免专用服加载客户端类。
     */
    private static final class ClientMenuBridge {
        private static void updateClientMenuState(int elementType, String name, Object elementState) {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            if (mc == null) {
                return;
            }
            if (mc.player != null && mc.player.containerMenu instanceof MidnightlurkerModMenus.MenuAccessor menu) {
                menu.getMenuState().put(elementType + ":" + name, elementState);
            }
            if (mc.screen instanceof net.mcreator.midnightlurker.init.MidnightlurkerModScreens.ScreenAccessor accessor) {
                accessor.updateMenuState(elementType, name, elementState);
            }
        }
    }
}
