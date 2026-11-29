package com.hp.midnightlurkerbugfix.mixin.procedures;

import com.hp.midnightlurkerbugfix.helper.ProcFixHelper;
import javax.annotation.Nullable;
import net.mcreator.midnightlurker.procedures.AdvancementBossesGetProcedure;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 AdvancementBossesGetProcedure（MCR-31）：
 * 授予 a_lost_war / withered 进度前判空 getAdvancement(...) != null，防止整合包移除进度后击杀监守者或凋灵崩服。
 */
@Mixin(value = AdvancementBossesGetProcedure.class, remap = false)
public abstract class AdvancementBossesGetProcedureMixin {
    @Unique
    private static final ResourceLocation MLBF$ADV_LOST_WAR = new ResourceLocation("midnightlurker", "a_lost_war");
    @Unique
    private static final ResourceLocation MLBF$ADV_WITHERED = new ResourceLocation("midnightlurker", "withered");

    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void mlbf$safeGrantBossAdvancements(
            @Nullable Event event,
            Entity entity,
            Entity sourceentity,
            CallbackInfo ci
    ) {
        ci.cancel();
        if (entity == null || !(sourceentity instanceof ServerPlayer player)) {
            return;
        }
        if (entity instanceof Warden) {
            if (!ProcFixHelper.hasAdvancementOrMissing(player, MLBF$ADV_LOST_WAR)) {
                ProcFixHelper.grantAdvancementSafe(player, MLBF$ADV_LOST_WAR);
            }
        } else if (entity instanceof WitherBoss) {
            if (!ProcFixHelper.hasAdvancementOrMissing(player, MLBF$ADV_WITHERED)) {
                ProcFixHelper.grantAdvancementSafe(player, MLBF$ADV_WITHERED);
            }
        }
    }
}
