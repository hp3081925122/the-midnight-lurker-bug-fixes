package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.entity.MidnightLurkerBossEntity;
import net.mcreator.midnightlurker.procedures.MidnightLurkerBossDiesProcedure;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MidnightLurkerBossDiesProcedure：
 * 1. 放行 BYPASSES_INVULNERABILITY（/kill 与虚空）避免 Boss 死锁不死（MCR-29）；
 * 2. 防止转阶段期间重复触发切音，并用定向停音/播音替代全服 /stopsound @a 与 /playsound @a。
 */
@Mixin(MidnightLurkerBossDiesProcedure.class)
public abstract class MidnightLurkerBossDiesProcedureMixin {
    @Unique
    private static final ResourceLocation MUSIC_BOSS = new ResourceLocation("midnightlurker", "music.boss");
    @Unique
    private static final ResourceLocation MUSIC_TENSION = new ResourceLocation("midnightlurker", "music.tension");

    @Inject(method = "onEntityDeath", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$allowBypassDeath(LivingDeathEvent event, CallbackInfo ci) {
        if (event == null || event.getEntity() == null) {
            return;
        }
        if (EntityFixHelper.bypassesInvulnerability(event.getSource())) {
            ci.cancel();
            return;
        }
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)
                && event.getEntity() instanceof MidnightLurkerBossEntity boss
                && boss.getEntityData().get(MidnightLurkerBossEntity.DATA_TransitionCutsceneTime) > 0) {
            event.setCanceled(true);
            boss.setHealth(1.0F);
            ci.cancel();
        }
    }

    @Redirect(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/commands/Commands;performPrefixedCommand(Lnet/minecraft/commands/CommandSourceStack;Ljava/lang/String;)I")
    )
    private static int midnightlurkerbugfix$replaceGlobalAudioCommands(Commands commands, CommandSourceStack stack, String command) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_MULTIPLAYER_STOPSOUND_AND_SHADER, true)) {
            return commands.performPrefixedCommand(stack, command);
        }
        Vec3 pos = stack.getPosition();
        if (command != null && command.contains("stopsound")) {
            EntityFixHelper.stopSoundForNearbyPlayers(stack.getLevel(), pos.x, pos.y, pos.z, 160.0, MUSIC_BOSS, null);
            return 1;
        }
        if (command != null && command.contains("music.tension")) {
            EntityFixHelper.playSoundAt(stack.getLevel(), pos.x, pos.y, pos.z, MUSIC_TENSION, SoundSource.RECORDS, 3.0F, 1.0F);
            return 1;
        }
        return commands.performPrefixedCommand(stack, command);
    }
}
