package com.hp.midnightlurkerbugfix.mixin.client;

import com.hp.midnightlurkerbugfix.helper.ClientFixHelper;
import java.util.Map;
import net.mcreator.midnightlurker.init.MidnightlurkerModMobEffects;
import net.mcreator.midnightlurker.procedures.RenderFiguresEffectProcedure;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 RenderFiguresEffectProcedure（MCR-49 + MCR-39 + 空指针）：
 * 1. camera.getEntity() 判空，未持有 INSANITY_FIGURES 效果时提前返回不污染 GL 状态；
 * 2. 回调结束立即置空静态 provider，并在退出存档时清空静态实体缓存 Map 防止 ClientLevel 泄漏。
 */
@Mixin(value = RenderFiguresEffectProcedure.class, remap = false)
public abstract class RenderFiguresEffectClientMixin {
    @Shadow(remap = false)
    private static RenderLevelStageEvent provider;

    @Shadow(remap = false)
    private static Map<EntityType, Entity> data;

    @Unique
    private static boolean mlbf$cleanupRegistered;

    @Inject(method = "renderModels", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$guardBeforeRenderFigures(RenderLevelStageEvent event, CallbackInfo ci) {
        if (!mlbf$cleanupRegistered) {
            mlbf$cleanupRegistered = true;
            ClientFixHelper.registerClientCleanupHook(() -> {
                provider = null;
                if (data != null) {
                    data.clear();
                }
            });
        }
        if (!ClientFixHelper.isClientFixEnabled()) {
            return;
        }
        if (event == null || event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            ci.cancel();
            return;
        }
        if (Minecraft.getInstance().level == null || event.getCamera() == null) {
            ci.cancel();
            return;
        }
        Entity entity = event.getCamera().getEntity();
        if (!(entity instanceof LivingEntity living) || !living.hasEffect(MidnightlurkerModMobEffects.INSANITY_FIGURES.get())) {
            ci.cancel();
        }
    }

    @Inject(method = "renderModels", at = @At("TAIL"), remap = false)
    private static void mlbf$clearFiguresProvider(RenderLevelStageEvent event, CallbackInfo ci) {
        provider = null;
    }
}
