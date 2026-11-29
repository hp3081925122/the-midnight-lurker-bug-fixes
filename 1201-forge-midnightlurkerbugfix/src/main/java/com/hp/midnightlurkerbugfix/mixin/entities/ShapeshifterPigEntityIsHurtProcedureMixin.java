package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.configuration.LurkerConfigConfiguration;
import net.mcreator.midnightlurker.entity.MidnightLurkerEntity;
import net.mcreator.midnightlurker.init.MidnightlurkerModEntities;
import net.mcreator.midnightlurker.procedures.ShapeshifterPigEntityIsHurtProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 4 种动物伪装怪受击变身过程：增加服务端与 !isRemoved() 幂等锁（MCR-16），
 * 用原生播音替代 /playsound @p 命令（MCR-34），并直接初始化新生成的潜伏者实体。
 */
@Mixin(ShapeshifterPigEntityIsHurtProcedure.class)
public abstract class ShapeshifterPigEntityIsHurtProcedureMixin {
    @Unique
    private static final ResourceLocation SOUND_SCARE = new ResourceLocation("midnightlurker", "entity.shapeshifter.scare");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$safeAnimalTransform(
            LevelAccessor world, double x, double y, double z, Entity entity, Entity sourceentity, CallbackInfo ci
    ) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            return;
        }
        ci.cancel();
        if (!(world instanceof ServerLevel serverLevel) || entity == null || sourceentity == null) {
            return;
        }
        if (entity.isRemoved() || !entity.isAlive()) {
            return;
        }
        if (EntityFixHelper.findNearestPlayer(serverLevel, entity.getX(), entity.getY(), entity.getZ(), 5.0, false) == null) {
            return;
        }
        if (EntityFixHelper.countNearbyEntities(serverLevel, MidnightLurkerEntity.class, x, y, z, 2.0) > 0) {
            return;
        }

        double ex = entity.getX();
        double ey = entity.getY();
        double ez = entity.getZ();
        float yaw = entity.getYRot();
        float pitch = entity.getXRot();
        entity.discard();

        serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, ex, ey, ez, 100, 0.3, 1.5, 0.3, 0.01);
        EntityFixHelper.playSoundAt(serverLevel, x, y + 1.0, z, SOUND_SCARE, SoundSource.RECORDS, 1.0F, 1.0F);

        Entity spawned = MidnightlurkerModEntities.MIDNIGHT_LURKER.get().spawn(serverLevel, BlockPos.containing(ex, ey, ez), MobSpawnType.MOB_SUMMONED);
        if (spawned instanceof MidnightLurkerEntity lurker) {
            lurker.setYRot(yaw);
            lurker.setYBodyRot(yaw);
            lurker.setYHeadRot(yaw);
            lurker.setXRot(pitch);
            lurker.getEntityData().set(MidnightLurkerEntity.DATA_AI, 6);
            if (sourceentity instanceof LivingEntity livingSource) {
                lurker.setTarget(livingSource);
            }
            if (LurkerConfigConfiguration.LURKER_VOICE_LINES.get()) {
                lurker.getEntityData().set(MidnightLurkerEntity.DATA_ShapeshifterKillLimeTime, 300);
            }
        }
    }
}
