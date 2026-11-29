package com.hp.midnightlurkerbugfix.mixin.client;

import com.hp.midnightlurkerbugfix.helper.ClientFixHelper;
import javax.annotation.Nullable;
import net.mcreator.midnightlurker.procedures.VoidShaderEffectProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 客户端接管 VoidShaderEffectProcedure：
 * 仅对本地玩家切换 surveyorjitter / voiddimefts 着色器，彻底消除联机远端玩家每刻互相销毁并重建 PostChain 的帧率暴跌问题。
 */
@Mixin(value = VoidShaderEffectProcedure.class, remap = false)
public abstract class VoidShaderClientMixin {
    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void mlbf$localPlayerOnlyVoidShader(@Nullable Event event, LevelAccessor world, Entity entity, CallbackInfo ci) {
        if (!ClientFixHelper.isMultiplayerFixEnabled()) {
            return;
        }
        ci.cancel();
        if (world != null && world.isClientSide() && entity != null) {
            ClientFixHelper.updateVoidShaderForLocalPlayer(entity);
        }
    }
}
