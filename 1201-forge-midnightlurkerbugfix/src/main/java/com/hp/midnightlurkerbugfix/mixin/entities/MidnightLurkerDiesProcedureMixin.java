package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.procedures.MidnightLurkerDiesProcedure;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MidnightLurkerDiesProcedure：
 * 1. 放行 BYPASSES_INVULNERABILITY（/kill 与虚空）（MCR-29）；
 * 2. 将 /stopsound @a 改为仅对附近玩家定向停音。
 */
@Mixin(MidnightLurkerDiesProcedure.class)
public abstract class MidnightLurkerDiesProcedureMixin {
    @Unique
    private static final ResourceLocation MUSIC_CHASE = new ResourceLocation("midnightlurker", "music.lurker_chase");
    @Unique
    private static final ResourceLocation MUSIC_CHASE_EXT = new ResourceLocation("midnightlurker", "music.lurker_chase_extended");

    @Inject(method = "onEntityDeath", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$allowBypassDeath(LivingDeathEvent event, CallbackInfo ci) {
        if (event != null && EntityFixHelper.bypassesInvulnerability(event.getSource())) {
            ci.cancel();
        }
    }

    @Redirect(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/commands/Commands;performPrefixedCommand(Lnet/minecraft/commands/CommandSourceStack;Ljava/lang/String;)I")
    )
    private static int midnightlurkerbugfix$replaceGlobalStopsound(Commands commands, CommandSourceStack stack, String command) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_MULTIPLAYER_STOPSOUND_AND_SHADER, true)) {
            return commands.performPrefixedCommand(stack, command);
        }
        if (command != null && command.contains("stopsound")) {
            Vec3 pos = stack.getPosition();
            ResourceLocation sound = command.contains("extended") ? MUSIC_CHASE_EXT : MUSIC_CHASE;
            EntityFixHelper.stopSoundForNearbyPlayers(stack.getLevel(), pos.x, pos.y, pos.z, 64.0, sound, null);
            return 1;
        }
        return commands.performPrefixedCommand(stack, command);
    }
}
