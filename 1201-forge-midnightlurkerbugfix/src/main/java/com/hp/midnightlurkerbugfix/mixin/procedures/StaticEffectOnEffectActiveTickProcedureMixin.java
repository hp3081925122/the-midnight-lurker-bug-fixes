package com.hp.midnightlurkerbugfix.mixin.procedures;

import com.hp.midnightlurkerbugfix.helper.ProcFixHelper;
import net.mcreator.midnightlurker.network.MidnightlurkerModVariables;
import net.mcreator.midnightlurker.procedures.StaticEffectOnEffectActiveTickProcedure;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 StaticEffectOnEffectActiveTickProcedure 每刻双端无条件 markSyncDirty() 同步风暴，
 * 并用直接服务端播音替代 Brigadier /playsound 命令解析。
 */
@Mixin(value = StaticEffectOnEffectActiveTickProcedure.class, remap = false)
public abstract class StaticEffectOnEffectActiveTickProcedureMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$optimizedStaticTick(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!ProcFixHelper.isTpsFixEnabled()) {
            return;
        }
        ci.cancel();
        if (entity == null || world == null || world.isClientSide()) {
            return;
        }

        entity.getCapability(MidnightlurkerModVariables.PLAYER_VARIABLES).ifPresent(capability -> {
            boolean needSync = false;
            if (capability.StaticRender <= 0.0) {
                capability.StaticRender = Mth.nextInt(entity.level().getRandom(), 20, 45);
                needSync = true;
            }
            if (capability.StaticRender > 0.0) {
                capability.StaticRender -= 1.0;
                // 仅在起始、触发点、结束点或每 4 刻同步，大幅削减同步包同时保持视觉节奏
                int val = (int) capability.StaticRender;
                if (val == 0 || val == 10 || (val % 4) == 0) {
                    needSync = true;
                }
            }
            if (needSync) {
                capability.markSyncDirty();
            }
            if (capability.StaticRender == 10.0 && world instanceof ServerLevel serverLevel) {
                ProcFixHelper.playSoundSafe(serverLevel, x, y, z, "midnightlurker:ui.lurker_eyes_static", SoundSource.RECORDS, 1.0F, 1.0F);
            }
        });
    }
}
