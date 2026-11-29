package com.hp.midnightlurkerbugfix.mixin.client;

import com.hp.midnightlurkerbugfix.helper.ClientFixHelper;
import net.mcreator.midnightlurker.procedures.InsanityFogColorProcedure;
import net.minecraftforge.client.event.ViewportEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 InsanityFogColorProcedure 的 MCR-49 静态事件对象内存泄漏：
 * 回调结束后立即置空静态 provider，并在退出存档/卸载客户端世界时兜底清理。
 */
@Mixin(value = InsanityFogColorProcedure.class, remap = false)
public abstract class InsanityFogColorClientMixin {
    @Shadow(remap = false)
    public static ViewportEvent.ComputeFogColor provider;

    @Unique
    private static boolean mlbf$cleanupRegistered;

    @Inject(method = "computeFogColor", at = @At("TAIL"), remap = false)
    private static void mlbf$clearFogColorProvider(ViewportEvent.ComputeFogColor event, CallbackInfo ci) {
        if (!mlbf$cleanupRegistered) {
            mlbf$cleanupRegistered = true;
            ClientFixHelper.registerClientCleanupHook(() -> provider = null);
        }
        provider = null;
    }
}
