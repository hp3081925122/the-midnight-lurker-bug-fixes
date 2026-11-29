package com.hp.midnightlurkerbugfix.mixin.procedures;

import net.mcreator.midnightlurker.procedures.RadiantWingsDashOnKeyPressedProcedure;
import net.mcreator.midnightlurker.procedures.RadiantWingsDoubleJumpOnKeyPressedProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复光辉之翼冲刺与二段跳在服务端修改玩家速度后漏设 player.hurtMarked = true，
 * 导致联机环境下客户端速度不同步拉回的问题。
 */
@Mixin(value = {
        RadiantWingsDashOnKeyPressedProcedure.class,
        RadiantWingsDoubleJumpOnKeyPressedProcedure.class
}, remap = false)
public abstract class RadiantWingsMovementSyncMixin {
    @Inject(method = "execute", at = @At("TAIL"), remap = false)
    private static void mlbf$markPlayerVelocityDirty(LevelAccessor world, Entity entity, CallbackInfo ci) {
        if (world != null && !world.isClientSide() && entity instanceof Player player) {
            player.hurtMarked = true;
        }
    }
}
