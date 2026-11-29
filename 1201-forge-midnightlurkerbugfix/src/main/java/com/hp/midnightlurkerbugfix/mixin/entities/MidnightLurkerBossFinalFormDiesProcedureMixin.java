package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.entity.MidnightLurkerBossFinalFormEntity;
import net.mcreator.midnightlurker.procedures.MidnightLurkerBossFinalFormDiesProcedure;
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
 * 修复 MidnightLurkerBossFinalFormDiesProcedure：
 * 1. 放行 BYPASSES_INVULNERABILITY（/kill 与虚空）（MCR-29）；
 * 2. 将硬编码 (0.5,65,0.5) 半径 150 无差别清空限制为仅虚空维度内清理本模组 Boss 战随从实体，防止蒸发主世界村民与驯服宠物；
 * 3. 定向停音替代全服 /stopsound @a，并避免死亡过场期间重复清场。
 */
@Mixin(MidnightLurkerBossFinalFormDiesProcedure.class)
public abstract class MidnightLurkerBossFinalFormDiesProcedureMixin {
    @Unique
    private static final ResourceLocation MUSIC_BOSS = new ResourceLocation("midnightlurker", "music.boss");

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
                && event.getEntity() instanceof MidnightLurkerBossFinalFormEntity boss
                && boss.getEntityData().get(MidnightLurkerBossFinalFormEntity.DATA_DeathCutsceneTime) > 0) {
            event.setCanceled(true);
            boss.setHealth(1.0F);
            ci.cancel();
        }
    }

    @Redirect(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;discard()V")
    )
    private static void midnightlurkerbugfix$restrictCleanupToVoidMinions(Entity target) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            target.discard();
            return;
        }
        if (EntityFixHelper.isTheVoid(target.level()) && EntityFixHelper.isLurkerCombatOwnedEntity(target)) {
            target.discard();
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
            EntityFixHelper.stopSoundForNearbyPlayers(stack.getLevel(), pos.x, pos.y, pos.z, 160.0, MUSIC_BOSS, null);
            return 1;
        }
        return commands.performPrefixedCommand(stack, command);
    }
}
