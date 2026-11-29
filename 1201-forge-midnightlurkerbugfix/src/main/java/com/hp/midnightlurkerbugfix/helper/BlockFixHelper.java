package com.hp.midnightlurkerbugfix.helper;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixMod;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.mcreator.midnightlurker.init.MidnightlurkerModBlocks;
import net.mcreator.midnightlurker.init.MidnightlurkerModEntities;
import net.mcreator.midnightlurker.init.MidnightlurkerModItems;
import net.mcreator.midnightlurker.network.MidnightlurkerModVariables;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.TierSortingRegistry;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * 方块、挖掘工具、便携残页与虚空玛瑙工具修复辅助类。
 * 集中存放所有 W2 模块的共享逻辑与状态，避免在 Mixin 类中定义公共静态成员。
 */
public final class BlockFixHelper {
    private static final String MOD_BLOCK_PREFIX = "net.mcreator.midnightlurker.block.";
    private static final Map<String, MapColor> MISSING_MAP_COLORS = new HashMap<>();

    // 3x3 连锁挖掘防递归重入守卫
    private static final ThreadLocal<Boolean> AREA_MINING_GUARD = ThreadLocal.withInitial(() -> Boolean.FALSE);

    // 记录玩家当前飞出中的虚空玛瑙镐投射物 UUID，防止连续投掷覆盖单槽缓存导致吞装备
    private static final Map<UUID, UUID> ACTIVE_THROWN_PICKAXES = new ConcurrentHashMap<>();

    // 常用方块标签缓存，避免高频重复创建 TagKey 与 ResourceLocation
    private static final TagKey<Block> FORGE_CROPS_TAG = BlockTags.create(new ResourceLocation("forge", "crops"));
    private static final ResourceLocation WARP_AND_STEEL_SOUND_ID = new ResourceLocation("midnightlurker", "item.warpandsteel.use");

    static {
        // 26 个缺失 mapColor 的实体/建筑/地形/植被/火焰/门户方块精确补全表
        // （已排除空气占位块 LurkerRegenBlockBlock 及 4 个原版同类亦为 NONE 的玻璃/火把）
        MISSING_MAP_COLORS.put(MOD_BLOCK_PREFIX + "DarkSpinalCheckeredDeepslateBlock", MapColor.DEEPSLATE);
        MISSING_MAP_COLORS.put(MOD_BLOCK_PREFIX + "DarkSpinalCrestedDeepslateBlock", MapColor.DEEPSLATE);
        MISSING_MAP_COLORS.put(MOD_BLOCK_PREFIX + "DarkSpinalInsetDeepslateBlock", MapColor.DEEPSLATE);
        MISSING_MAP_COLORS.put(MOD_BLOCK_PREFIX + "GloomstoneAlterBlock", MapColor.DEEPSLATE);
        MISSING_MAP_COLORS.put(MOD_BLOCK_PREFIX + "UmbralOakLeavesBlock", MapColor.COLOR_BLACK);
        MISSING_MAP_COLORS.put(MOD_BLOCK_PREFIX + "HowlingWillowLeavesBlock", MapColor.COLOR_CYAN);
        MISSING_MAP_COLORS.put(MOD_BLOCK_PREFIX + "HangingHowlingWillowLeavesBlock", MapColor.COLOR_CYAN);
        MISSING_MAP_COLORS.put(MOD_BLOCK_PREFIX + "LoomingVinesBlock", MapColor.PLANT);
        MISSING_MAP_COLORS.put(MOD_BLOCK_PREFIX + "MyovecraBlock", MapColor.NETHER);
        MISSING_MAP_COLORS.put(MOD_BLOCK_PREFIX + "CallusMyovecraBlock", MapColor.CRIMSON_STEM);
        MISSING_MAP_COLORS.put(MOD_BLOCK_PREFIX + "CerebralMyovecraBlock", MapColor.NETHER);
        MISSING_MAP_COLORS.put(MOD_BLOCK_PREFIX + "EyeInfestedMyovecraBlock", MapColor.NETHER);
        MISSING_MAP_COLORS.put(MOD_BLOCK_PREFIX + "MouthInfestedMyovecraBlock", MapColor.NETHER);
        MISSING_MAP_COLORS.put(MOD_BLOCK_PREFIX + "CallusMyovecraGrowthBlock", MapColor.CRIMSON_HYPHAE);
        MISSING_MAP_COLORS.put(MOD_BLOCK_PREFIX + "ClimbingMyovecraBlock", MapColor.NETHER);
        MISSING_MAP_COLORS.put(MOD_BLOCK_PREFIX + "HangingMyovecraBlock", MapColor.NETHER);
        MISSING_MAP_COLORS.put(MOD_BLOCK_PREFIX + "MyovecraEyeflowerBlock", MapColor.NETHER);
        MISSING_MAP_COLORS.put(MOD_BLOCK_PREFIX + "MyovecraFlorandsaBlock", MapColor.NETHER);
        MISSING_MAP_COLORS.put(MOD_BLOCK_PREFIX + "MyovecraHedgeBlock", MapColor.NETHER);
        MISSING_MAP_COLORS.put(MOD_BLOCK_PREFIX + "MyovecraMounchinoraBlock", MapColor.NETHER);
        MISSING_MAP_COLORS.put(MOD_BLOCK_PREFIX + "MyovecraShortTendonsBlock", MapColor.NETHER);
        MISSING_MAP_COLORS.put(MOD_BLOCK_PREFIX + "MyovecraTendonsBlock", MapColor.NETHER);
        MISSING_MAP_COLORS.put(MOD_BLOCK_PREFIX + "BurntoutLanternBlock", MapColor.METAL);
        MISSING_MAP_COLORS.put(MOD_BLOCK_PREFIX + "GlowLanternBlock", MapColor.METAL);
        MISSING_MAP_COLORS.put(MOD_BLOCK_PREFIX + "UmburnFireBlock", MapColor.FIRE);
        MISSING_MAP_COLORS.put(MOD_BLOCK_PREFIX + "VoidGatewayBlockBlock", MapColor.COLOR_BLACK);

        // 停服时清理跨存档投掷镐追踪缓存
        MidnightLurkerBugFixMod.registerServerStopHook(ACTIVE_THROWN_PICKAXES::clear);
    }

    private BlockFixHelper() {
    }

    /**
     * 在 BlockBehaviour 构造收尾、Block 构建 StateDefinition 之前补全缺失的地图色。
     */
    public static void applyMapColor(BlockBehaviour block, BlockBehaviour.Properties properties) {
        if (block == null || properties == null) {
            return;
        }
        String className = block.getClass().getName();
        if (!className.startsWith(MOD_BLOCK_PREFIX)) {
            return;
        }
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_BLOCKS_MINING_AND_MAP_COLORS, true)) {
            return;
        }
        MapColor color = MISSING_MAP_COLORS.get(className);
        if (color != null) {
            properties.mapColor(color);
        }
    }

    /**
     * 兼容判断实体手持工具是否具备采集虚空玛瑙矿石/方块的下界合金及以上挖掘等级。
     * 同时支持传统 TieredItem 与匠魂/Tetra/Mekanism 等模块化工具。
     */
    public static boolean canHarvestVoidOnyx(@Nullable Entity entity) {
        if (!(entity instanceof LivingEntity living)) {
            return false;
        }
        ItemStack stack = living.getMainHandItem();
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.getItem() instanceof TieredItem tiered) {
            Tier tier = tiered.getTier();
            List<Tier> sorted = TierSortingRegistry.getSortedTiers();
            int toolIndex = sorted.indexOf(tier);
            int netheriteIndex = sorted.indexOf(Tiers.NETHERITE);
            if (toolIndex >= 0 && netheriteIndex >= 0) {
                return toolIndex >= netheriteIndex;
            }
            return tier.getLevel() >= Tiers.NETHERITE.getLevel();
        }
        // 非 TieredItem 模块化工具：依托 forge:needs_netherite_tool 标签与工具自身的 isCorrectToolForDrops 判定
        BlockState oreState = MidnightlurkerModBlocks.VOID_ONYX_ORE.get().defaultBlockState();
        if (oreState.is(Tags.Blocks.NEEDS_NETHERITE_TOOL)) {
            return stack.isCorrectToolForDrops(oreState);
        }
        // 若数据包标签被外模移除，退回检查是否具备镐类动作并可采集下界合金级方块
        return stack.canPerformAction(ToolActions.PICKAXE_DIG) && stack.isCorrectToolForDrops(oreState);
    }

    /**
     * 判断物品栈是否可执行斧头刮削/去蜡动作（兼容模块化斧头）。
     */
    public static boolean isAxeStripTool(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        return stack.getItem() instanceof AxeItem
                || stack.canPerformAction(ToolActions.AXE_STRIP)
                || stack.canPerformAction(ToolActions.AXE_SCRAPE)
                || stack.canPerformAction(ToolActions.AXE_WAX_OFF);
    }

    /**
     * 判断物品栈是否为合法剪刀工具（兼容 Tags.Items.SHEARS 与 Forge ToolActions）。
     */
    public static boolean isShearsTool(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        return stack.canPerformAction(ToolActions.SHEARS_DIG)
                || stack.canPerformAction(ToolActions.SHEARS_CARVE)
                || stack.canPerformAction(ToolActions.SHEARS_HARVEST)
                || stack.is(Tags.Items.SHEARS)
                || stack.getItem() instanceof ShearsItem;
    }

    /**
     * 修复回响观察者方块右键刮削逻辑：
     * 兼容模块化斧头、修复后半段误判 ECHO_SHARD 导致不扣耐久不挥手的 Bug，并仅在服务端改方块。
     */
    public static InteractionResult handleEchoingBeholderRightClick(
            LevelAccessor world, double x, double y, double z, @Nullable Entity entity) {
        if (!(entity instanceof LivingEntity living)) {
            return InteractionResult.PASS;
        }
        InteractionHand usedHand = null;
        if (isAxeStripTool(living.getMainHandItem())) {
            usedHand = InteractionHand.MAIN_HAND;
        } else if (isAxeStripTool(living.getOffhandItem())) {
            usedHand = InteractionHand.OFF_HAND;
        }
        if (usedHand == null) {
            return InteractionResult.PASS;
        }
        if (world.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        BlockPos pos = BlockPos.containing(x, y, z);
        if (world instanceof Level level) {
            level.playSound(null, pos, SoundEvents.AXE_SCRAPE, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.playSound(null, pos, SoundEvents.AXE_WAX_OFF, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        if (world instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                    ParticleTypes.WAX_OFF,
                    pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    30, 0.3, 0.3, 0.3, 0.1
            );
        }

        BlockState oldState = world.getBlockState(pos);
        BlockState newState = copyCommonProperties(oldState, MidnightlurkerModBlocks.BEHOLDER.get().defaultBlockState());
        world.setBlock(pos, newState, 3);

        if (!isCreativeOrSpectator(living)) {
            InteractionHand finalHand = usedHand;
            ItemStack toolStack = living.getItemInHand(finalHand);
            toolStack.hurtAndBreak(1, living, e -> e.broadcastBreakEvent(finalHand));
        }
        living.swing(usedHand, true);
        return InteractionResult.SUCCESS;
    }

    /**
     * 统一修复 4 种可修剪藤蔓/垂吊植物方块的右键剪刀逻辑：
     * 兼容模组剪刀与副手、避免客户端双端改方块与扣耐久、消除 MCR-03 客户端类引用。
     */
    public static InteractionResult handleShearSnipBlock(
            LevelAccessor world, double x, double y, double z, @Nullable Entity entity) {
        if (!(entity instanceof LivingEntity living)) {
            return InteractionResult.PASS;
        }
        InteractionHand usedHand = null;
        if (isShearsTool(living.getMainHandItem())) {
            usedHand = InteractionHand.MAIN_HAND;
        } else if (isShearsTool(living.getOffhandItem())) {
            usedHand = InteractionHand.OFF_HAND;
        }
        if (usedHand == null) {
            return InteractionResult.PASS;
        }

        BlockPos pos = BlockPos.containing(x, y, z);
        BlockState state = world.getBlockState(pos);
        if (!isSnippablePlantBlock(state.getBlock())) {
            return InteractionResult.PASS;
        }
        Property<?> rawProp = state.getBlock().getStateDefinition().getProperty("snipped");
        if (!(rawProp instanceof BooleanProperty snippedProp) || state.getValue(snippedProp)) {
            return InteractionResult.PASS;
        }
        if (world.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        if (!isCreativeOrSpectator(living)) {
            InteractionHand finalHand = usedHand;
            ItemStack toolStack = living.getItemInHand(finalHand);
            toolStack.hurtAndBreak(1, living, e -> e.broadcastBreakEvent(finalHand));
        }
        if (world instanceof Level level) {
            level.playSound(null, pos, SoundEvents.MOOSHROOM_SHEAR, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        if (world instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                    ParticleTypes.EXPLOSION,
                    pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    3, 0.1, 0.1, 0.1, 0.0
            );
        }
        world.setBlock(pos, state.setValue(snippedProp, true), 3);
        living.swing(usedHand, true);
        return InteractionResult.SUCCESS;
    }

    private static boolean isSnippablePlantBlock(Block block) {
        return block == MidnightlurkerModBlocks.CLIMBING_MYOVECRA.get()
                || block == MidnightlurkerModBlocks.HANGING_HOWLING_WILLOW_LEAVES.get()
                || block == MidnightlurkerModBlocks.LOOMING_VINES.get()
                || block == MidnightlurkerModBlocks.HANGING_MYOVECRA.get();
    }

    /**
     * 获取高频自调度方块的节流周期（tick）。
     */
    public static int getThrottledBlockTickInterval() {
        return Math.max(1, MidnightLurkerBugFixConfig.getInt(MidnightLurkerBugFixConfig.BLOCK_TICK_THROTTLE_INTERVAL, 5));
    }

    /**
     * 判断方块状态是否设置了 permanent == true。
     */
    public static boolean isPermanentFlag(BlockState state) {
        if (state == null) {
            return false;
        }
        Property<?> prop = state.getBlock().getStateDefinition().getProperty("permanent");
        return prop instanceof BooleanProperty boolProp && state.getValue(boolProp);
    }

    /**
     * 安全地从 BlockEntity 持久化 NBT 的 BlockName 键还原方块，
     * 使用 ResourceLocation.tryParse 与注册表判空彻底消除坏 NBT / 卸模组时的区块 tick 崩溃。
     */
    public static void restoreBlockFromNbt(
            LevelAccessor world, double x, double y, double z,
            boolean updatePaneConnections, boolean fallbackToAir) {
        if (world == null || world.isClientSide()) {
            return;
        }
        BlockPos pos = BlockPos.containing(x, y, z);
        BlockEntity be = world.getBlockEntity(pos);
        String rawName = be != null ? be.getPersistentData().getString("BlockName") : "";

        Block targetBlock = null;
        if (!rawName.isEmpty()) {
            ResourceLocation id = ResourceLocation.tryParse(rawName.toLowerCase(Locale.ROOT));
            if (id != null) {
                targetBlock = ForgeRegistries.BLOCKS.getValue(id);
            }
        }

        if (targetBlock == null || targetBlock == Blocks.AIR) {
            if (!fallbackToAir) {
                return;
            }
            targetBlock = Blocks.AIR;
        }

        BlockState oldState = world.getBlockState(pos);
        BlockState newState = copyCommonProperties(oldState, targetBlock.defaultBlockState());
        world.setBlock(pos, newState, 3);

        if (updatePaneConnections && targetBlock != Blocks.AIR) {
            updatePaneConnection(world, pos, pos.east(), "east");
            updatePaneConnection(world, pos, pos.west(), "west");
            updatePaneConnection(world, pos, pos.south(), "south");
            updatePaneConnection(world, pos, pos.north(), "north");
        }
    }

    private static void updatePaneConnection(LevelAccessor world, BlockPos pos, BlockPos neighborPos, String propName) {
        if (world.getBlockState(neighborPos).canOcclude()) {
            BlockState current = world.getBlockState(pos);
            Property<?> prop = current.getBlock().getStateDefinition().getProperty(propName);
            if (prop instanceof BooleanProperty boolProp && !current.getValue(boolProp)) {
                world.setBlock(pos, current.setValue(boolProp, true), 3);
            }
        }
    }

    /**
     * 修复折跃打火石右键方块逻辑：
     * 补全服务端守卫、校验上方目标格可替换且非不可破坏/容器方块，并安全扣除耐久。
     */
    public static void handleWarpAndSteelUse(
            LevelAccessor world, double x, double y, double z, @Nullable Entity entity, ItemStack itemstack) {
        if (world == null || world.isClientSide() || entity == null || itemstack == null) {
            return;
        }
        BlockPos abovePos = BlockPos.containing(x, y + 1.0, z);
        BlockState existing = world.getBlockState(abovePos);

        // 破坏防护：禁止覆盖非可替换方块、基岩等不可破坏方块及任何含 BlockEntity 的容器
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.PROTECT_UNBREAKABLE_AND_CONTAINERS, true)) {
            if (!existing.isAir() && !existing.canBeReplaced()) {
                return;
            }
            if (existing.getDestroySpeed(world, abovePos) < 0.0F || world.getBlockEntity(abovePos) != null) {
                return;
            }
        }

        // 保留原模组火焰可存活支撑校验
        BlockState fireBase = Blocks.FIRE.defaultBlockState();
        if (!canFireSurviveWithFace(world, abovePos, fireBase, "up")
                || !canFireSurviveWithFace(world, abovePos, fireBase, "north")
                || !canFireSurviveWithFace(world, abovePos, fireBase, "south")
                || !canFireSurviveWithFace(world, abovePos, fireBase, "east")
                || !canFireSurviveWithFace(world, abovePos, fireBase, "west")) {
            return;
        }

        BlockState umburnFire = copyCommonProperties(existing, MidnightlurkerModBlocks.UMBURN_FIRE.get().defaultBlockState());
        world.setBlock(abovePos, umburnFire, 3);

        if (world instanceof Level level) {
            SoundEvent customSound = ForgeRegistries.SOUND_EVENTS.getValue(WARP_AND_STEEL_SOUND_ID);
            if (customSound != null) {
                float pitch1 = (float) Mth.nextDouble(level.random, 0.7, 0.8);
                level.playSound(null, abovePos, customSound, SoundSource.BLOCKS, 0.5F, pitch1);
            }
            float pitch2 = (float) Mth.nextDouble(level.random, 0.8, 1.0);
            level.playSound(null, abovePos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0F, pitch2);
        }

        if (entity instanceof LivingEntity living && !isCreativeOrSpectator(living)) {
            InteractionHand hand = living.getOffhandItem() == itemstack ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            itemstack.hurtAndBreak(1, living, e -> e.broadcastBreakEvent(hand));
        }
    }

    private static boolean canFireSurviveWithFace(LevelAccessor world, BlockPos pos, BlockState fireBase, String faceName) {
        Property<?> prop = Blocks.FIRE.getStateDefinition().getProperty(faceName);
        BlockState checkState = prop instanceof BooleanProperty boolProp ? fireBase.setValue(boolProp, false) : fireBase;
        return checkState.canSurvive(world, pos);
    }

    /**
     * 修复原版空花盆右键插入模组花草/树苗逻辑：
     * 仅在服务端执行，直接消耗当前交互主手栈，不再扫描整个背包错扣物品。
     */
    public static void handleFlowerPotInsert(
            @Nullable Event event, LevelAccessor world, double x, double y, double z, @Nullable Entity entity) {
        if (world == null || !(entity instanceof LivingEntity living)) {
            return;
        }
        BlockPos pos = BlockPos.containing(x, y, z);
        if (world.getBlockState(pos).getBlock() != Blocks.FLOWER_POT) {
            return;
        }
        ItemStack mainHand = living.getMainHandItem();
        if (mainHand.isEmpty()) {
            return;
        }
        Block targetPot = resolvePottedBlock(mainHand.getItem());
        if (targetPot == null) {
            return;
        }

        if (event instanceof PlayerInteractEvent.RightClickBlock rightClickEvent) {
            rightClickEvent.setCancellationResult(InteractionResult.sidedSuccess(world.isClientSide()));
            rightClickEvent.setCanceled(true);
        }
        if (world.isClientSide()) {
            return;
        }

        world.setBlock(pos, targetPot.defaultBlockState(), 3);
        if (!isCreativeOrSpectator(living)) {
            mainHand.shrink(1);
        }
    }

    @Nullable
    private static Block resolvePottedBlock(Item item) {
        if (item == MidnightlurkerModBlocks.UMBRAL_OAK_SAPLING.get().asItem()) {
            return MidnightlurkerModBlocks.UMBRAL_OAK_SAPLING_FLOWER_POT.get();
        }
        if (item == MidnightlurkerModBlocks.HOWLING_WILLOW_SAPLING.get().asItem()) {
            return MidnightlurkerModBlocks.HOWLING_WILLOW_SAPLING_FLOWER_POT.get();
        }
        if (item == MidnightlurkerModBlocks.LEFANG.get().asItem()) {
            return MidnightlurkerModBlocks.LEFANG_FLOWER_POT.get();
        }
        if (item == MidnightlurkerModBlocks.EYERIS.get().asItem()) {
            return MidnightlurkerModBlocks.EYERIS_FLOWER_POT.get();
        }
        if (item == MidnightlurkerModBlocks.UMBRALION.get().asItem()) {
            return MidnightlurkerModBlocks.UMBRALION_FLOWER_POT.get();
        }
        if (item == MidnightlurkerModBlocks.GLOOMY_TULIP.get().asItem()) {
            return MidnightlurkerModBlocks.GLOOMY_TULIP_FLOWER_POT.get();
        }
        if (item == MidnightlurkerModBlocks.DARK_FLOWER.get().asItem()) {
            return MidnightlurkerModBlocks.DARK_FLOWER_FLOWER_POT.get();
        }
        return null;
    }

    /**
     * 安全读取便携残页的共享 NBT：仅当存在 CompoundTag 类型的 Inventory 键时才反序列化，彻底根除铁砧重命名 NPE。
     */
    public static void safeReadTornPageShareTag(ItemStack stack, @Nullable CompoundTag nbt) {
        stack.setTag(nbt);
        if (nbt != null && nbt.contains("Inventory", Tag.TAG_COMPOUND)) {
            CompoundTag invTag = nbt.getCompound("Inventory");
            stack.getCapability(ForgeCapabilities.ITEM_HANDLER, null).ifPresent(cap -> {
                if (cap instanceof ItemStackHandler handler) {
                    handler.deserializeNBT(invTag);
                }
            });
        }
    }

    /**
     * 安全获取便携残页的共享 NBT：绝不对无标签干净物品调用 getOrCreateTag()，避免 MCR-22 空白 NBT 污染。
     */
    @Nullable
    public static CompoundTag safeGetTornPageShareTag(ItemStack stack) {
        CompoundTag existing = stack.getTag();
        if (existing == null) {
            return null;
        }
        CompoundTag copy = existing.copy();
        stack.getCapability(ForgeCapabilities.ITEM_HANDLER, null).ifPresent(cap -> {
            if (cap instanceof ItemStackHandler handler && handler.getSlots() > 0) {
                copy.put("Inventory", handler.serializeNBT());
            }
        });
        return copy;
    }

    /**
     * 包装便携残页打开界面时的 MenuProvider，将硬编码英文标题替换为对应物品的可翻译键。
     */
    public static MenuProvider wrapTornPageMenuProvider(Item item, MenuProvider delegate) {
        if (delegate == null) {
            return null;
        }
        final Component translatableTitle = Component.translatable(item.getDescriptionId());
        return new MenuProvider() {
            @Override
            public Component getDisplayName() {
                return translatableTitle;
            }

            @Nullable
            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
                return delegate.createMenu(containerId, inventory, player);
            }
        };
    }

    /**
     * 安全实现虚空玛瑙 3x3 连锁挖掘（镐/斧/铲共用）：
     * 仅服务端执行、防递归重入、跳过硬度 < 0 的不可破坏方块与含 BlockEntity 的容器、
     * 校验挖掘等级，并通过 ServerPlayerGameMode#destroyBlock 完整触发领地 BreakEvent、耐久消耗与时运/精准采集掉落。
     */
    public static void handleVoidOnyxAreaMine(
            LevelAccessor world, double x, double y, double z, @Nullable Entity entity, TagKey<Block> mineableTag) {
        if (world == null || world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!(entity instanceof ServerPlayer player) || player.isCreative() || !player.isShiftKeyDown()) {
            return;
        }
        if (Boolean.TRUE.equals(AREA_MINING_GUARD.get())) {
            return;
        }
        ItemStack tool = player.getMainHandItem();
        if (tool.isEmpty()) {
            return;
        }

        boolean protectContainers = MidnightLurkerBugFixConfig.getBool(
                MidnightLurkerBugFixConfig.PROTECT_UNBREAKABLE_AND_CONTAINERS, true);
        int cx = Mth.floor(x);
        int cy = Mth.floor(y);
        int cz = Mth.floor(z);
        float pitch = player.getXRot();
        Direction.Axis horizontalAxis = player.getDirection().getAxis();

        AREA_MINING_GUARD.set(Boolean.TRUE);
        try {
            for (int i = -1; i <= 1; i++) {
                for (int j = -1; j <= 1; j++) {
                    if (i == 0 && j == 0) {
                        continue;
                    }
                    if (player.getMainHandItem().isEmpty()) {
                        return;
                    }
                    BlockPos targetPos;
                    if (pitch > 40.0F || pitch < -40.0F) {
                        targetPos = new BlockPos(cx + i, cy, cz + j);
                    } else if (horizontalAxis == Direction.Axis.Z) {
                        targetPos = new BlockPos(cx + i, cy + j, cz);
                    } else if (horizontalAxis == Direction.Axis.X) {
                        targetPos = new BlockPos(cx, cy + j, cz + i);
                    } else {
                        continue;
                    }

                    if (!serverLevel.isLoaded(targetPos)) {
                        continue;
                    }
                    BlockState state = serverLevel.getBlockState(targetPos);
                    if (state.isAir() || !state.is(mineableTag)) {
                        continue;
                    }
                    if (protectContainers) {
                        if (state.getDestroySpeed(serverLevel, targetPos) < 0.0F) {
                            continue;
                        }
                        if (serverLevel.getBlockEntity(targetPos) != null) {
                            continue;
                        }
                    }
                    if (!ForgeHooks.isCorrectToolForDrops(state, player)) {
                        continue;
                    }
                    player.gameMode.destroyBlock(targetPos);
                }
            }
        } finally {
            AREA_MINING_GUARD.set(Boolean.FALSE);
        }
    }

    /**
     * 修复虚空玛瑙镰刀破坏作物额外掉落逻辑：
     * 1. 仅服务端执行；
     * 2. 校验作物成熟度，杜绝未成熟作物无限复制；
     * 3. 循环外预抽随机次数一次，修复 MCR-54；
     * 4. 通过合法掉落物替代硬编码 new ItemStack(Blocks.WHEAT)，修复 MCR-40 空物品实体。
     */
    public static void handleVoidOnyxScytheDrop(
            LevelAccessor world, double x, double y, double z, @Nullable BlockState blockstate) {
        if (world == null || world.isClientSide() || !(world instanceof ServerLevel serverLevel) || blockstate == null) {
            return;
        }
        Block block = blockstate.getBlock();
        boolean isWheat = block == Blocks.WHEAT;
        boolean isSupportedCrop = isWheat
                || blockstate.is(BlockTags.CROPS)
                || blockstate.is(FORGE_CROPS_TAG)
                || block == Blocks.NETHER_WART
                || block == Blocks.SUGAR_CANE
                || block == Blocks.SWEET_BERRY_BUSH
                || block == Blocks.CAVE_VINES_PLANT
                || block == Blocks.CHORUS_FLOWER
                || block == Blocks.WARPED_FUNGUS
                || block == Blocks.CRIMSON_FUNGUS
                || block == Blocks.BROWN_MUSHROOM
                || block == Blocks.RED_MUSHROOM;
        if (!isSupportedCrop) {
            return;
        }

        // 未成熟作物不触发额外掉落，防止原地重复种植收割无限刷物
        if (block instanceof CropBlock crop && !crop.isMaxAge(blockstate)) {
            return;
        }
        if (block instanceof NetherWartBlock && blockstate.getValue(NetherWartBlock.AGE) < NetherWartBlock.MAX_AGE) {
            return;
        }
        if (block instanceof SweetBerryBushBlock && blockstate.getValue(SweetBerryBushBlock.AGE) < 2) {
            return;
        }

        if (serverLevel.random.nextDouble() >= 0.4) {
            return;
        }

        double dropX = x + 0.5;
        double dropY = y + 0.5;
        double dropZ = z + 0.5;

        if (isWheat) {
            int bonusCount = Mth.nextInt(serverLevel.random, 4, 6);
            spawnMergedItemDrop(serverLevel, dropX, dropY, dropZ, new ItemStack(Items.WHEAT, bonusCount));
            return;
        }

        // 优先查询方块标准战利品表获取有效非空掉落物，再按预抽次数合并掉落
        int bonusCount = Mth.nextInt(serverLevel.random, 1, 6);
        BlockPos pos = BlockPos.containing(x, y, z);
        List<ItemStack> standardDrops = Block.getDrops(blockstate, serverLevel, pos, null);
        ItemStack template = ItemStack.EMPTY;
        for (ItemStack candidate : standardDrops) {
            if (!candidate.isEmpty()) {
                template = candidate;
                break;
            }
        }
        if (template.isEmpty()) {
            Item asItem = block.asItem();
            if (asItem == Items.AIR) {
                return;
            }
            template = new ItemStack(asItem);
        }
        ItemStack bonusStack = template.copy();
        bonusStack.setCount(Math.min(bonusCount, bonusStack.getMaxStackSize()));
        spawnMergedItemDrop(serverLevel, dropX, dropY, dropZ, bonusStack);
    }

    private static void spawnMergedItemDrop(ServerLevel level, double x, double y, double z, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        ItemEntity drop = new ItemEntity(level, x, y, z, stack);
        drop.setPickUpDelay(10);
        level.addFreshEntity(drop);
    }

    /**
     * 修复虚空玛瑙镐右键投掷逻辑：
     * 1. 仅服务端执行，消除客户端鬼物品；
     * 2. 校验玩家是否已有存活中的飞出镐投射物，禁止连扔两把导致第一把状态被单槽变量覆写吞没；
     * 3. 校验对应手槽确实持有虚空玛瑙镐，并添加短冷却防止同 tick 连点。
     */
    public static void handleVoidOnyxPickaxeThrow(
            LevelAccessor world, double x, double y, double z, @Nullable Entity entity) {
        if (world == null || world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!(entity instanceof LivingEntity living)) {
            return;
        }

        Item pickaxeItem = MidnightlurkerModItems.VOID_ONYX_PICKAXE.get();
        InteractionHand usedHand = null;
        if (living.getMainHandItem().getItem() == pickaxeItem) {
            usedHand = InteractionHand.MAIN_HAND;
        } else if (living.getOffhandItem().getItem() == pickaxeItem) {
            usedHand = InteractionHand.OFF_HAND;
        }
        if (usedHand == null) {
            return;
        }

        // 若该玩家已有一把虚空玛瑙镐投射物正在飞行中，禁止再次投掷以免覆盖 VoidOnyxPickaxeThrown 吞物
        UUID ownerUuid = living.getUUID();
        UUID existingProjUuid = ACTIVE_THROWN_PICKAXES.get(ownerUuid);
        if (existingProjUuid != null) {
            Entity existingProj = serverLevel.getEntity(existingProjUuid);
            if (existingProj != null && existingProj.isAlive()) {
                return;
            }
            ACTIVE_THROWN_PICKAXES.remove(ownerUuid, existingProjUuid);
        }

        ItemStack thrownCopy = living.getItemInHand(usedHand).copy();
        BlockPos spawnPos = BlockPos.containing(x, y + living.getBbHeight() - (living.getBbHeight() / 4.0F), z);
        EntityType<?> projType = MidnightlurkerModEntities.VOID_ONYX_PICKAXE_PROJECTILE.get();
        Entity entityToSpawn = projType.spawn(serverLevel, spawnPos, MobSpawnType.MOB_SUMMONED);
        if (entityToSpawn == null) {
            return;
        }

        entityToSpawn.setYRot(living.getYRot());
        entityToSpawn.setYBodyRot(living.getYRot());
        entityToSpawn.setYHeadRot(living.getYRot());
        entityToSpawn.setXRot(living.getXRot());
        entityToSpawn.setDeltaMovement(0.0, 0.0, 0.0);
        ACTIVE_THROWN_PICKAXES.put(ownerUuid, entityToSpawn.getUUID());

        serverLevel.playSound(null, spawnPos, SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 0.7F, 1.2F);

        living.getCapability(MidnightlurkerModVariables.PLAYER_VARIABLES).ifPresent(capability -> {
            capability.VoidOnyxPickaxeThrown = thrownCopy;
            capability.markSyncDirty();
        });

        living.setItemInHand(usedHand, ItemStack.EMPTY);
        if (living instanceof Player player) {
            player.getInventory().setChanged();
            player.getCooldowns().addCooldown(pickaxeItem, 10);
        }
    }

    /**
     * 修复粘稠虚空珍珠背包 tick 名称匹配逻辑：
     * 用物品注册实例替代硬编码英文显示名匹配，并使用可翻译键设置脱水名称，修复非英文环境失效问题。
     */
    public static void handleViscousVoidPearlTick(@Nullable ItemStack itemstack) {
        if (itemstack == null || itemstack.isEmpty()) {
            return;
        }
        if (itemstack.getItem() == MidnightlurkerModItems.VISCOUS_VOID_PEARL.get()
                && itemstack.isDamaged()
                && itemstack.getDamageValue() >= 61
                && !itemstack.hasCustomHoverName()) {
            itemstack.setHoverName(Component.translatable("item.midnightlurker.dehydrated_void_pearl"));
        }
    }

    /**
     * 跨方块状态复制所有名称与类型均兼容的 BlockState 属性。
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static BlockState copyCommonProperties(BlockState source, BlockState target) {
        BlockState result = target;
        for (Map.Entry<Property<?>, Comparable<?>> entry : source.getValues().entrySet()) {
            Property targetProp = result.getBlock().getStateDefinition().getProperty(entry.getKey().getName());
            if (targetProp != null && result.hasProperty(targetProp)) {
                try {
                    result = result.setValue(targetProp, (Comparable) entry.getValue());
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
        return result;
    }

    /**
     * 双端安全判断实体是否处于创造或旁观模式（完全避免 MCR-03 客户端类引用）。
     */
    public static boolean isCreativeOrSpectator(@Nullable Entity entity) {
        if (entity instanceof Player player) {
            return player.isCreative() || player.isSpectator();
        }
        return false;
    }
}
