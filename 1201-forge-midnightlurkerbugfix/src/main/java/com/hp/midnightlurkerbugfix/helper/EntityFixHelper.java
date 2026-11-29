package com.hp.midnightlurkerbugfix.helper;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.mixin.entities.EntityTypeBuilderAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Set;

/**
 * 实体注册、刷怪管线、AI 寻路、弹射物与战斗修复共享辅助类。
 * 供实体相关 Mixin 调用，严禁将公共静态方法散落在 mixin 包下。
 */
public final class EntityFixHelper {
    private static final ResourceLocation THE_VOID_ID = new ResourceLocation("midnightlurker", "the_void");
    private static final Set<String> MISC_CATEGORY_ENTITIES = Set.of(
            "destroytex",
            "void_scythe_projectile",
            "void_onyx_pickaxe_projectile",
            "void_missile_projectile",
            "void_slash_projectile",
            "midnight_lurker_boss_lightning_summoner",
            "midnight_phantom_lurker_renderer",
            "spookyambienceentity",
            "midnight_lurker_boss_final_form_heart_hitbox"
    );

    private static final ThreadLocal<Boolean> WINGS_HURT_REENTRY = ThreadLocal.withInitial(() -> Boolean.FALSE);
    private static final ThreadLocal<ClipCache> CLIP_CACHE = ThreadLocal.withInitial(ClipCache::new);

    private static final class ClipCache {
        long gameTime = Long.MIN_VALUE;
        int entityId = Integer.MIN_VALUE;
        Vec3 from;
        Vec3 to;
        BlockHitResult result;
    }

    private EntityFixHelper() {
    }

    /**
     * 修正实体注册时的追踪半径（区块）与错配的实体分类。
     */
    public static <T extends Entity> void adjustEntityTypeBuilder(String registryName, EntityType.Builder<T> builder) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITY_TRACKING_AND_CATEGORIES, true)) {
            return;
        }
        if (registryName == null || builder == null) {
            return;
        }
        int trackingRange;
        if ("midnight_lurker_boss_final_form".equals(registryName)) {
            trackingRange = 16;
        } else if ("midnight_lurker_boss".equals(registryName)) {
            trackingRange = 12;
        } else {
            trackingRange = 8;
        }
        builder.clientTrackingRange(trackingRange);
        builder.setTrackingRange(trackingRange);

        MobCategory targetCategory = null;
        if ("villager_outcast".equals(registryName)) {
            targetCategory = MobCategory.CREATURE;
        } else if (MISC_CATEGORY_ENTITIES.contains(registryName)) {
            targetCategory = MobCategory.MISC;
        }
        if (targetCategory != null && builder instanceof EntityTypeBuilderAccessor accessor) {
            accessor.midnightlurkerbugfix$setCategory(targetCategory);
            accessor.midnightlurkerbugfix$setCanSpawnFarFromPlayer(
                    targetCategory == MobCategory.CREATURE || targetCategory == MobCategory.MISC
            );
        }
    }

    /**
     * 判断世界是否处于和平模式。
     */
    public static boolean isPeaceful(LevelAccessor world) {
        return world != null && world.getDifficulty() == Difficulty.PEACEFUL;
    }

    /**
     * 判断世界是否为虚空维度。
     */
    public static boolean isTheVoid(LevelAccessor world) {
        return world instanceof Level level && THE_VOID_ID.equals(level.dimension().location());
    }

    /**
     * 判断世界是否为主世界。
     */
    public static boolean isOverworld(LevelAccessor world) {
        return world instanceof Level level && level.dimension() == Level.OVERWORLD;
    }

    /**
     * 判断世界是否为下界。
     */
    public static boolean isNether(LevelAccessor world) {
        return world instanceof Level level && level.dimension() == Level.NETHER;
    }

    /**
     * 判断指定实体维度键是否为虚空维度。
     */
    public static boolean isDimension(ResourceKey<Level> key, ResourceLocation id) {
        return key != null && id.equals(key.location());
    }

    /**
     * 获取受配置上限约束的安全扫描半径。
     */
    public static double clampScanRadius(double requested) {
        int maxRadius = MidnightLurkerBugFixConfig.getInt(MidnightLurkerBugFixConfig.MAX_ENTITY_SCAN_RADIUS, 96);
        return Math.min(requested, maxRadius);
    }

    /**
     * 获取召唤与刷怪的附近同类密度上限。
     */
    public static int getMaxNearbySummoned() {
        return MidnightLurkerBugFixConfig.getInt(MidnightLurkerBugFixConfig.MAX_NEARBY_SUMMONED_ENTITIES, 12);
    }

    /**
     * 获取高频扫描节流间隔。
     */
    public static int getScanThrottleTicks() {
        return Math.max(1, MidnightLurkerBugFixConfig.getInt(MidnightLurkerBugFixConfig.SCAN_THROTTLE_TICKS, 10));
    }

    /**
     * 按配置开关判断本次 tick 是否满足节流采样时机。
     */
    public static boolean shouldRunThrottledTick(Entity entity, int interval) {
        if (entity == null || interval <= 1) {
            return true;
        }
        return ((entity.tickCount + entity.getId()) % interval) == 0;
    }

    /**
     * 统计指定范围内某类存活实体数量。
     */
    public static <T extends Entity> int countNearbyEntities(LevelAccessor world, Class<T> clazz, double x, double y, double z, double radius) {
        if (world == null) {
            return 0;
        }
        Vec3 center = new Vec3(x, y, z);
        List<T> list = world.getEntitiesOfClass(clazz, new AABB(center, center).inflate(radius), Entity::isAlive);
        return list.size();
    }

    /**
     * 查找指定范围内最近的某类存活实体（无 Stream 排序开销）。
     */
    @Nullable
    public static <T extends Entity> T findNearestEntity(LevelAccessor world, Class<T> clazz, double x, double y, double z, double radius, @Nullable Entity exclude) {
        if (world == null) {
            return null;
        }
        Vec3 center = new Vec3(x, y, z);
        List<T> list = world.getEntitiesOfClass(clazz, new AABB(center, center).inflate(radius), e -> e != exclude && e.isAlive());
        T nearest = null;
        double bestDistSq = Double.MAX_VALUE;
        for (T candidate : list) {
            double distSq = candidate.distanceToSqr(x, y, z);
            if (distSq < bestDistSq) {
                bestDistSq = distSq;
                nearest = candidate;
            }
        }
        return nearest;
    }

    /**
     * 查找指定范围内最近的非旁观、可选排除创造模式的玩家。
     */
    @Nullable
    public static Player findNearestPlayer(LevelAccessor world, double x, double y, double z, double radius, boolean excludeCreative) {
        if (world == null) {
            return null;
        }
        double maxDistSq = radius * radius;
        Player nearest = null;
        double bestDistSq = maxDistSq;
        for (Player player : world.players()) {
            if (!player.isAlive() || player.isSpectator()) {
                continue;
            }
            if (excludeCreative && player.isCreative()) {
                continue;
            }
            double distSq = player.distanceToSqr(x, y, z);
            if (distSq <= bestDistSq) {
                bestDistSq = distSq;
                nearest = player;
            }
        }
        return nearest;
    }

    /**
     * 判断玩家是否处于生存或冒险模式（双端安全，无客户端类引用）。
     */
    public static boolean isSurvivalOrAdventure(@Nullable Entity entity) {
        if (!(entity instanceof Player player)) {
            return false;
        }
        return !player.isCreative() && !player.isSpectator();
    }

    /**
     * 判断伤害源是否绕过无敌（例如 /kill 与坠入虚空）。
     */
    public static boolean bypassesInvulnerability(@Nullable DamageSource source) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.ALLOW_BYPASS_INVULNERABILITY, true)) {
            return false;
        }
        return source != null && source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    /**
     * 判断实体当前是否具备有效且存活的攻击目标。
     */
    public static boolean hasAliveTarget(@Nullable Mob mob) {
        if (mob == null) {
            return false;
        }
        LivingEntity target = mob.getTarget();
        return target != null && target.isAlive() && !target.isRemoved();
    }

    /**
     * 判断玩家当前是否使用盾牌格挡（兼容原版及 ToolActions.SHIELD_BLOCK 模组盾）。
     */
    public static boolean isBlockingWithShield(@Nullable Entity entity) {
        if (!(entity instanceof Player player) || !player.isBlocking()) {
            return false;
        }
        ItemStack useItem = player.getUseItem();
        return !useItem.isEmpty() && useItem.canPerformAction(ToolActions.SHIELD_BLOCK);
    }

    /**
     * 安全扣除盾牌耐久并在必要时添加冷却（先缓存物品再扣耐久，避免 Items.AIR 进入冷却）。
     */
    public static void damageShieldAndCooldown(Player player, int damage, int cooldownTicks) {
        if (player == null || !player.isBlocking()) {
            return;
        }
        ItemStack activeStack = player.getUseItem();
        if (activeStack.isEmpty() || !activeStack.canPerformAction(ToolActions.SHIELD_BLOCK)) {
            return;
        }
        Item cachedItem = activeStack.getItem();
        if (!player.level().isClientSide()) {
            activeStack.hurtAndBreak(damage, player, p -> p.broadcastBreakEvent(p.getUsedItemHand()));
        }
        if (cooldownTicks > 0) {
            player.getCooldowns().addCooldown(cachedItem, cooldownTicks);
            player.stopUsingItem();
        }
    }

    /**
     * 安全计算水平击退速度，避免 dx==0 && dz==0 导致 NaN。
     */
    public static Vec3 safeHorizontalKnockback(double fromX, double fromZ, double toX, double toZ, double speed, double yVel, Vec3 fallbackLook) {
        double dx = toX - fromX;
        double dz = toZ - fromZ;
        double distSq = dx * dx + dz * dz;
        if (distSq < 1.0E-8) {
            if (fallbackLook != null) {
                double lx = fallbackLook.x;
                double lz = fallbackLook.z;
                double lLen = Math.sqrt(lx * lx + lz * lz);
                if (lLen > 1.0E-5) {
                    return new Vec3((lx / lLen) * speed, yVel, (lz / lLen) * speed);
                }
            }
            return new Vec3(0.0, yVel, 0.0);
        }
        double dist = Math.sqrt(distSq);
        return new Vec3((dx / dist) * speed, yVel, (dz / dist) * speed);
    }

    /**
     * 按需续期药水效果，避免每 tick 触发同步包风暴。
     */
    public static void ensureEffect(LivingEntity entity, MobEffect effect, int duration, int amplifier, int renewThreshold, boolean ambient, boolean visible) {
        if (entity == null || effect == null || entity.level().isClientSide()) {
            return;
        }
        MobEffectInstance current = entity.getEffect(effect);
        if (current == null || current.getAmplifier() < amplifier || current.getDuration() <= renewThreshold) {
            entity.addEffect(new MobEffectInstance(effect, duration, amplifier, ambient, visible));
        }
    }

    /**
     * 服务端发送方块破碎粒子，替代每 tick Brigadier /particle 命令。
     */
    public static void sendBlockParticles(LevelAccessor world, BlockState state, double x, double y, double z, int count, double dx, double dy, double dz, double speed) {
        if (!(world instanceof ServerLevel serverLevel) || state == null || state.isAir()) {
            return;
        }
        serverLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), x, y, z, count, dx, dy, dz, speed);
    }

    /**
     * 服务端定向播放音效，替代 /playsound 命令。
     */
    public static void playSoundAt(LevelAccessor world, double x, double y, double z, ResourceLocation soundId, SoundSource category, float volume, float pitch) {
        if (world == null || soundId == null) {
            return;
        }
        SoundEvent event = ForgeRegistries.SOUND_EVENTS.getValue(soundId);
        if (event == null) {
            return;
        }
        if (world instanceof Level level) {
            if (!level.isClientSide()) {
                level.playSound(null, BlockPos.containing(x, y, z), event, category, volume, pitch);
            } else {
                level.playLocalSound(x, y, z, event, category, volume, pitch, false);
            }
        }
    }

    /**
     * 仅向指定范围内的玩家发送定向停止音效包，替代全服 /stopsound @a。
     */
    public static void stopSoundForNearbyPlayers(LevelAccessor world, double x, double y, double z, double radius, @Nullable ResourceLocation soundId, @Nullable SoundSource source) {
        if (!(world instanceof ServerLevel serverLevel)) {
            return;
        }
        double radiusSq = radius * radius;
        ClientboundStopSoundPacket packet = new ClientboundStopSoundPacket(soundId, source);
        for (ServerPlayer player : serverLevel.players()) {
            if (player.distanceToSqr(x, y, z) <= radiusSq) {
                player.connection.send(packet);
            }
        }
    }

    /**
     * 仅向单个玩家发送定向停止音效包。
     */
    public static void stopSoundForPlayer(@Nullable Entity entity, @Nullable ResourceLocation soundId, @Nullable SoundSource source) {
        if (entity instanceof ServerPlayer player) {
            player.connection.send(new ClientboundStopSoundPacket(soundId, source));
        }
    }

    /**
     * 判断方块是否可安全破坏（保护不可破坏块与含方块实体的容器）。
     */
    public static boolean canSafelyBreakBlock(LevelAccessor world, BlockPos pos) {
        if (world == null || pos == null) {
            return false;
        }
        BlockState state = world.getBlockState(pos);
        if (state.isAir()) {
            return false;
        }
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.PROTECT_UNBREAKABLE_AND_CONTAINERS, true)) {
            if (state.getDestroySpeed(world, pos) < 0.0F) {
                return false;
            }
            if (state.hasBlockEntity()) {
                return false;
            }
        }
        return true;
    }

    /**
     * 判断实体是否为本模组 Boss 战/潜伏者附属可清理实体（避免误删玩家宠物、村民、盔甲架）。
     */
    public static boolean isLurkerCombatOwnedEntity(@Nullable Entity entity) {
        if (entity == null || entity instanceof Player) {
            return false;
        }
        ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
        if (key == null || !"midnightlurker".equals(key.getNamespace())) {
            return false;
        }
        String path = key.getPath();
        return !path.equals("villager_outcast");
    }

    /**
     * 获取天使翼伤害重入锁状态。
     */
    public static boolean isWingsHurtReentering() {
        return Boolean.TRUE.equals(WINGS_HURT_REENTRY.get());
    }

    /**
     * 设置天使翼伤害重入锁状态。
     */
    public static void setWingsHurtReentering(boolean active) {
        if (active) {
            WINGS_HURT_REENTRY.set(Boolean.TRUE);
        } else {
            WINGS_HURT_REENTRY.remove();
        }
    }

    /**
     * 双端安全获取玩家游戏模式，绝不触发客户端 Minecraft/PlayerInfo 类加载。
     */
    @Nullable
    public static GameType safeGetGameType(@Nullable Entity entity) {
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
     * 查找 AABB 范围内全部玩家（替代 150 格全 Entity.class 扫描）。
     */
    public static List<Entity> getPlayersInBounds(LevelAccessor world, AABB box) {
        if (world == null || box == null) {
            return List.of();
        }
        java.util.ArrayList<Entity> result = new java.util.ArrayList<>();
        for (Player player : world.players()) {
            if (player.isAlive() && box.intersects(player.getBoundingBox())) {
                result.add(player);
            }
        }
        return result;
    }

    /**
     * 对连续三次完全相同的 ClipContext 射线查询去重缓存，将 X/Y/Z 重复射线压缩为单次。
     */
    public static BlockHitResult cachedClip(Level level, ClipContext ctx, int ownerId) {
        ClipCache cache = CLIP_CACHE.get();
        long now = level.getGameTime();
        Vec3 from = ctx.getFrom();
        Vec3 to = ctx.getTo();
        if (cache.gameTime == now && cache.entityId == ownerId
                && cache.from != null && cache.to != null
                && cache.from.equals(from) && cache.to.equals(to)
                && cache.result != null) {
            return cache.result;
        }
        BlockHitResult hit = level.clip(ctx);
        cache.gameTime = now;
        cache.entityId = ownerId;
        cache.from = from;
        cache.to = to;
        cache.result = hit;
        return hit;
    }

    /**
     * 在受击前置过程执行前校验实体存活、无敌帧与原模组伤害免疫清单，防止免疫伤害或重复命中触发变身/自毁（MCR-21 / MCR-16）。
     */
    public static boolean shouldBlockPreHurtProcedure(LivingEntity self, DamageSource damagesource) {
        if (self == null || damagesource == null) {
            return true;
        }
        if (self.isRemoved() || !self.isAlive()) {
            return true;
        }
        if (bypassesInvulnerability(damagesource)) {
            return false;
        }
        if (self.isInvulnerableTo(damagesource) || self.invulnerableTime > 10) {
            return true;
        }
        Entity direct = damagesource.getDirectEntity();
        if (direct instanceof AbstractArrow || direct instanceof ThrownPotion || direct instanceof AreaEffectCloud) {
            return true;
        }
        return damagesource.is(DamageTypes.IN_FIRE)
                || damagesource.is(DamageTypes.FALL)
                || damagesource.is(DamageTypes.CACTUS)
                || damagesource.is(DamageTypes.DROWN)
                || damagesource.is(DamageTypes.LIGHTNING_BOLT)
                || damagesource.is(DamageTypeTags.IS_EXPLOSION)
                || damagesource.is(DamageTypes.TRIDENT)
                || damagesource.is(DamageTypes.FALLING_ANVIL)
                || damagesource.is(DamageTypes.DRAGON_BREATH)
                || damagesource.is(DamageTypes.WITHER)
                || damagesource.is(DamageTypes.WITHER_SKULL);
    }
}
