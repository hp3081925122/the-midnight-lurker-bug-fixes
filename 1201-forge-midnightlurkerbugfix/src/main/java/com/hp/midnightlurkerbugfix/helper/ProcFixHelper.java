package com.hp.midnightlurkerbugfix.helper;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixMod;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.mcreator.midnightlurker.configuration.LurkerConfigConfiguration;
import net.mcreator.midnightlurker.entity.DestroytexEntity;
import net.mcreator.midnightlurker.entity.MidnightLurkerBossEntity;
import net.mcreator.midnightlurker.entity.MidnightLurkerBossFinalFormEntity;
import net.mcreator.midnightlurker.entity.MidnightLurkerBossFinalFormHeartHitboxEntity;
import net.mcreator.midnightlurker.entity.MidnightLurkerBossLightningSummonerEntity;
import net.mcreator.midnightlurker.entity.MidnightLurkerEntity;
import net.mcreator.midnightlurker.entity.VoidMissileProjectileEntity;
import net.mcreator.midnightlurker.entity.VoidOnyxPickaxeProjectileEntity;
import net.mcreator.midnightlurker.entity.VoidScytheProjectileEntity;
import net.mcreator.midnightlurker.entity.VoidSlashProjectileEntity;
import net.mcreator.midnightlurker.init.MidnightlurkerModBlocks;
import net.mcreator.midnightlurker.init.MidnightlurkerModParticleTypes;
import net.mcreator.midnightlurker.network.MidnightlurkerModVariables;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.piston.MovingPistonBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.piston.PistonHeadBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * 服务端与通用过程修复工具类。
 * 严格禁止导入任何 net.minecraft.client.* 类，确保物理专用服零类加载崩溃风险。
 */
public final class ProcFixHelper {
    public static final ResourceKey<Level> THE_VOID_KEY =
            ResourceKey.create(Registries.DIMENSION, new ResourceLocation("midnightlurker", "the_void"));
    public static final ResourceLocation BOSS_LURKER_DAMAGE =
            new ResourceLocation("midnightlurker", "boss_lurker");
    public static final ResourceLocation PORTAL_GATEWAY_VOID =
            new ResourceLocation("midnightlurker", "portal_gateway_void");
    public static final ResourceLocation PORTAL_PLATE_VOID =
            new ResourceLocation("midnightlurker", "portal_plate_void");

    // 火把扫描节流表：记录粗粒度区域桶最近一次扫描的世界刻
    private static final Map<Long, Long> TORCH_SCAN_COOLDOWN = new ConcurrentHashMap<>();
    // 非玩家实体传送门边缘防重入冷却表
    private static final Map<UUID, Long> GATEWAY_ENTITY_COOLDOWN = new ConcurrentHashMap<>();
    // 玩家周期性扫描节流缓存
    private static final Map<UUID, Long> PLAYER_LAST_SCAN_TICK = new ConcurrentHashMap<>();
    // InsanityStageTimerProcedure 当前执行线程的玩家上下文
    private static final ThreadLocal<Entity> CURRENT_INSANITY_ENTITY = new ThreadLocal<>();

    static {
        MidnightLurkerBugFixMod.registerServerStopHook(ProcFixHelper::clearServerCaches);
    }

    private ProcFixHelper() {
    }

    /**
     * 停服时清空所有服务端缓存表，防止跨存档残留与内存泄漏。
     */
    public static void clearServerCaches() {
        TORCH_SCAN_COOLDOWN.clear();
        GATEWAY_ENTITY_COOLDOWN.clear();
        PLAYER_LAST_SCAN_TICK.clear();
    }

    public static boolean isTpsFixEnabled() {
        return MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_TPS_HOTSPOTS, true);
    }

    public static boolean isMultiplayerFixEnabled() {
        return MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_MULTIPLAYER_STOPSOUND_AND_SHADER, true);
    }

    public static boolean isTorchFixEnabled() {
        return MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_TORCH_CONFIG_AND_THROTTLE, true);
    }

    public static boolean shouldRespectMobGriefing() {
        return MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.RESPECT_MOB_GRIEFING, true);
    }

    public static boolean shouldProtectUnbreakableAndContainers() {
        return MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.PROTECT_UNBREAKABLE_AND_CONTAINERS, true);
    }

    public static int getScanThrottleTicks() {
        return Math.max(1, MidnightLurkerBugFixConfig.getInt(MidnightLurkerBugFixConfig.SCAN_THROTTLE_TICKS, 10));
    }

    public static double getMaxScanRadius() {
        return Math.max(24, MidnightLurkerBugFixConfig.getInt(MidnightLurkerBugFixConfig.MAX_ENTITY_SCAN_RADIUS, 96));
    }

    public static double clampScanRadius(double originalRadius) {
        if (!isTpsFixEnabled()) {
            return originalRadius;
        }
        return Math.min(originalRadius, getMaxScanRadius());
    }

    /**
     * 判断火把熄灭或闪烁配置是否开启。
     */
    public static boolean isLurkerConfigEnabled(boolean extinguishMode) {
        try {
            Boolean val = extinguishMode
                    ? LurkerConfigConfiguration.LURKER_EXTINGUISH_TORCHES.get()
                    : LurkerConfigConfiguration.LURKER_FLICKER_TORCHES.get();
            return Boolean.TRUE.equals(val);
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * 双端安全获取实体游戏模式，零客户端类引用，彻底杜绝专用服崩溃与连接空指针。
     */
    public static GameType getEntityGameTypeSafe(Entity entity) {
        if (entity instanceof ServerPlayer serverPlayer) {
            return serverPlayer.gameMode.getGameModeForPlayer();
        }
        if (entity instanceof Player player) {
            if (player.isSpectator()) {
                return GameType.SPECTATOR;
            }
            if (player.isCreative()) {
                return GameType.CREATIVE;
            }
            return GameType.SURVIVAL;
        }
        return null;
    }

    /**
     * 仅服务端检测指定玩家是否已拥有某配方，彻底移除 LocalPlayer 客户端依赖。
     */
    public static boolean hasServerRecipeSafe(Entity entity, ResourceLocation recipe) {
        if (recipe != null && entity instanceof ServerPlayer serverPlayer) {
            return serverPlayer.getRecipeBook().contains(recipe);
        }
        return false;
    }

    /**
     * 按需续期药水效果，避免每刻重复发包制造同步风暴。
     */
    public static void refreshEffectIfNeeded(LivingEntity entity, MobEffect effect, int duration, int amplifier, int renewThreshold) {
        if (entity == null || effect == null || entity.level().isClientSide()) {
            return;
        }
        MobEffectInstance current = entity.getEffect(effect);
        if (current == null || current.getAmplifier() < amplifier || current.getDuration() <= renewThreshold) {
            entity.addEffect(new MobEffectInstance(effect, duration, amplifier, false, false));
        }
    }

    /**
     * 安全授予原版或模组进度，目标进度被整合包删除或禁用时不抛空指针。
     */
    public static void grantAdvancementSafe(ServerPlayer player, ResourceLocation advancementId) {
        if (player == null || advancementId == null || player.server == null) {
            return;
        }
        Advancement adv = player.server.getAdvancements().getAdvancement(advancementId);
        if (adv == null) {
            return;
        }
        AdvancementProgress progress = player.getAdvancements().getOrStartProgress(adv);
        if (!progress.isDone()) {
            for (String criteria : progress.getRemainingCriteria()) {
                player.getAdvancements().award(adv, criteria);
            }
        }
    }

    /**
     * 判断玩家是否已经完成某进度，进度不存在时返回 true 以避免无意义的重复授予尝试。
     */
    public static boolean hasAdvancementOrMissing(ServerPlayer player, ResourceLocation advancementId) {
        if (player == null || advancementId == null || player.server == null) {
            return true;
        }
        Advancement adv = player.server.getAdvancements().getAdvancement(advancementId);
        if (adv == null) {
            return true;
        }
        return player.getAdvancements().getOrStartProgress(adv).isDone();
    }

    /**
     * 向单个服务端玩家定向发送原版停止音效数据包。
     */
    public static void stopSoundForPlayer(ServerPlayer player, SoundSource source, ResourceLocation soundId) {
        if (player != null && player.connection != null) {
            player.connection.send(new ClientboundStopSoundPacket(soundId, source));
        }
    }

    /**
     * 拦截 /stopsound @a 命令字符串并改发定向停音包。
     * 若未命中 stopsound @a 或关闭了联机隔离配置，则回退执行原始命令。
     */
    public static int interceptStopsoundCommand(CommandSourceStack sourceStack, String command, Entity preferredTarget, double maxRange) {
        if (sourceStack == null || command == null) {
            return 0;
        }
        if (isMultiplayerFixEnabled()) {
            String trimmed = command.trim();
            if (trimmed.startsWith("/")) {
                trimmed = trimmed.substring(1).trim();
            }
            if (trimmed.startsWith("stopsound @a")) {
                String[] parts = trimmed.split("\\s+");
                SoundSource soundSource = null;
                ResourceLocation soundId = null;
                if (parts.length >= 3 && !"*".equals(parts[2])) {
                    soundSource = parseSoundSource(parts[2]);
                }
                if (parts.length >= 4) {
                    soundId = ResourceLocation.tryParse(parts[3]);
                }
                if (preferredTarget instanceof ServerPlayer directPlayer) {
                    stopSoundForPlayer(directPlayer, soundSource, soundId);
                    return 1;
                }
                ServerLevel level = sourceStack.getLevel();
                Vec3 origin = sourceStack.getPosition();
                double rangeSq = maxRange > 0.0 ? maxRange * maxRange : 160.0 * 160.0;
                if (level != null) {
                    for (ServerPlayer sp : level.players()) {
                        if (sp.distanceToSqr(origin) <= rangeSq) {
                            stopSoundForPlayer(sp, soundSource, soundId);
                        }
                    }
                }
                return 1;
            }
        }
        MinecraftServer server = sourceStack.getServer();
        if (server == null) {
            return 0;
        }
        return server.getCommands().performPrefixedCommand(sourceStack, command);
    }

    private static SoundSource parseSoundSource(String name) {
        for (SoundSource s : SoundSource.values()) {
            if (s.getName().equalsIgnoreCase(name)) {
                return s;
            }
        }
        return null;
    }

    /**
     * 标准跨维传送实现，不发送伪造的终末之诗数据包，避免客户端黑屏与数据不同步。
     */
    public static void teleportPlayerToDimension(ServerPlayer player, ResourceKey<Level> targetDim, double x, double y, double z) {
        if (player == null || targetDim == null || player.level().isClientSide()) {
            return;
        }
        if (player.level().dimension().equals(targetDim) || player.server == null) {
            return;
        }
        ServerLevel nextLevel = player.server.getLevel(targetDim);
        if (nextLevel == null) {
            return;
        }
        player.teleportTo(nextLevel, x, y, z, player.getYRot(), player.getXRot());
    }

    /**
     * 检查世界游戏规则是否允许生物破坏或篡改方块。
     */
    public static boolean isMobGriefingAllowed(LevelAccessor world) {
        if (world == null || world.isClientSide()) {
            return false;
        }
        if (!shouldRespectMobGriefing()) {
            return true;
        }
        if (world instanceof Level level) {
            return level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
        }
        return true;
    }

    /**
     * 校验某坐标方块是否允许被潜伏者破坏或替换为再生占位块。
     * 跳过未加载区块、空气、不可破坏块（基岩/命令方块/传送门框）以及含方块实体的容器方块。
     */
    public static boolean canMobDestroyOrReplaceBlock(LevelAccessor world, BlockPos pos) {
        if (!isMobGriefingAllowed(world) || pos == null) {
            return false;
        }
        if (world instanceof Level level && !level.hasChunkAt(pos)) {
            return false;
        }
        BlockState state = world.getBlockState(pos);
        if (state.isAir()) {
            return false;
        }
        if (shouldProtectUnbreakableAndContainers()) {
            if (state.getDestroySpeed(world, pos) < 0.0F) {
                return false;
            }
            if (state.is(BlockTags.WITHER_IMMUNE)) {
                return false;
            }
            if (state.hasBlockEntity()) {
                return false;
            }
        }
        return true;
    }

    /**
     * 校验方块是否允许被旋转朝向或轴向，保护容器与多方块结构不被撕裂。
     */
    public static boolean canSafelyRotateBlock(LevelAccessor world, BlockPos pos) {
        if (!canMobDestroyOrReplaceBlock(world, pos)) {
            return false;
        }
        BlockState state = world.getBlockState(pos);
        Block block = state.getBlock();
        if (block instanceof BedBlock
                || block instanceof DoorBlock
                || block instanceof ChestBlock
                || block instanceof DoublePlantBlock
                || block instanceof PistonBaseBlock
                || block instanceof PistonHeadBlock
                || block instanceof MovingPistonBlock) {
            return false;
        }
        return true;
    }

    /**
     * 安全执行潜伏者熄灭或闪烁火把逻辑。
     * 强制校验配置开关、mobGriefing、区域冷却节流、仅扫描已加载区块并限制扫描半径。
     */
    public static void executeTorchAction(LevelAccessor world, double x, double y, double z, boolean extinguishPermanent) {
        if (world == null || world.isClientSide()) {
            return;
        }
        if (!isLurkerConfigEnabled(extinguishPermanent)) {
            return;
        }
        if (!isMobGriefingAllowed(world)) {
            return;
        }
        if (!(world instanceof ServerLevel serverLevel)) {
            return;
        }

        int cooldown = Math.max(1, MidnightLurkerBugFixConfig.getInt(MidnightLurkerBugFixConfig.TORCH_SCAN_COOLDOWN_TICKS, 40));
        long gameTime = serverLevel.getGameTime();
        int bx = Mth.floor(x) >> 3;
        int by = Mth.floor(y) >> 3;
        int bz = Mth.floor(z) >> 3;
        long bucketKey = BlockPos.asLong(bx, by, bz) ^ (extinguishPermanent ? 0x5A5A5A5AL : 0L);
        Long lastTick = TORCH_SCAN_COOLDOWN.get(bucketKey);
        if (lastTick != null && (gameTime - lastTick) < cooldown && gameTime >= lastTick) {
            return;
        }
        if (TORCH_SCAN_COOLDOWN.size() > 2048) {
            TORCH_SCAN_COOLDOWN.clear();
        }
        TORCH_SCAN_COOLDOWN.put(bucketKey, gameTime);

        int radius = Math.max(2, Math.min(16, MidnightLurkerBugFixConfig.getInt(MidnightLurkerBugFixConfig.TORCH_SCAN_RADIUS, 8)));
        int verticalRadius = Math.min(radius, 6);
        int cx = Mth.floor(x);
        int cy = Mth.floor(y);
        int cz = Mth.floor(z);

        Block burntTorch = MidnightlurkerModBlocks.BURNTOUT_TORCH.get();
        Block burntLantern = MidnightlurkerModBlocks.BURNTOUT_LANTERN.get();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int dx = -radius; dx <= radius; dx++) {
            int tx = cx + dx;
            for (int dz = -radius; dz <= radius; dz++) {
                int tz = cz + dz;
                if (!serverLevel.hasChunkAt(cursor.set(tx, cy, tz))) {
                    continue;
                }
                for (int dy = -verticalRadius; dy <= verticalRadius; dy++) {
                    int ty = cy + dy;
                    cursor.set(tx, ty, tz);
                    BlockState state = serverLevel.getBlockState(cursor);
                    Block block = state.getBlock();
                    if (block != Blocks.TORCH
                            && block != Blocks.WALL_TORCH
                            && block != Blocks.SOUL_TORCH
                            && block != Blocks.SOUL_WALL_TORCH
                            && block != Blocks.LANTERN
                            && block != Blocks.SOUL_LANTERN) {
                        continue;
                    }
                    if (serverLevel.random.nextDouble() <= 0.9) {
                        continue;
                    }
                    replaceTorchOrLantern(serverLevel, cursor.immutable(), state, block, burntTorch, burntLantern, extinguishPermanent);
                }
            }
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void replaceTorchOrLantern(
            ServerLevel level,
            BlockPos pos,
            BlockState oldState,
            Block oldBlock,
            Block burntTorch,
            Block burntLantern,
            boolean permanent
    ) {
        if (oldBlock == Blocks.TORCH || oldBlock == Blocks.SOUL_TORCH) {
            BlockState next = burntTorch.defaultBlockState();
            Property<?> facingProp = next.getBlock().getStateDefinition().getProperty("facing");
            if (facingProp instanceof DirectionProperty dp && dp.getPossibleValues().contains(Direction.UP)) {
                next = next.setValue(dp, Direction.UP);
            } else {
                Property<?> axisProp = next.getBlock().getStateDefinition().getProperty("axis");
                if (axisProp instanceof EnumProperty ap && ap.getPossibleValues().contains(Direction.UP.getAxis())) {
                    next = next.setValue(ap, (Enum) Direction.UP.getAxis());
                }
            }
            if (oldBlock == Blocks.SOUL_TORCH) {
                next = setBoolProperty(next, "soulvariant", true);
            }
            if (permanent) {
                next = setBoolProperty(next, "permanent", true);
            }
            level.setBlock(pos, next, 3);
        } else if (oldBlock == Blocks.WALL_TORCH || oldBlock == Blocks.SOUL_WALL_TORCH) {
            BlockState next = copyMatchingProperties(oldState, burntTorch.defaultBlockState());
            if (oldBlock == Blocks.SOUL_WALL_TORCH) {
                next = setBoolProperty(next, "soulvariant", true);
            }
            if (permanent) {
                next = setBoolProperty(next, "permanent", true);
            }
            level.setBlock(pos, next, 3);
        } else if (oldBlock == Blocks.LANTERN || oldBlock == Blocks.SOUL_LANTERN) {
            BlockState next = burntLantern.defaultBlockState();
            Property<?> hangingProp = oldState.getBlock().getStateDefinition().getProperty("hanging");
            boolean hanging = hangingProp instanceof BooleanProperty bp && oldState.getValue(bp);
            if (hanging) {
                Property<?> bsProp = next.getBlock().getStateDefinition().getProperty("blockstate");
                if (bsProp instanceof IntegerProperty ip && ip.getPossibleValues().contains(1)) {
                    next = next.setValue(ip, 1);
                }
            }
            if (oldBlock == Blocks.SOUL_LANTERN) {
                next = setBoolProperty(next, "soulvariant", true);
            }
            if (permanent) {
                next = setBoolProperty(next, "permanent", true);
            }
            level.setBlock(pos, next, 3);
        }
    }

    private static BlockState setBoolProperty(BlockState state, String name, boolean value) {
        Property<?> prop = state.getBlock().getStateDefinition().getProperty(name);
        if (prop instanceof BooleanProperty bp) {
            return state.setValue(bp, value);
        }
        return state;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static BlockState copyMatchingProperties(BlockState source, BlockState target) {
        BlockState result = target;
        for (Map.Entry<Property<?>, Comparable<?>> entry : source.getValues().entrySet()) {
            Property targetProp = result.getBlock().getStateDefinition().getProperty(entry.getKey().getName());
            if (targetProp != null && result.hasProperty(targetProp)) {
                try {
                    result = result.setValue(targetProp, (Comparable) entry.getValue());
                } catch (Exception ignored) {
                }
            }
        }
        return result;
    }

    // 跨维前的事件可以被取消，只有玩家真正抵达后才允许建门或调整返程位置。
    public static void onPlayerChangedDimension(net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!isTpsFixEnabled() || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        if (event.getFrom().equals(Level.OVERWORLD) && event.getTo().equals(THE_VOID_KEY)) {
            ensureReturnGateway(level, player.blockPosition());
        } else if (event.getFrom().equals(THE_VOID_KEY) && event.getTo().equals(Level.OVERWORLD)) {
            Vec3 current = player.position();
            if (!canLand(level, player, current)) {
                Vec3 safe = findLanding(level, player, current);
                if (safe != null) {
                    player.teleportTo(safe.x, safe.y, safe.z);
                }
            }
        }
    }

    public static void ensureReturnGateway(ServerLevel level, BlockPos feet) {
        if ((Math.abs(feet.getX()) < 128 && Math.abs(feet.getZ()) < 128)
                || findLoadedVoidGateway(level, feet.getX(), feet.getY(), feet.getZ(), 16)) {
            return;
        }
        BlockPos origin = feet.offset(-1, -1, -1);
        level.getStructureManager().get(PORTAL_GATEWAY_VOID).ifPresent(template -> {
            if (canPlaceVoidTemplate(level, origin, template)) {
                placeVoidTemplate(level, origin, template);
            } else {
                MidnightLurkerBugFixMod.LOGGER.debug("Skipped obstructed void gateway at {}", origin);
            }
        });
    }

    public static boolean canPlaceVoidTemplate(ServerLevel level, BlockPos origin, StructureTemplate template) {
        var size = template.getSize();
        if (size.getX() < 1 || size.getY() < 1 || size.getZ() < 1) {
            return false;
        }
        BlockPos end = origin.offset(size.getX() - 1, size.getY() - 1, size.getZ() - 1);
        if (!level.isInWorldBounds(origin) || !level.isInWorldBounds(end)
                || !level.getWorldBorder().isWithinBounds(origin) || !level.getWorldBorder().isWithinBounds(end)) {
            return false;
        }
        // 两个模板的第一层均为黑曜石，允许复用既有底座，空气占位也不能清掉别人的方块。
        for (BlockPos pos : BlockPos.betweenClosed(origin, end)) {
            BlockState state = level.getBlockState(pos);
            if (!state.isAir() && !(pos.getY() == origin.getY() && state.is(Blocks.OBSIDIAN))) {
                return false;
            }
        }
        return true;
    }

    private static void placeVoidTemplate(ServerLevel level, BlockPos origin, StructureTemplate template) {
        template.placeInWorld(level, origin, origin,
                new StructurePlaceSettings().setRotation(Rotation.NONE).setMirror(Mirror.NONE).setIgnoreEntities(false),
                level.random, 3);
    }

    private static boolean hazard(BlockState state) {
        return !state.getFluidState().isEmpty() || state.is(BlockTags.FIRE) || state.is(BlockTags.CAMPFIRES)
                || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.CACTUS) || state.is(Blocks.POWDER_SNOW)
                || state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.WITHER_ROSE);
    }

    private static boolean hasRoom(ServerLevel level, ServerPlayer player, Vec3 point) {
        AABB box = player.getBoundingBox().move(point.x - player.getX(), point.y - player.getY(), point.z - player.getZ());
        BlockPos min = BlockPos.containing(box.minX, box.minY, box.minZ);
        BlockPos max = BlockPos.containing(box.maxX - 1.0E-6, box.maxY - 1.0E-6, box.maxZ - 1.0E-6);
        if (!level.isInWorldBounds(min.below()) || !level.isInWorldBounds(max)
                || !level.getWorldBorder().isWithinBounds(min) || !level.getWorldBorder().isWithinBounds(max)
                || !level.noCollision(player, box)) {
            return false;
        }
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            if (hazard(level.getBlockState(pos))) {
                return false;
            }
        }
        return true;
    }

    public static boolean canLand(ServerLevel level, ServerPlayer player, Vec3 point) {
        if (!hasRoom(level, player, point)) {
            return false;
        }
        BlockPos ground = BlockPos.containing(point.x, point.y, point.z).below();
        BlockState state = level.getBlockState(ground);
        return !hazard(state) && (state.isFaceSturdy(level, ground, Direction.UP)
                || state.is(MidnightlurkerModBlocks.VOID_GATEWAY_BLOCK.get()));
    }

    private static Vec3 findLanding(ServerLevel level, ServerPlayer player, Vec3 desired) {
        if (canLand(level, player, desired)) {
            return desired;
        }
        int x = Mth.floor(desired.x);
        int y = Mth.floor(desired.y);
        int z = Mth.floor(desired.z);
        for (int offset : new int[] {1, -1, 2, -2, -3, -4, -5}) {
            Vec3 candidate = new Vec3(x + 0.5, y + offset, z + 0.5);
            if (canLand(level, player, candidate)) {
                return candidate;
            }
        }
        for (int r = 0; r <= 2; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
                        continue;
                    }
                    int height = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + dx, z + dz);
                    Vec3 candidate = new Vec3(x + dx + 0.5, height, z + dz + 0.5);
                    if (canLand(level, player, candidate)) {
                        return candidate;
                    }
                }
            }
        }
        return null;
    }
    private static boolean findLoadedVoidGateway(ServerLevel level, int cx, int cy, int cz, int radius) {
        Block gatewayBlock = MidnightlurkerModBlocks.VOID_GATEWAY_BLOCK.get();
        int minY = Math.max(level.getMinBuildHeight(), cy - radius);
        int maxY = Math.min(level.getMaxBuildHeight() - 1, cy + radius);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx++) {
            int tx = cx + dx;
            for (int dz = -radius; dz <= radius; dz++) {
                int tz = cz + dz;
                if (!level.hasChunkAt(pos.set(tx, cy, tz))) {
                    continue;
                }
                for (int ty = minY; ty <= maxY; ty++) {
                    pos.set(tx, ty, tz);
                    if (level.getBlockState(pos).is(gatewayBlock)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * 安全处理虚空传送门方块碰撞逻辑。
     * 消除伪造 WIN_GAME 数据包、旧维度乱传、结构空模板缓存污染，并为非玩家实体添加传送冷却。
     */
    public static void handleVoidGatewayCollision(LevelAccessor world, double x, double y, double z, Entity entity) {
        if (entity == null || !(world instanceof ServerLevel currentLevel)) {
            return;
        }
        MinecraftServer server = currentLevel.getServer();
        Block gatewayBlock = MidnightlurkerModBlocks.VOID_GATEWAY_BLOCK.get();

        if (entity instanceof ServerPlayer player) {
            ResourceKey<Level> currentDim = player.level().dimension();
            if (currentDim.equals(Level.OVERWORLD)) {
                ServerLevel voidLevel = server.getLevel(THE_VOID_KEY);
                if (voidLevel != null) {
                    Vec3 dest = computeSafePortalDestination(voidLevel, player, x, y, z, gatewayBlock, true);
                    if (dest != null) {
                        teleportPlayerToDimension(player, THE_VOID_KEY, dest.x, dest.y, dest.z);
                        if (player.level() == voidLevel && voidLevel.isEmptyBlock(player.blockPosition().below())) {
                            BlockPos origin = player.blockPosition().offset(-1, -1, -1);
                            voidLevel.getStructureManager().get(PORTAL_PLATE_VOID).ifPresent(plate -> {
                                if (canPlaceVoidTemplate(voidLevel, origin, plate)) {
                                    placeVoidTemplate(voidLevel, origin, plate);
                                }
                            });
                        }
                    }
                }
                return;
            }

            if (currentDim.equals(THE_VOID_KEY)) {
                boolean bossActive = MidnightlurkerModVariables.MapVariables.get(currentLevel).MidnightLurkerBossFightActive;
                boolean outsideArenaRing = isInBossArenaLockRing(x, z);
                if (bossActive && outsideArenaRing) {
                    pushEntityOutOfGateway(currentLevel, x, y, z, player, gatewayBlock);
                    playGatewayRejectEffects(currentLevel, x, y, z);
                } else {
                    ServerLevel overworld = server.getLevel(Level.OVERWORLD);
                    if (overworld != null) {
                        Vec3 dest = computeSafePortalDestination(overworld, player, x, y, z, gatewayBlock, false);
                        if (dest != null) {
                            teleportPlayerToDimension(player, Level.OVERWORLD, dest.x, dest.y, dest.z);
                        }
                    }
                }
            }
        } else if (isRejectableNonPlayerEntity(entity)) {
            long now = currentLevel.getGameTime();
            Long lastTick = GATEWAY_ENTITY_COOLDOWN.get(entity.getUUID());
            if (lastTick != null && (now - lastTick) < 20L && now >= lastTick) {
                return;
            }
            if (GATEWAY_ENTITY_COOLDOWN.size() > 1024) {
                GATEWAY_ENTITY_COOLDOWN.clear();
            }
            GATEWAY_ENTITY_COOLDOWN.put(entity.getUUID(), now);
            entity.setPortalCooldown();
            pushEntityOutOfGateway(currentLevel, x, y, z, entity, gatewayBlock);
            playGatewayRejectEffects(currentLevel, x, y, z);
        }
    }

    private static boolean isInBossArenaLockRing(double x, double z) {
        return (x >= 78.0 && x <= 600.0 && z >= -600.0 && z <= 600.0)
                || (x <= -77.0 && x >= -600.0 && z >= -600.0 && z <= 600.0)
                || (z >= 78.0 && z <= 600.0 && x >= -600.0 && x <= 600.0)
                || (z <= -77.0 && z >= -600.0 && x >= -600.0 && x <= 600.0);
    }

    private static Vec3 computeSafePortalDestination(
            ServerLevel targetLevel,
            ServerPlayer player,
            double x,
            double y,
            double z,
            Block gatewayBlock,
            boolean placeVoidPlateIfEmpty
    ) {
        double destX = player.getX();
        double destY = player.getY();
        double destZ = player.getZ();

        int gx = Mth.floor(x);
        int gy = Mth.floor(y);
        int gz = Mth.floor(z);

        boolean c00 = targetLevel.getBlockState(new BlockPos(gx, gy, gz)).is(gatewayBlock);
        if (c00) {
            boolean px = targetLevel.getBlockState(new BlockPos(gx + 1, gy, gz)).is(gatewayBlock);
            boolean nx = targetLevel.getBlockState(new BlockPos(gx - 1, gy, gz)).is(gatewayBlock);
            boolean pz = targetLevel.getBlockState(new BlockPos(gx, gy, gz + 1)).is(gatewayBlock);
            boolean nz = targetLevel.getBlockState(new BlockPos(gx, gy, gz - 1)).is(gatewayBlock);
            if (px && pz) {
                destX -= 0.4;
                destY += 1.0;
            } else if (px && nz) {
                destY += 1.0;
                destZ += 0.4;
            } else if (nx && pz) {
                destY += 1.0;
                destZ -= 0.4;
            } else if (nx && nz) {
                destX += 0.4;
                destY += 1.0;
            }
        }

        Vec3 desired = new Vec3(destX, destY, destZ);
        if (canLand(targetLevel, player, desired)) {
            return desired;
        }
        if (placeVoidPlateIfEmpty && hasRoom(targetLevel, player, desired)
                && targetLevel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(destX), Mth.floor(destZ))
                <= targetLevel.getMinBuildHeight()) {
            BlockPos origin = BlockPos.containing(destX, destY, destZ).offset(-1, -1, -1);
            Optional<StructureTemplate> plate = targetLevel.getStructureManager().get(PORTAL_PLATE_VOID);
            if (plate.isPresent() && canPlaceVoidTemplate(targetLevel, origin, plate.get())) {
                return desired;
            }
        }
        return findLanding(targetLevel, player, desired);
    }

    private static void pushEntityOutOfGateway(ServerLevel level, double x, double y, double z, Entity entity, Block gatewayBlock) {
        int gx = Mth.floor(x);
        int gy = Mth.floor(y);
        int gz = Mth.floor(z);
        if (!level.getBlockState(new BlockPos(gx, gy, gz)).is(gatewayBlock)) {
            return;
        }
        boolean px = level.getBlockState(new BlockPos(gx + 1, gy, gz)).is(gatewayBlock);
        boolean nx = level.getBlockState(new BlockPos(gx - 1, gy, gz)).is(gatewayBlock);
        boolean pz = level.getBlockState(new BlockPos(gx, gy, gz + 1)).is(gatewayBlock);
        boolean nz = level.getBlockState(new BlockPos(gx, gy, gz - 1)).is(gatewayBlock);
        double tx = entity.getX();
        double ty = entity.getY() + 1.0;
        double tz = entity.getZ();
        if (px && pz) {
            tx -= 1.3;
        } else if (px && nz) {
            tz += 1.3;
        } else if (nx && pz) {
            tz -= 1.3;
        } else if (nx && nz) {
            tx += 1.3;
        } else {
            return;
        }
        entity.teleportTo(tx, ty, tz);
    }

    private static void playGatewayRejectEffects(ServerLevel level, double x, double y, double z) {
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("item.trident.thunder"));
        if (sound != null) {
            level.playSound(null, BlockPos.containing(x + 0.5, y + 0.5, z + 0.5), sound, SoundSource.BLOCKS, 1.0F, 0.8F);
        }
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, x + 0.5, y + 0.5, z + 0.5, 40, 0.3, 1.0, 0.3, 0.0);
    }

    private static boolean isRejectableNonPlayerEntity(Entity entity) {
        if (!(entity instanceof LivingEntity) || entity instanceof Player) {
            return false;
        }
        String cls = entity.getClass().getName();
        return !cls.startsWith("net.mcreator.midnightlurker.entity.");
    }

    /**
     * 高效几何 Boss 激光射线实现，替代原模组 50x50=5000 次全实体扫描与 2500 次发包。
     * 同时修复盾牌先 shrink 后 addCooldown、支持 ToolActions.SHIELD_BLOCK 与正面朝向判定，消除破盾后瞬秒溢出伤害。
     */
    public static void executeBossBlast(
            LevelAccessor world,
            Entity shooter,
            ParticleOptions particle,
            double baseRadius,
            double sideOffset,
            double forwardOffset,
            double heightRatio,
            boolean supportsParry
    ) {
        if (shooter == null || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        Vec3 look = shooter.getLookAngle();
        double len = look.length();
        if (len < 1.0E-5) {
            look = new Vec3(0.0, 0.0, 1.0);
        } else {
            look = look.scale(1.0 / len);
        }

        double maxDist = 30.0;
        double step = 0.6;
        double expandRate = 0.015;

        double startX = shooter.getX() - look.z * sideOffset + look.x * forwardOffset;
        double startY = shooter.getY() + shooter.getBbHeight() * heightRatio;
        double startZ = shooter.getZ() + look.x * sideOffset + look.z * forwardOffset;
        Vec3 startPos = new Vec3(startX, startY, startZ);

        // 计算与射线垂直的正交基向量用于正确绘制圆环粒子
        Vec3 refUp = Math.abs(look.y) > 0.95 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
        Vec3 right = look.cross(refUp).normalize();
        Vec3 up = right.cross(look).normalize();

        double actualDist = 0.0;
        int maxSteps = (int) (maxDist / step);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int i = 0; i < maxSteps; i++) {
            double d = i * step;
            double tx = startX + look.x * d;
            double ty = startY + look.y * d;
            double tz = startZ + look.z * d;
            cursor.set(Mth.floor(tx), Mth.floor(ty), Mth.floor(tz));
            if (serverLevel.hasChunkAt(cursor) && serverLevel.getBlockState(cursor).canOcclude()) {
                break;
            }
            actualDist = d;
            // 降密生成圆环粒子：每 2 步画 8 点，单次激光最多约 200 个粒子而非 2500 个包
            if ((i & 1) == 0 && d > 0.0) {
                double r = (baseRadius + expandRate) * Math.pow(d, 0.4);
                int ringPoints = 8;
                for (int j = 0; j < ringPoints; j++) {
                    double angle = (Math.PI * 2.0) * j / ringPoints;
                    double cos = Math.cos(angle) * r;
                    double sin = Math.sin(angle) * r;
                    double px = tx + right.x * cos + up.x * sin;
                    double py = ty + right.y * cos + up.y * sin;
                    double pz = tz + right.z * cos + up.z * sin;
                    serverLevel.sendParticles(particle, px, py, pz, 1, 0.0, 0.0, 0.0, 0.0);
                }
            }
        }

        if (actualDist <= 0.1) {
            return;
        }

        Vec3 endPos = startPos.add(look.scale(actualDist));
        double maxBeamRadius = (baseRadius + expandRate) * Math.pow(actualDist, 0.4) + 1.1;
        AABB queryBox = new AABB(startPos, endPos).inflate(maxBeamRadius);
        List<LivingEntity> candidates = serverLevel.getEntitiesOfClass(LivingEntity.class, queryBox, e -> e.isAlive() && e.isPickable());
        if (candidates.isEmpty()) {
            return;
        }

        DamageSource bossDamage = new DamageSource(
                serverLevel.registryAccess()
                        .registryOrThrow(Registries.DAMAGE_TYPE)
                        .getHolderOrThrow(ResourceKey.create(Registries.DAMAGE_TYPE, BOSS_LURKER_DAMAGE))
        );
        LivingEntity shooterTarget = shooter instanceof Mob mob ? mob.getTarget() : null;
        Set<UUID> hitOnce = new HashSet<>();

        for (LivingEntity target : candidates) {
            if (!hitOnce.add(target.getUUID())) {
                continue;
            }
            if (!isPointNearBeam(target, startPos, look, actualDist, baseRadius, expandRate)) {
                continue;
            }

            boolean isPlayerOrBossTarget = target instanceof Player
                    || (shooterTarget != null && shooterTarget.isAlive() && target == shooterTarget);

            if (!isPlayerOrBossTarget) {
                if (isBlastImmuneModEntity(target)) {
                    continue;
                }
                target.hurt(bossDamage, 10.0F);
                continue;
            }

            if (supportsParry) {
                int parriedTime = shooter instanceof MidnightLurkerBossEntity boss
                        ? boss.getEntityData().get(MidnightLurkerBossEntity.DATA_ParriedTime)
                        : 0;
                if (parriedTime != 0) {
                    continue;
                }
            }

            if (isFacingAndBlockingWithShield(target, startPos)) {
                handleShieldBlockOnBlast(serverLevel, shooter, target, bossDamage, supportsParry);
            } else {
                target.hurt(bossDamage, 10.0F);
            }
        }
    }

    private static boolean isPointNearBeam(LivingEntity target, Vec3 start, Vec3 dir, double maxDist, double baseRadius, double expandRate) {
        Vec3 center = target.getBoundingBox().getCenter();
        Vec3 rel = center.subtract(start);
        double proj = rel.dot(dir);
        if (proj < -0.5 || proj > maxDist + 0.5) {
            return false;
        }
        double clamped = Mth.clamp(proj, 0.0, maxDist);
        Vec3 closest = start.add(dir.scale(clamped));
        double beamR = (baseRadius + expandRate) * Math.pow(Math.max(0.6, clamped), 0.4);
        double entityHalf = Math.max(target.getBbWidth(), target.getBbHeight()) * 0.5 + 0.5;
        double limit = beamR + entityHalf;
        return closest.distanceToSqr(center) <= limit * limit;
    }

    private static boolean isBlastImmuneModEntity(LivingEntity entity) {
        return entity instanceof DestroytexEntity
                || entity instanceof VoidMissileProjectileEntity
                || entity instanceof VoidOnyxPickaxeProjectileEntity
                || entity instanceof VoidScytheProjectileEntity
                || entity instanceof VoidSlashProjectileEntity
                || entity instanceof MidnightLurkerBossEntity
                || entity instanceof MidnightLurkerBossFinalFormEntity
                || entity instanceof MidnightLurkerBossLightningSummonerEntity
                || entity instanceof MidnightLurkerBossFinalFormHeartHitboxEntity
                || entity instanceof MidnightLurkerEntity;
    }

    /**
     * 使用标准 ToolActions.SHIELD_BLOCK 与朝向点积检测是否正对激光举盾格挡。
     */
    public static boolean isFacingAndBlockingWithShield(LivingEntity target, Vec3 attackOrigin) {
        if (!target.isBlocking()) {
            return false;
        }
        ItemStack useItem = target.getUseItem();
        if (useItem.isEmpty() || (!useItem.canPerformAction(ToolActions.SHIELD_BLOCK) && !(useItem.getItem() instanceof ShieldItem))) {
            return false;
        }
        Vec3 toSource = attackOrigin.subtract(target.position());
        Vec3 horiz = new Vec3(toSource.x, 0.0, toSource.z);
        if (horiz.lengthSqr() < 1.0E-5) {
            return true;
        }
        Vec3 view = target.getViewVector(1.0F);
        Vec3 viewHoriz = new Vec3(view.x, 0.0, view.z);
        if (viewHoriz.lengthSqr() < 1.0E-5) {
            return true;
        }
        return horiz.normalize().dot(viewHoriz.normalize()) > 0.0;
    }

    private static void handleShieldBlockOnBlast(
            ServerLevel level,
            Entity shooter,
            LivingEntity target,
            DamageSource bossDamage,
            boolean supportsParry
    ) {
        InteractionHand activeHand = target.getUsedItemHand();
        ItemStack shieldStack = target.getUseItem();
        Item cachedShieldItem = shieldStack.getItem();

        if (!shieldStack.isEmpty()) {
            shieldStack.hurtAndBreak(1, target, living -> living.broadcastBreakEvent(activeHand));
        }
        if (target instanceof Player player) {
            if (!cachedShieldItem.equals(net.minecraft.world.item.Items.AIR)) {
                player.getCooldowns().addCooldown(cachedShieldItem, 75);
            }
            player.stopUsingItem();
        }

        double parryWindow = target.getCapability(MidnightlurkerModVariables.PLAYER_VARIABLES)
                .map(vars -> vars.PlayerParryMLBossTime)
                .orElse(0.0);

        if (supportsParry && parryWindow > 18.0) {
            level.sendParticles(
                    (SimpleParticleType) MidnightlurkerModParticleTypes.VOID_SHOCKWAVE.get(),
                    shooter.getX(),
                    shooter.getY() + shooter.getBbHeight() * 0.5,
                    shooter.getZ(),
                    1, 0.0, 0.0, 0.0, 0.0
            );
            playSoundSafe(level, target.getX(), target.getY() + target.getBbHeight() * 0.75, target.getZ(),
                    "item.shield.block", SoundSource.PLAYERS, 0.7F, 1.1F);
            playSoundSafe(level, shooter.getX(), shooter.getY() + shooter.getBbHeight() * 0.75, shooter.getZ(),
                    "midnightlurker:entity.midnight_lurker_boss.parry", SoundSource.NEUTRAL, 4.0F, 1.0F);
            playSoundSafe(level, shooter.getX(), shooter.getY() + shooter.getBbHeight() * 0.75, shooter.getZ(),
                    "midnightlurker:entity.midnight_lurker.hurt", SoundSource.NEUTRAL, 1.0F, 0.8F);
            if (shooter instanceof MidnightLurkerBossEntity boss) {
                boss.getEntityData().set(MidnightLurkerBossEntity.DATA_ParriedTime, 80);
            }
        } else {
            playSoundSafe(level, target.getX(), target.getY() + target.getBbHeight() * 0.75, target.getZ(),
                    "item.shield.block", SoundSource.PLAYERS, 0.7F, 1.0F);
            if (!supportsParry) {
                playSoundSafe(level, target.getX(), target.getY() + target.getBbHeight() * 0.75, target.getZ(),
                        "midnightlurker:entity.midnight_lurker_boss.parry", SoundSource.PLAYERS, 0.7F, 0.7F);
            }
            playSoundSafe(level, target.getX(), target.getY() + target.getBbHeight() * 0.75, target.getZ(),
                    "item.shield.break", SoundSource.PLAYERS, 0.7F, 1.0F);
            target.hurt(bossDamage, 5.0F);
        }
    }

    public static void playSoundSafe(ServerLevel level, double x, double y, double z, String id, SoundSource source, float volume, float pitch) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null) {
            return;
        }
        SoundEvent se = ForgeRegistries.SOUND_EVENTS.getValue(rl);
        if (se != null) {
            level.playSound(null, BlockPos.containing(x, y, z), se, source, volume, pitch);
        }
    }

    /**
     * 判断玩家是否到达高频扫描节流间隔。
     */
    public static boolean shouldRunPlayerScan(Player player) {
        if (player == null) {
            return false;
        }
        if (!isTpsFixEnabled()) {
            return true;
        }
        int interval = getScanThrottleTicks();
        if (interval <= 1) {
            return true;
        }
        long now = player.level().getGameTime();
        Long last = PLAYER_LAST_SCAN_TICK.get(player.getUUID());
        if (last != null && (now - last) < interval && now >= last) {
            return false;
        }
        if (PLAYER_LAST_SCAN_TICK.size() > 1024) {
            PLAYER_LAST_SCAN_TICK.clear();
        }
        PLAYER_LAST_SCAN_TICK.put(player.getUUID(), now);
        return true;
    }

    /**
     * 固定英文小数点格式输出浮点数，彻底避免非英文 Locale 下逗号小数破坏命令与解析逻辑。
     */
    public static String formatDoubleRootLocale(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return "0";
        }
        return String.format(Locale.ROOT, "%.4f", value);
    }

    /**
     * 安全扣除手持物品 1 个而非覆盖清空整组堆叠。
     */
    public static void consumeOneHeldItem(LivingEntity entity, InteractionHand hand, ItemStack replacement) {
        if (entity == null || entity.level().isClientSide()) {
            return;
        }
        if (replacement.isEmpty()) {
            ItemStack current = entity.getItemInHand(hand);
            if (!current.isEmpty()) {
                current.shrink(1);
                if (entity instanceof Player player) {
                    player.getInventory().setChanged();
                }
            }
            return;
        }
        entity.setItemInHand(hand, replacement);
        if (entity instanceof Player player) {
            player.getInventory().setChanged();
        }
    }

    /**
     * 绑定当前 InsanityStageTimerProcedure 执行的玩家上下文。
     */
    public static void pushInsanityEntity(Entity entity) {
        CURRENT_INSANITY_ENTITY.set(entity);
    }

    /**
     * 获取当前 InsanityStageTimerProcedure 执行的玩家上下文。
     */
    public static Entity getCurrentInsanityEntity() {
        return CURRENT_INSANITY_ENTITY.get();
    }

    /**
     * 清理当前线程上下文，避免线程复用残留引用。
     */
    public static void clearInsanityEntity() {
        CURRENT_INSANITY_ENTITY.remove();
    }

    /**
     * 治理 InsanityStageTimerProcedure 中的大范围高频实体扫描：
     * 1. 封顶扫描半径并按 SCAN_THROTTLE_TICKS 节流；
     * 2. 将 Entity.class 100~150 格宽扫收窄为激怒态 MidnightLurkerEntity，顺带根治玩家自身在距离 0 处触发 InsanityReset 0->1->0 震荡；
     * 3. 将 10 格宠物扫描收窄为 TamableAnimal；
     * 4. 非虚空且未开启 Boss 战时跳过 Boss 扫描。
     */
    @SuppressWarnings("unchecked")
    public static <T extends Entity> List<T> filterInsanityEntityScan(
            LevelAccessor world,
            Class<T> entityClass,
            AABB area,
            java.util.function.Predicate<? super T> predicate
    ) {
        if (world == null || area == null || entityClass == null) {
            return java.util.Collections.emptyList();
        }
        if (!isTpsFixEnabled()) {
            return world.getEntitiesOfClass(entityClass, area, predicate);
        }
        Entity current = CURRENT_INSANITY_ENTITY.get();
        double halfWidth = (area.maxX - area.minX) * 0.5;
        int throttle = getScanThrottleTicks();
        long tick = current != null ? current.tickCount : (world instanceof Level lvl ? lvl.getGameTime() : 0L);

        // 1. 阶段 7 潜伏者存在性检查（原版对 Entity.class 扫 100~150 格）
        if (entityClass == Entity.class && halfWidth >= 90.0) {
            if (world.isClientSide()) {
                return java.util.Collections.emptyList();
            }
            if (throttle > 1 && (tick % throttle) != 0L) {
                return java.util.Collections.emptyList();
            }
            AABB clamped = clampAabb(area, getMaxScanRadius());
            List<MidnightLurkerEntity> aggroLurkers = world.getEntitiesOfClass(
                    MidnightLurkerEntity.class,
                    clamped,
                    lurker -> lurker.isAlive() && Boolean.TRUE.equals(lurker.getEntityData().get(MidnightLurkerEntity.DATA_IsAggressive))
            );
            if (!aggroLurkers.isEmpty()) {
                return (List<T>) aggroLurkers;
            }
            // 无激怒潜伏者时返回非潜伏者占位元素，使原版 L1228 正确触发 InsanityReset 递进，同时避免 L1291 误清零
            if (current != null && !(current instanceof MidnightLurkerEntity) && halfWidth >= 140.0) {
                return (List<T>) java.util.Collections.singletonList(current);
            }
            return java.util.Collections.emptyList();
        }

        // 2. 宠物检测（原版每刻双端扫 Entity.class 半径 10 格）
        if (entityClass == Entity.class && halfWidth <= 12.0) {
            if (world.isClientSide() || (throttle > 1 && (tick % throttle) != 0L)) {
                return java.util.Collections.emptyList();
            }
            return (List<T>) world.getEntitiesOfClass(
                    net.minecraft.world.entity.TamableAnimal.class,
                    area,
                    t -> t.isAlive() && t.isTame()
            );
        }

        // 3. 非虚空且未激活 Boss 战时跳过全图 Boss 扫描
        if (entityClass == MidnightLurkerBossEntity.class) {
            if (world instanceof Level lvl && !lvl.dimension().equals(THE_VOID_KEY)) {
                return java.util.Collections.emptyList();
            }
            if (!MidnightlurkerModVariables.MapVariables.get(world).MidnightLurkerBossFightActive) {
                return java.util.Collections.emptyList();
            }
            if (throttle > 1 && (tick % throttle) != 0L) {
                return java.util.Collections.emptyList();
            }
            AABB clamped = clampAabb(area, Math.max(getMaxScanRadius(), 160.0));
            return world.getEntitiesOfClass(entityClass, clamped, predicate);
        }

        // 4. 其余大范围扫描统一限域并节流
        if (halfWidth > 32.0) {
            if (throttle > 1 && (tick % throttle) != 0L) {
                return java.util.Collections.emptyList();
            }
            AABB clamped = clampAabb(area, getMaxScanRadius());
            return world.getEntitiesOfClass(entityClass, clamped, predicate);
        }

        return world.getEntitiesOfClass(entityClass, area, predicate);
    }

    private static AABB clampAabb(AABB box, double maxRadius) {
        double halfX = (box.maxX - box.minX) * 0.5;
        double halfY = (box.maxY - box.minY) * 0.5;
        double halfZ = (box.maxZ - box.minZ) * 0.5;
        if (halfX <= maxRadius && halfY <= maxRadius && halfZ <= maxRadius) {
            return box;
        }
        Vec3 center = box.getCenter();
        double rx = Math.min(halfX, maxRadius);
        double ry = Math.min(halfY, maxRadius);
        double rz = Math.min(halfZ, maxRadius);
        return new AABB(center.x - rx, center.y - ry, center.z - rz, center.x + rx, center.y + ry, center.z + rz);
    }
}
