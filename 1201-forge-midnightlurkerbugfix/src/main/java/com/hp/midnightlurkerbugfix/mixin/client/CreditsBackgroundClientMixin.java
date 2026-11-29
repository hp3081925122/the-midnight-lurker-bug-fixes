package com.hp.midnightlurkerbugfix.mixin.client;

import com.hp.midnightlurkerbugfix.helper.ClientFixHelper;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.mcreator.midnightlurker.procedures.CreditsBackgroundInitializeProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 修复 CreditsBackgroundInitializeProcedure 每帧传入 update = true 导致反复销毁并重建 GPU VertexBuffer，
 * 改为仅在首次构建或窗口尺寸改变时重建，并在退出世界时安全清理。
 */
@Mixin(value = CreditsBackgroundInitializeProcedure.class, remap = false)
public abstract class CreditsBackgroundClientMixin {
    @Shadow(remap = false)
    private static boolean begin(VertexFormat.Mode mode, VertexFormat format, boolean update) {
        return false;
    }

    @Shadow(remap = false)
    private static void clear() {
    }

    @Unique
    private static boolean mlbf$cleanupRegistered;

    @Redirect(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;)Lcom/mojang/blaze3d/vertex/VertexBuffer;",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/mcreator/midnightlurker/procedures/CreditsBackgroundInitializeProcedure;begin(Lcom/mojang/blaze3d/vertex/VertexFormat$Mode;Lcom/mojang/blaze3d/vertex/VertexFormat;Z)Z"
            ),
            remap = false
    )
    private static boolean mlbf$rebuildVboOnlyOnResize(VertexFormat.Mode mode, VertexFormat format, boolean update) {
        if (!mlbf$cleanupRegistered) {
            mlbf$cleanupRegistered = true;
            ClientFixHelper.registerClientCleanupHook(CreditsBackgroundClientMixin::clear);
        }
        boolean needUpdate = !ClientFixHelper.isClientFixEnabled() || ClientFixHelper.shouldRebuildCreditsVbo();
        return begin(mode, format, needUpdate);
    }
}
