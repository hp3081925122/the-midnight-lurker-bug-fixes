package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.init.MidnightlurkerModItems;
import net.mcreator.midnightlurker.procedures.EntityDiesToOnyxWeaponProcedure;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

/**
 * 修复 EntityDiesToOnyxWeaponProcedure：
 * 1. 增加服务端守卫，修复 ItemStack#hurt(-60..-1) 使耐久损坏值变为负数的问题（MCR-23）；
 * 2. 将 setHealth(health + 2.0F) 改为 living.heal(2.0F)，遵守禁疗与回血事件（MCR-28）。
 */
@Mixin(EntityDiesToOnyxWeaponProcedure.class)
public abstract class EntityDiesToOnyxWeaponProcedureMixin {
    @Unique
    private static final ResourceLocation SOUND_SWORD_HEAL = new ResourceLocation("midnightlurker", "item.void_onyx_sword.heal");

    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void midnightlurkerbugfix$safeOnyxWeaponKill(
            @Nullable Event event, LevelAccessor world, double x, double y, double z, Entity entity, Entity sourceentity, CallbackInfo ci
    ) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            return;
        }
        ci.cancel();
        if (!(world instanceof ServerLevel serverLevel) || !(entity instanceof Monster) || !(sourceentity instanceof LivingEntity attacker)) {
            return;
        }
        ItemStack mainHand = attacker.getMainHandItem();
        if (mainHand.is(MidnightlurkerModItems.VOID_ONYX_SWORD.get())
                && mainHand.isDamaged()
                && serverLevel.getRandom().nextDouble() < 0.3) {
            int repair = Mth.nextInt(serverLevel.getRandom(), 1, 60);
            mainHand.setDamageValue(Math.max(0, mainHand.getDamageValue() - repair));
            EntityFixHelper.playSoundAt(
                    serverLevel, x, y + attacker.getBbHeight() * 0.7, z,
                    SOUND_SWORD_HEAL, SoundSource.PLAYERS, 1.0F, 1.0F
            );
        }
        if (mainHand.is(MidnightlurkerModItems.VOID_ONYX_SCYTHE.get())
                && attacker.getHealth() < attacker.getMaxHealth()
                && serverLevel.getRandom().nextDouble() < 0.4) {
            attacker.heal(2.0F);
        }
    }
}
