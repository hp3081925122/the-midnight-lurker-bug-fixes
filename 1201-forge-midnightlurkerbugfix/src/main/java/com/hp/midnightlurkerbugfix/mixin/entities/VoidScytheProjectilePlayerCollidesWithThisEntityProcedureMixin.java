package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.entity.VoidScytheProjectileEntity;
import net.mcreator.midnightlurker.init.MidnightlurkerModMobEffects;
import net.mcreator.midnightlurker.procedures.VoidScytheProjectilePlayerCollidesWithThisEntityProcedure;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 VoidScytheProjectilePlayerCollidesWithThisEntityProcedure：
 * 1. 修复 Math.atan(0 / 0) 产生 NaN 毒杀玩家速度的问题，并补齐 player.hurtMarked = true；
 * 2. 盾牌格挡兼容 ToolActions.SHIELD_BLOCK（MCR-30）并使用安全耐久扣减。
 */
@Mixin(VoidScytheProjectilePlayerCollidesWithThisEntityProcedure.class)
public abstract class VoidScytheProjectilePlayerCollidesWithThisEntityProcedureMixin {
    @Unique
    private static final ResourceLocation BOSS_LURKER_DAMAGE = new ResourceLocation("midnightlurker", "boss_lurker");
    @Unique
    private static final ResourceLocation SOUND_HIT = new ResourceLocation("midnightlurker", "entity.lurker_scythe_projectile.hit");
    @Unique
    private static final ResourceLocation SOUND_SHIELD = new ResourceLocation("item.shield.block");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$fixScytheCollide(
            LevelAccessor world, double x, double y, double z, Entity entity, Entity sourceentity, CallbackInfo ci
    ) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            return;
        }
        ci.cancel();
        if (world == null || world.isClientSide() || !(entity instanceof VoidScytheProjectileEntity scythe) || sourceentity == null) {
            return;
        }

        int canAttack = scythe.getEntityData().get(VoidScytheProjectileEntity.DATA_CanAttack);
        int charge = scythe.getEntityData().get(VoidScytheProjectileEntity.DATA_Charge);
        boolean shieldBlocked = EntityFixHelper.isBlockingWithShield(sourceentity);

        if (canAttack == 0) {
            int spinAmount = scythe.getEntityData().get(VoidScytheProjectileEntity.DATA_SpinCycleAmount);
            if (spinAmount > 0) {
                scythe.getEntityData().set(VoidScytheProjectileEntity.DATA_SpinCycleAmount, spinAmount - 1);
            }
            if (charge > 15) {
                double soundY = sourceentity.getY() + sourceentity.getBbHeight() * 0.75;
                if (!shieldBlocked) {
                    DamageSource ds = new DamageSource(
                            world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                                    .getHolderOrThrow(ResourceKey.create(Registries.DAMAGE_TYPE, BOSS_LURKER_DAMAGE))
                    );
                    sourceentity.hurt(ds, 5.0F);
                    Difficulty diff = world.getDifficulty();
                    if ((diff == Difficulty.NORMAL || diff == Difficulty.HARD) && sourceentity instanceof LivingEntity living) {
                        living.addEffect(new MobEffectInstance(MidnightlurkerModMobEffects.VOID_BOUND.get(), 210, 0, false, false));
                    }
                    scythe.getEntityData().set(VoidScytheProjectileEntity.DATA_CanAttack, 10);
                    canAttack = 10;
                    EntityFixHelper.playSoundAt(world, sourceentity.getX(), soundY, sourceentity.getZ(), SOUND_HIT, SoundSource.PLAYERS, 0.7F, 1.0F);
                } else {
                    if (sourceentity instanceof Player player) {
                        EntityFixHelper.damageShieldAndCooldown(player, 1, 0);
                    }
                    EntityFixHelper.playSoundAt(world, sourceentity.getX(), soundY, sourceentity.getZ(), SOUND_SHIELD, SoundSource.PLAYERS, 0.7F, 1.0F);
                    EntityFixHelper.playSoundAt(world, sourceentity.getX(), soundY, sourceentity.getZ(), SOUND_HIT, SoundSource.PLAYERS, 0.5F, 0.9F);
                    scythe.getEntityData().set(VoidScytheProjectileEntity.DATA_CanAttack, 10);
                    canAttack = 10;
                }
            }
        }

        if (charge > 15 && shieldBlocked && (canAttack > 5 || canAttack == 0) && sourceentity instanceof Player player) {
            Vec3 knock = EntityFixHelper.safeHorizontalKnockback(
                    scythe.getX(), scythe.getZ(), player.getX(), player.getZ(), 1.0, 0.3, scythe.getLookAngle()
            );
            Vec3 base = scythe.getDeltaMovement();
            player.setDeltaMovement(new Vec3(base.x + knock.x, 0.3, base.z + knock.z));
            player.hurtMarked = true;
        }
    }
}
