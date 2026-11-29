package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.entity.MidnightLurkerBossEntity;
import net.mcreator.midnightlurker.entity.MidnightLurkerBossLightningSummonerEntity;
import net.mcreator.midnightlurker.init.MidnightlurkerModParticleTypes;
import net.mcreator.midnightlurker.network.MidnightlurkerModVariables;
import net.mcreator.midnightlurker.procedures.MidnightLurkerBossLightningSummonerOnEntityTickUpdateProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Comparator;
import java.util.List;

/**
 * 修复 Boss 闪电召唤器的弹反判定与盾牌冷却问题：
 * 1) 原代码在召唤器实体上检查 instanceof MidnightLurkerBossEntity 导致 Boss 永远无法进入 DATA_ParriedTime=80 弹反硬直，改为检索场内 Boss；
 * 2) 盾牌格挡改用 ToolActions.SHIELD_BLOCK，并先缓存物品再扣耐久加冷却（修复 MCR-23 与 MCR-30）。
 */
@Mixin(MidnightLurkerBossLightningSummonerOnEntityTickUpdateProcedure.class)
public abstract class MidnightLurkerBossLightningSummonerOnEntityTickUpdateProcedureMixin {
    @Unique
    private static final ResourceKey<DamageType> MIDNIGHTLURKERBUGFIX$BOSS_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation("midnightlurker", "boss_lurker"));
    @Unique
    private static final ResourceLocation MIDNIGHTLURKERBUGFIX$SHIELD_BLOCK_SOUND = new ResourceLocation("item.shield.block");
    @Unique
    private static final ResourceLocation MIDNIGHTLURKERBUGFIX$SHIELD_BREAK_SOUND = new ResourceLocation("item.shield.break");
    @Unique
    private static final ResourceLocation MIDNIGHTLURKERBUGFIX$BOSS_PARRY_SOUND = new ResourceLocation("midnightlurker", "entity.midnight_lurker_boss.parry");
    @Unique
    private static final ResourceLocation MIDNIGHTLURKERBUGFIX$LURKER_HURT_SOUND = new ResourceLocation("midnightlurker", "entity.midnight_lurker.hurt");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$fixLightningSummoner(
            LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            return;
        }
        ci.cancel();
        if (world == null || world.isClientSide() || !(entity instanceof MidnightLurkerBossLightningSummonerEntity summoner)) {
            return;
        }
        if (summoner.isPassenger()) {
            summoner.stopRiding();
        }

        int lightningTime = summoner.getEntityData().get(MidnightLurkerBossLightningSummonerEntity.DATA_LightningTime);
        if (lightningTime < 75) {
            if (lightningTime > 45 && lightningTime < 63 && world instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, x, y, z, 1, 0.1, 0.0, 0.1, 0.0);
            }
            if (lightningTime > 18 && lightningTime <= 45 && world instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.SMOKE, x, y, z, 1, 0.1, 0.0, 0.1, 0.0);
            }

            if (lightningTime == 63) {
                if (world instanceof ServerLevel serverLevel) {
                    LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(serverLevel);
                    if (bolt != null) {
                        bolt.moveTo(Vec3.atBottomCenterOf(BlockPos.containing(x, y, z)));
                        bolt.setVisualOnly(true);
                        serverLevel.addFreshEntity(bolt);
                    }
                }

                Vec3 center = new Vec3(x, y + 1.0, z);
                List<Entity> hits = world.getEntitiesOfClass(Entity.class, new AABB(center, center).inflate(1.0), Entity::isAlive);
                hits.sort(Comparator.comparingDouble(e -> e.distanceToSqr(center)));

                MidnightLurkerBossEntity boss = EntityFixHelper.findNearestEntity(
                        world, MidnightLurkerBossEntity.class, x, y, z, 150.0, null);
                LivingEntity mobTarget = summoner.getTarget();
                DamageSource bossDamage = new DamageSource(
                        world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(MIDNIGHTLURKERBUGFIX$BOSS_DAMAGE)
                );

                for (Entity target : hits) {
                    boolean validTarget = target instanceof Player
                            || (mobTarget != null && mobTarget.isAlive() && target == mobTarget);
                    if (!validTarget || !target.isAttackable()) {
                        continue;
                    }

                    double parryTime = target.getCapability(MidnightlurkerModVariables.PLAYER_VARIABLES)
                            .orElseGet(MidnightlurkerModVariables.PlayerVariables::new)
                            .PlayerParryMLBossTime;
                    int bossParried = boss != null ? boss.getEntityData().get(MidnightLurkerBossEntity.DATA_ParriedTime) : 0;
                    boolean shieldBlocking = EntityFixHelper.isBlockingWithShield(target);

                    if (bossParried == 0 && parryTime > 18.0 && shieldBlocking && target instanceof Player player) {
                        EntityFixHelper.damageShieldAndCooldown(player, 1, 75);
                        if (world instanceof ServerLevel serverLevel) {
                            SimpleParticleType shockwave = MidnightlurkerModParticleTypes.VOID_SHOCKWAVE.get();
                            serverLevel.sendParticles(shockwave, x, y + summoner.getBbHeight() * 0.5, z, 1, 0.0, 0.0, 0.0, 0.0);
                        }
                        double py = player.getY() + player.getBbHeight() * 0.75;
                        EntityFixHelper.playSoundAt(world, player.getX(), py, player.getZ(), MIDNIGHTLURKERBUGFIX$SHIELD_BLOCK_SOUND, SoundSource.PLAYERS, 0.7F, 1.1F);
                        double sy = y + summoner.getBbHeight() * 0.75;
                        EntityFixHelper.playSoundAt(world, x, sy, z, MIDNIGHTLURKERBUGFIX$BOSS_PARRY_SOUND, SoundSource.NEUTRAL, 4.0F, 1.0F);
                        EntityFixHelper.playSoundAt(world, x, sy, z, MIDNIGHTLURKERBUGFIX$LURKER_HURT_SOUND, SoundSource.NEUTRAL, 1.0F, 0.8F);
                        if (boss != null) {
                            boss.getEntityData().set(MidnightLurkerBossEntity.DATA_ParriedTime, 80);
                        }
                        continue;
                    }

                    if (parryTime <= 18.0 && shieldBlocking && target instanceof Player player) {
                        EntityFixHelper.damageShieldAndCooldown(player, 1, 75);
                        double py = player.getY() + player.getBbHeight() * 0.75;
                        EntityFixHelper.playSoundAt(world, player.getX(), py, player.getZ(), MIDNIGHTLURKERBUGFIX$SHIELD_BLOCK_SOUND, SoundSource.PLAYERS, 0.7F, 1.0F);
                        EntityFixHelper.playSoundAt(world, player.getX(), py, player.getZ(), MIDNIGHTLURKERBUGFIX$SHIELD_BREAK_SOUND, SoundSource.PLAYERS, 0.7F, 1.0F);
                        target.hurt(bossDamage, 5.0F);
                        continue;
                    }

                    target.hurt(bossDamage, 10.0F);
                }
            }

            lightningTime++;
            summoner.getEntityData().set(MidnightLurkerBossLightningSummonerEntity.DATA_LightningTime, lightningTime);
        }

        if (lightningTime >= 75) {
            summoner.discard();
        }
    }
}
