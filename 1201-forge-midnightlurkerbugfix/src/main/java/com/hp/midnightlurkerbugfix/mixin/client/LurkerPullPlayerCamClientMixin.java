package com.hp.midnightlurkerbugfix.mixin.client;

import com.hp.midnightlurkerbugfix.helper.ClientFixHelper;
import com.hp.midnightlurkerbugfix.helper.ProcFixHelper;
import net.mcreator.midnightlurker.procedures.LurkerPullPlayerCamProcProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraftforge.client.event.ViewportEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 LurkerPullPlayerCamProcProcedure：
 * 1. MCR-49 静态 RenderFog provider 回调结束立即置空并在退出世界时清理，消除 ClientLevel 内存泄漏；
 * 2. 修复 getEntityGameType 中 Minecraft.getInstance().getConnection() 未判空导致的断线/切维 NPE。
 */
@Mixin(value = LurkerPullPlayerCamProcProcedure.class, remap = false)
public abstract class LurkerPullPlayerCamClientMixin {
    @Shadow(remap = false)
    public static ViewportEvent.RenderFog provider;

    @Unique
    private static boolean mlbf$cleanupRegistered;

    @Inject(method = "renderFog", at = @At("TAIL"), remap = false)
    private static void mlbf$clearPullCamProvider(ViewportEvent.RenderFog event, CallbackInfo ci) {
        if (!mlbf$cleanupRegistered) {
            mlbf$cleanupRegistered = true;
            ClientFixHelper.registerClientCleanupHook(() -> provider = null);
        }
        provider = null;
    }

    @Inject(method = "getEntityGameType", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$safeClientGameType(Entity entity, CallbackInfoReturnable<GameType> cir) {
        cir.setReturnValue(ProcFixHelper.getEntityGameTypeSafe(entity));
    }
}
