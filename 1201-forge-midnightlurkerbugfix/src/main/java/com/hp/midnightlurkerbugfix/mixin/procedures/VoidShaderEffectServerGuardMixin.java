package com.hp.midnightlurkerbugfix.mixin.procedures;

import javax.annotation.Nullable;
import net.mcreator.midnightlurker.procedures.VoidShaderEffectProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 专用服与服务端侧拦截 VoidShaderEffectProcedure（MCR-03）：
 * 服务端立刻早退，绝不进入引用 Minecraft.getInstance() 的字节码分支；
 * 客户端本地玩家隔离与着色器切换由 mixin/client/VoidShaderClientMixin 接管。
 */
@Mixin(value = VoidShaderEffectProcedure.class, remap = false)
public abstract class VoidShaderEffectServerGuardMixin {
    @Inject(method = "onPlayerTick", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$cancelOnServerTick(TickEvent.PlayerTickEvent event, CallbackInfo ci) {
        if (event == null || event.player == null || !event.player.level().isClientSide()) {
            ci.cancel();
        }
    }

    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void mlbf$cancelOnServerExecute(@Nullable Event event, LevelAccessor world, Entity entity, CallbackInfo ci) {
        if (world == null || !world.isClientSide() || entity == null) {
            ci.cancel();
        }
    }
}
