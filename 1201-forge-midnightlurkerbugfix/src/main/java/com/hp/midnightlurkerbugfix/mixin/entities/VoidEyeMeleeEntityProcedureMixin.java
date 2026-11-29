package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import net.mcreator.midnightlurker.entity.VoidEyeEntity;
import net.mcreator.midnightlurker.procedures.VoidEyeMeleeEntityProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

/**
 * 修复 VoidEye 近战命中后将 DATA_SwoopInMeleeTime 误写到受击者 entity 而非攻击者 sourceentity 的 Bug。
 */
@Mixin(VoidEyeMeleeEntityProcedure.class)
public abstract class VoidEyeMeleeEntityProcedureMixin {
    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void midnightlurkerbugfix$fixVoidEyeMeleeReset(@Nullable Event event, Entity entity, Entity sourceentity, CallbackInfo ci) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            return;
        }
        ci.cancel();
        if (entity == null || !(sourceentity instanceof VoidEyeEntity voidEye)) {
            return;
        }
        if (voidEye.getEntityData().get(VoidEyeEntity.DATA_SwoopInMeleeTime) != 0) {
            voidEye.getEntityData().set(VoidEyeEntity.DATA_SwoopInMeleeTime, 0);
        }
    }
}
