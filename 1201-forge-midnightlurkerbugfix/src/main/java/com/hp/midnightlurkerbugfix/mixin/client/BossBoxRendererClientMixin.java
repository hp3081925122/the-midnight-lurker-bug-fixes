package com.hp.midnightlurkerbugfix.mixin.client;

import com.hp.midnightlurkerbugfix.helper.ClientFixHelper;
import com.mojang.blaze3d.vertex.PoseStack;
import net.mcreator.midnightlurker.procedures.BossBoxRendererProcedure;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 BossBoxRendererProcedure 的静态 poseStack / projectionMatrix 引用滞留泄漏。
 */
@Mixin(value = BossBoxRendererProcedure.class, remap = false)
public abstract class BossBoxRendererClientMixin {
    @Shadow(remap = false)
    private static PoseStack poseStack;

    @Shadow(remap = false)
    private static Matrix4f projectionMatrix;

    @Unique
    private static boolean mlbf$cleanupRegistered;

    @Inject(method = "renderLevel", at = @At("TAIL"), remap = false)
    private static void mlbf$clearBossBoxMatrices(RenderLevelStageEvent event, CallbackInfo ci) {
        if (!mlbf$cleanupRegistered) {
            mlbf$cleanupRegistered = true;
            ClientFixHelper.registerClientCleanupHook(() -> {
                poseStack = null;
                projectionMatrix = null;
            });
        }
        poseStack = null;
        projectionMatrix = null;
    }
}
