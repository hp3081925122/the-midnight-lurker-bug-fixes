package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.init.MidnightlurkerModItems;
import net.mcreator.midnightlurker.network.MidnightlurkerModVariables;
import net.mcreator.midnightlurker.procedures.PlayerDiesWithTotemProcedure;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

/**
 * 修复 PlayerDiesWithTotemProcedure：
 * 1. 放行 BYPASSES_INVULNERABILITY（/kill 与虚空），避免虚空或命令白烧图腾（MCR-29）；
 * 2. 4 处 getAdvancement 判空，防止数据包删除原版进度导致崩服（MCR-31）；
 * 3. 单次死亡至多消耗 1 个图腾且用 shrink(1) 替代覆盖空气，防止双烧与吞堆叠（MCR-23）；
 * 4. 清仇恨改为定向扫描 Mob.class（MCR-32）。
 */
@Mixin(PlayerDiesWithTotemProcedure.class)
public abstract class PlayerDiesWithTotemProcedureMixin {
    @Unique
    private static final ResourceLocation TOTEM_ADVANCEMENT = new ResourceLocation("minecraft", "adventure/totem_of_undying");
    @Unique
    private static final ResourceLocation SOUND_TOTEM_USE = new ResourceLocation("item.totem.use");

    @Inject(method = "onEntityDeath", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$guardBypassAndClient(LivingDeathEvent event, CallbackInfo ci) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            return;
        }
        if (event == null || event.getEntity() == null || event.getEntity().level().isClientSide() || event.isCanceled()) {
            ci.cancel();
            return;
        }
        if (EntityFixHelper.bypassesInvulnerability(event.getSource())) {
            ci.cancel();
        }
    }

    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void midnightlurkerbugfix$safeTotemTrigger(
            @Nullable Event event, LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            return;
        }
        ci.cancel();
        if (!(world instanceof ServerLevel serverLevel) || !(entity instanceof Player player)) {
            return;
        }
        if (event != null && event.isCanceled()) {
            return;
        }
        if (event instanceof LivingDeathEvent deathEvent && EntityFixHelper.bypassesInvulnerability(deathEvent.getSource())) {
            return;
        }

        Item sacrificialItem = MidnightlurkerModItems.SACRIFICIAL_TOTEM.get();
        Item resurrectionItem = MidnightlurkerModItems.TOTEM_OF_RESURRECTION.get();

        InteractionHand matchedHand = null;
        boolean isResurrection = false;

        ItemStack mainHand = player.getMainHandItem();
        ItemStack offHand = player.getOffhandItem();
        if (mainHand.is(sacrificialItem)) {
            matchedHand = InteractionHand.MAIN_HAND;
        } else if (offHand.is(sacrificialItem)) {
            matchedHand = InteractionHand.OFF_HAND;
        } else if (mainHand.is(resurrectionItem)) {
            matchedHand = InteractionHand.MAIN_HAND;
            isResurrection = true;
        } else if (offHand.is(resurrectionItem)) {
            matchedHand = InteractionHand.OFF_HAND;
            isResurrection = true;
        }

        if (matchedHand == null) {
            return;
        }

        boolean finalIsResurrection = isResurrection;
        player.getCapability(MidnightlurkerModVariables.PLAYER_VARIABLES).ifPresent(capability -> {
            if (finalIsResurrection) {
                capability.RessurectionTotemAnimationTime = 2.0;
            } else {
                capability.SacrificialTotemAnimationTime = 2.0;
            }
            capability.markSyncDirty();
        });

        player.setHealth(isResurrection ? 16.0F : 4.0F);
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 1));
        if (isResurrection) {
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 150, 0));
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 1));
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 300, 0));
        }

        serverLevel.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, x, y + 1.0, z, 30, 0.0, 0.0, 0.0, 0.5);
        if (event != null) {
            if (event.isCancelable()) {
                event.setCanceled(true);
            } else if (event.hasResult()) {
                event.setResult(Event.Result.DENY);
            }
        }
        EntityFixHelper.playSoundAt(serverLevel, x, y, z, SOUND_TOTEM_USE, SoundSource.PLAYERS, 1.0F, 1.0F);

        // 安全扣除 1 个图腾，避免覆盖整组堆叠
        ItemStack consumed = player.getItemInHand(matchedHand);
        consumed.shrink(1);
        player.getInventory().setChanged();

        if (isResurrection) {
            Vec3 center = new Vec3(x, y, z);
            for (Mob mob : serverLevel.getEntitiesOfClass(Mob.class, new AABB(center, center).inflate(20.0), m -> m.getTarget() == player)) {
                mob.setTarget(null);
            }
        }

        // 进度对象严格判空，防止整合包移除原版进度时 NPE 崩服
        if (player instanceof ServerPlayer serverPlayer && serverPlayer.server != null) {
            Advancement adv = serverPlayer.server.getAdvancements().getAdvancement(TOTEM_ADVANCEMENT);
            if (adv != null) {
                AdvancementProgress progress = serverPlayer.getAdvancements().getOrStartProgress(adv);
                if (!progress.isDone()) {
                    for (String criteria : progress.getRemainingCriteria()) {
                        serverPlayer.getAdvancements().award(adv, criteria);
                    }
                }
            }
        }
    }
}
