package com.hp.midnightlurkerbugfix.mixin.procedures;

import com.hp.midnightlurkerbugfix.helper.ProcFixHelper;
import javax.annotation.Nullable;
import net.mcreator.midnightlurker.procedures.ItemRecipesGetProcedure;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 ItemRecipesGetProcedure：
 * 1. 仅在服务端 ServerPlayer 上执行，并每 40 刻（2 秒）节流一次，消除每刻 4000+ 格背包全量扫描；
 * 2. 拦截 hasEntityRecipe 彻底移除对客户端 LocalPlayer 的引用（MCR-03 专用服崩溃防护）。
 */
@Mixin(value = ItemRecipesGetProcedure.class, remap = false)
public abstract class ItemRecipesGetProcedureMixin {
    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void mlbf$throttleServerRecipeScan(@Nullable Event event, Entity entity, CallbackInfo ci) {
        if (!(entity instanceof ServerPlayer serverPlayer)) {
            ci.cancel();
            return;
        }
        if (ProcFixHelper.isTpsFixEnabled() && (serverPlayer.tickCount % 40) != 0) {
            ci.cancel();
        }
    }

    @Inject(method = "hasEntityRecipe", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$safeHasEntityRecipe(Entity entity, ResourceLocation recipe, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(ProcFixHelper.hasServerRecipeSafe(entity, recipe));
    }
}
