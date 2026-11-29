package com.hp.midnightlurkerbugfix.mixin.procedures;

import com.hp.midnightlurkerbugfix.helper.ProcFixHelper;
import net.mcreator.midnightlurker.procedures.MidnightLurkerBossFinalFormOnEntityTickUpdateProcedure;
import net.mcreator.midnightlurker.procedures.MidnightLurkerBossOnEntityTickUpdateProcedure;
import net.mcreator.midnightlurker.procedures.MidnightLurkerDisappearProcedure;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 拦截 Boss 刻更新与潜伏者消失过程中的全服 /stopsound @a 命令，
 * 改为仅向附近受影响玩家发送定向 ClientboundStopSoundPacket。
 */
@Mixin({
        MidnightLurkerBossFinalFormOnEntityTickUpdateProcedure.class,
        MidnightLurkerBossOnEntityTickUpdateProcedure.class,
        MidnightLurkerDisappearProcedure.class
})
public abstract class StopsoundTickProceduresMixin {
    @Redirect(
            method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/commands/Commands;performPrefixedCommand(Lnet/minecraft/commands/CommandSourceStack;Ljava/lang/String;)I"
            )
    )
    private static int mlbf$redirectTickStopsound(Commands commands, CommandSourceStack source, String command) {
        return ProcFixHelper.interceptStopsoundCommand(source, command, null, 180.0);
    }
}
