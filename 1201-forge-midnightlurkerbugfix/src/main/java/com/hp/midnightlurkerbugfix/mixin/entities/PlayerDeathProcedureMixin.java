package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.procedures.PlayerDeathProcedure;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 PlayerDeathProcedure：
 * 1. 入口检查 event.isCanceled()，避免与图腾免死事件竞态导致提前清场；
 * 2. 限制 150 格无差别 discard() 仅清理本模组潜伏者/Boss/幻影实体，绝不蒸发玩家驯服宠物与盔甲架；
 * 3. 将 /stopsound @a 与 @p 改为定向停音包。
 */
@Mixin(PlayerDeathProcedure.class)
public abstract class PlayerDeathProcedureMixin {
    @Unique
    private static final ResourceLocation MUSIC_BOSS = new ResourceLocation("midnightlurker", "music.boss");
    @Unique
    private static final ResourceLocation MUSIC_CHASE = new ResourceLocation("midnightlurker", "music.lurker_chase");
    @Unique
    private static final ResourceLocation MUSIC_CHASE_EXT = new ResourceLocation("midnightlurker", "music.lurker_chase_extended");

    @Inject(method = "onEntityDeath", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$skipCanceledOrClient(LivingDeathEvent event, CallbackInfo ci) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            return;
        }
        if (event == null || event.isCanceled() || event.getEntity() == null || event.getEntity().level().isClientSide()) {
            ci.cancel();
        }
    }

    @Redirect(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/entity/Entity;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;discard()V")
    )
    private static void midnightlurkerbugfix$onlyDiscardLurkerEntities(Entity target) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            target.discard();
            return;
        }
        if (EntityFixHelper.isLurkerCombatOwnedEntity(target)) {
            target.discard();
        }
    }

    @Redirect(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/entity/Entity;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/commands/Commands;performPrefixedCommand(Lnet/minecraft/commands/CommandSourceStack;Ljava/lang/String;)I")
    )
    private static int midnightlurkerbugfix$replaceStopsoundCommands(Commands commands, CommandSourceStack stack, String command) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_MULTIPLAYER_STOPSOUND_AND_SHADER, true)) {
            return commands.performPrefixedCommand(stack, command);
        }
        if (command != null && command.contains("stopsound")) {
            ResourceLocation sound = command.contains("music.boss")
                    ? MUSIC_BOSS
                    : (command.contains("extended") ? MUSIC_CHASE_EXT : MUSIC_CHASE);
            Vec3 pos = stack.getPosition();
            double radius = command.contains("@a") ? 160.0 : 32.0;
            EntityFixHelper.stopSoundForNearbyPlayers(stack.getLevel(), pos.x, pos.y, pos.z, radius, sound, null);
            return 1;
        }
        return commands.performPrefixedCommand(stack, command);
    }
}
