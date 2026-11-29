package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.init.MidnightlurkerModItems;
import net.mcreator.midnightlurker.procedures.PlayerTakesDamageWithWingsProcedure;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

/**
 * 修复 PlayerTakesDamageWithWingsProcedure：
 * 1. 增加 !world.isClientSide() 守卫防止客户端污染全局 workQueue（MCR-01）；
 * 2. 用直接倍增 LivingHurtEvent 伤害与 ThreadLocal 重入锁替代 1 tick 延迟同源 hurt 递归放大（MCR-28）；
 * 3. 用原生播音替代 /playsound 命令（MCR-34）。
 */
@Mixin(PlayerTakesDamageWithWingsProcedure.class)
public abstract class PlayerTakesDamageWithWingsProcedureMixin {
    @Unique
    private static final ResourceLocation SOUND_UNHOLY_HIT = new ResourceLocation("midnightlurker", "item.radiant_wings.unholy_hit");

    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/entity/Entity;D)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void midnightlurkerbugfix$safeWingsExtraDamage(
            @Nullable Event event, LevelAccessor world, DamageSource damagesource, Entity entity, double amount, CallbackInfo ci
    ) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            return;
        }
        ci.cancel();
        if (!(world instanceof ServerLevel serverLevel) || damagesource == null || !(entity instanceof Player player)) {
            return;
        }
        if (EntityFixHelper.isWingsHurtReentering() || EntityFixHelper.bypassesInvulnerability(damagesource)) {
            return;
        }
        if (!player.isAlive() || player.getItemBySlot(EquipmentSlot.CHEST).getItem() != MidnightlurkerModItems.ANGEL_CHESTPLATE.get()) {
            return;
        }
        if (serverLevel.getRandom().nextDouble() <= 0.93) {
            return;
        }
        if (event instanceof LivingHurtEvent hurtEvent) {
            hurtEvent.setAmount((float) (amount * 2.5));
        } else {
            EntityFixHelper.setWingsHurtReentering(true);
            try {
                player.hurt(damagesource, (float) (amount * 2.5));
            } finally {
                EntityFixHelper.setWingsHurtReentering(false);
            }
        }
        EntityFixHelper.playSoundAt(
                serverLevel, player.getX(), player.getY() + player.getBbHeight() * 0.5, player.getZ(),
                SOUND_UNHOLY_HIT, SoundSource.PLAYERS, 0.7F, 1.0F
        );
    }
}
