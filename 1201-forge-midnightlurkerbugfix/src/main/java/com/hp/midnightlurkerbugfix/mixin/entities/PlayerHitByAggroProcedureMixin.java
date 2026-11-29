package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.configuration.LurkerConfigConfiguration;
import net.mcreator.midnightlurker.entity.MidnightLurkerBossEntity;
import net.mcreator.midnightlurker.entity.MidnightLurkerBossFinalFormEntity;
import net.mcreator.midnightlurker.entity.MidnightLurkerEntity;
import net.mcreator.midnightlurker.init.MidnightlurkerModParticleTypes;
import net.mcreator.midnightlurker.network.MidnightlurkerModVariables;
import net.mcreator.midnightlurker.procedures.PlayerHitByAggroProcedure;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

/**
 * 修复 PlayerHitByAggro 中的三处逻辑错配：
 * 1) Boss 一阶段命中计数误查 FinalForm 类导致永不生效；
 * 2) DATA_Stunned 误检查受击者 entity 而非攻击者 sourceentity；
 * 3) 服务端粒子误调 addParticle 以及盾牌冷却硬编码 Items.SHIELD（MCR-30）。
 */
@Mixin(PlayerHitByAggroProcedure.class)
public abstract class PlayerHitByAggroProcedureMixin {
    @Unique
    private static final ResourceKey<DamageType> MIDNIGHTLURKERBUGFIX$LURKER_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation("midnightlurker", "lurker"));

    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void midnightlurkerbugfix$fixAggroHit(
            @Nullable Event event,
            LevelAccessor world,
            double x,
            double y,
            double z,
            DamageSource damagesource,
            Entity entity,
            Entity immediatesourceentity,
            Entity sourceentity,
            CallbackInfo ci
    ) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            return;
        }
        ci.cancel();
        if (world == null || damagesource == null || entity == null || immediatesourceentity == null || sourceentity == null) {
            return;
        }
        if (event != null && event.isCanceled()) {
            return;
        }

        // Boss 战命中玩家计数：优先查二阶段，否则正确查一阶段 Boss
        if (!world.isClientSide() && entity instanceof Player && MidnightlurkerModVariables.MapVariables.get(world).MidnightLurkerBossFightActive) {
            MidnightLurkerBossFinalFormEntity finalForm = EntityFixHelper.findNearestEntity(
                    world, MidnightLurkerBossFinalFormEntity.class, x, y, z, 150.0, null);
            if (finalForm != null) {
                int hits = finalForm.getEntityData().get(MidnightLurkerBossFinalFormEntity.DATA_TimesHitPlayer);
                if (hits < 2) {
                    finalForm.getEntityData().set(MidnightLurkerBossFinalFormEntity.DATA_TimesHitPlayer, hits + 1);
                }
            } else {
                MidnightLurkerBossEntity boss = EntityFixHelper.findNearestEntity(
                        world, MidnightLurkerBossEntity.class, x, y, z, 150.0, null);
                if (boss != null) {
                    int hits = boss.getEntityData().get(MidnightLurkerBossEntity.DATA_TimesHitPlayer);
                    if (hits < 2) {
                        boss.getEntityData().set(MidnightLurkerBossEntity.DATA_TimesHitPlayer, hits + 1);
                    }
                }
            }
        }

        if (!(sourceentity instanceof MidnightLurkerEntity lurker)) {
            return;
        }

        boolean isAggressive = Boolean.TRUE.equals(lurker.getEntityData().get(MidnightLurkerEntity.DATA_IsAggressive));
        if (entity instanceof Player && isAggressive && world instanceof ServerLevel serverLevel) {
            SimpleParticleType faceParticle = MidnightlurkerModParticleTypes.LURKERFACEPARTICLE.get();
            serverLevel.sendParticles(faceParticle, x, y + 3.0, z, 50, 3.0, 2.0, 3.0, 0.0);
        }

        if (Boolean.TRUE.equals(LurkerConfigConfiguration.LURKER_VOICE_LINES.get()) && entity instanceof Player) {
            int hits = lurker.getEntityData().get(MidnightLurkerEntity.DATA_TimesHitPlayer);
            if (hits < 2) {
                lurker.getEntityData().set(MidnightLurkerEntity.DATA_TimesHitPlayer, hits + 1);
            }
        }

        // 正确检查攻击者自身的眩晕状态
        int stunned = lurker.getEntityData().get(MidnightLurkerEntity.DATA_Stunned);
        if (stunned > 0) {
            midnightlurkerbugfix$cancelEvent(event);
            return;
        }

        lurker.getEntityData().set(MidnightLurkerEntity.DATA_AttackAnimTime, 10);

        boolean blocking = entity instanceof LivingEntity living && living.isBlocking();
        if (!Boolean.TRUE.equals(LurkerConfigConfiguration.LURKER_INVULNERABLE.get())
                && entity instanceof Player player
                && EntityFixHelper.isBlockingWithShield(player)) {
            player.getCooldowns().addCooldown(player.getUseItem().getItem(), 50);
        }

        if (damagesource.is(MIDNIGHTLURKERBUGFIX$LURKER_DAMAGE) || blocking) {
            return;
        }

        DamageSource lurkerSource = new DamageSource(
                world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(MIDNIGHTLURKERBUGFIX$LURKER_DAMAGE),
                immediatesourceentity,
                sourceentity
        );
        float maxHealth = entity instanceof LivingEntity living ? living.getMaxHealth() : -1.0F;

        if (entity instanceof Player && isAggressive) {
            Difficulty diff = world.getDifficulty();
            if (diff == Difficulty.NORMAL || diff == Difficulty.HARD) {
                midnightlurkerbugfix$cancelEvent(event);
                entity.hurt(lurkerSource, maxHealth / 3.0F + 2.0F);
                return;
            }
            if (diff == Difficulty.PEACEFUL || diff == Difficulty.EASY) {
                midnightlurkerbugfix$cancelEvent(event);
                entity.hurt(lurkerSource, maxHealth / 4.0F + 1.0F);
                return;
            }
        }

        if (maxHealth > 50.0F && !(entity instanceof Player)) {
            midnightlurkerbugfix$cancelEvent(event);
            entity.hurt(lurkerSource, 70.0F);
        } else {
            midnightlurkerbugfix$cancelEvent(event);
            entity.hurt(lurkerSource, 6.0F);
        }
    }

    @Unique
    private static void midnightlurkerbugfix$cancelEvent(@Nullable Event event) {
        if (event == null) {
            return;
        }
        if (event.isCancelable()) {
            event.setCanceled(true);
        } else if (event.hasResult()) {
            event.setResult(Event.Result.DENY);
        }
    }
}
