package com.hp.midnightlurkerbugfix.mixin.client;

import com.hp.midnightlurkerbugfix.helper.ClientFixHelper;
import java.util.Map;
import net.mcreator.midnightlurker.procedures.GloomstoneAlterGuiTextProcedure;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.ScreenEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 清理 GloomstoneAlterGuiTextProcedure 静态 guiGraphics 与实体缓存 Map 引用，防止退档后内存泄漏。
 */
@Mixin(value = GloomstoneAlterGuiTextProcedure.class, remap = false)
public abstract class GloomstoneAlterGuiTextClientMixin {
    @Shadow(remap = false)
    private static GuiGraphics guiGraphics;

    @Shadow(remap = false)
    private static Map<EntityType, Entity> data;

    @Unique
    private static boolean mlbf$cleanupRegistered;

    @Inject(method = "renderGUI", at = @At("TAIL"), remap = false)
    private static void mlbf$clearAfterGui(RenderGuiEvent.Pre event, CallbackInfo ci) {
        mlbf$ensureCleanup();
        guiGraphics = null;
    }

    @Inject(method = "renderScreen", at = @At("TAIL"), remap = false)
    private static void mlbf$clearAfterScreen(ScreenEvent.Render.Post event, CallbackInfo ci) {
        mlbf$ensureCleanup();
        guiGraphics = null;
    }

    @Unique
    private static void mlbf$ensureCleanup() {
        if (!mlbf$cleanupRegistered) {
            mlbf$cleanupRegistered = true;
            ClientFixHelper.registerClientCleanupHook(() -> {
                guiGraphics = null;
                if (data != null) {
                    data.clear();
                }
            });
        }
    }
}
