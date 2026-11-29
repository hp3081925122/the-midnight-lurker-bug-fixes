package com.hp.midnightlurkerbugfix.mixin.procedures;

import com.hp.midnightlurkerbugfix.helper.ProcFixHelper;
import net.mcreator.midnightlurker.network.MidnightlurkerModVariables;
import net.mcreator.midnightlurker.procedures.SurveyorOnEntityTickUpdateProcedure;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 SurveyorOnEntityTickUpdateProcedure：
 * 1. 客户端直接早退，防止双端重复改数据与发包；
 * 2. 拦截 /stopsound @a 改为仅向附近玩家发定向停音包；
 * 3. 修复被凝视期间每刻无条件对 SurveyerObservingYou 调 markSyncDirty() 的同步风暴。
 */
@Mixin(SurveyorOnEntityTickUpdateProcedure.class)
public abstract class SurveyorOnEntityTickUpdateProcedureMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$skipClientSide(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (ProcFixHelper.isTpsFixEnabled() && (world == null || world.isClientSide())) {
            ci.cancel();
        }
    }

    @Redirect(
            method = "execute",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/commands/Commands;performPrefixedCommand(Lnet/minecraft/commands/CommandSourceStack;Ljava/lang/String;)I"
            )
    )
    private static int mlbf$redirectStopsound(Commands commands, CommandSourceStack source, String command) {
        return ProcFixHelper.interceptStopsoundCommand(source, command, null, 96.0);
    }

    @Inject(method = "lambda$execute$3", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$throttleSurveyorSync(MidnightlurkerModVariables.PlayerVariables capability, CallbackInfo ci) {
        if (!ProcFixHelper.isTpsFixEnabled()) {
            return;
        }
        boolean shouldSync = capability.SurveyerObservingYou < 40.0;
        capability.SurveyerObservingYou = 60.0;
        if (shouldSync) {
            capability.markSyncDirty();
        }
        ci.cancel();
    }
}
