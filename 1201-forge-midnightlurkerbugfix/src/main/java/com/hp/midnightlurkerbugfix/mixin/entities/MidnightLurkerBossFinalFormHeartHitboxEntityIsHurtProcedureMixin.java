package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.procedures.MidnightLurkerBossFinalFormHeartHitboxEntityIsHurtProcedure;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MidnightLurkerBossFinalFormHeartHitboxEntityIsHurtProcedure：
 * 放行 BYPASSES_INVULNERABILITY（/kill 与虚空），禁止通过 "kill " 命令反杀 300 格全体玩家（MCR-29 / MCR-34）。
 */
@Mixin(MidnightLurkerBossFinalFormHeartHitboxEntityIsHurtProcedure.class)
public abstract class MidnightLurkerBossFinalFormHeartHitboxEntityIsHurtProcedureMixin {
    @Inject(method = "onEntityAttacked", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$allowBypassHurt(LivingAttackEvent event, CallbackInfo ci) {
        if (event != null && EntityFixHelper.bypassesInvulnerability(event.getSource())) {
            ci.cancel();
        }
    }

    @Redirect(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;D)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/commands/Commands;performPrefixedCommand(Lnet/minecraft/commands/CommandSourceStack;Ljava/lang/String;)I")
    )
    private static int midnightlurkerbugfix$blockMassKillCommand(Commands commands, CommandSourceStack stack, String command) {
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.ALLOW_BYPASS_INVULNERABILITY, true)
                && command != null && command.startsWith("kill ")) {
            return 0;
        }
        return commands.performPrefixedCommand(stack, command);
    }
}
