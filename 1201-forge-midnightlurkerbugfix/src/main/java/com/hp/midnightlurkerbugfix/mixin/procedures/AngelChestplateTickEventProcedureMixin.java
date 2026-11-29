package com.hp.midnightlurkerbugfix.mixin.procedures;

import com.hp.midnightlurkerbugfix.helper.ProcFixHelper;
import net.mcreator.midnightlurker.init.MidnightlurkerModItems;
import net.mcreator.midnightlurker.init.MidnightlurkerModMobEffects;
import net.mcreator.midnightlurker.network.MidnightlurkerModVariables;
import net.mcreator.midnightlurker.procedures.AngelChestplateTickEventProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 AngelChestplateTickEventProcedure（MCR-22 / MCR-23）：
 * 1. 只读路径使用 getTag() 判断 hasJumpscared，避免无条件 getOrCreateTag() 污染 NBT；
 * 2. 耐久修复改用安全钳制 setDamageValue(Math.max(0, damage - 1))，避免负耐久越界。
 */
@Mixin(value = AngelChestplateTickEventProcedure.class, remap = false)
public abstract class AngelChestplateTickEventProcedureMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$safeAngelChestplateTick(
            LevelAccessor world,
            double x,
            double y,
            double z,
            Entity entity,
            ItemStack itemstack,
            CallbackInfo ci
    ) {
        if (!ProcFixHelper.isTpsFixEnabled()) {
            return;
        }
        ci.cancel();
        if (entity == null || itemstack == null || itemstack.isEmpty() || world == null || world.isClientSide()) {
            return;
        }

        if (world instanceof Level level
                && level.isDay()
                && level.dimension().equals(Level.OVERWORLD)
                && (level.dayTime() % 600L) == 599L
                && level.canSeeSkyFromBelowWater(BlockPos.containing(x, y, z))
                && itemstack.is(MidnightlurkerModItems.ANGEL_CHESTPLATE.get())
                && itemstack.isDamaged()) {
            itemstack.setDamageValue(Math.max(0, itemstack.getDamageValue() - 1));
        }

        if (entity instanceof LivingEntity living) {
            MobEffectInstance voidBound = living.getEffect(MidnightlurkerModMobEffects.VOID_BOUND.get());
            if (voidBound != null && voidBound.getDuration() > 4 && (world.dayTime() % 3L) == 1L) {
                living.addEffect(new MobEffectInstance(
                        MidnightlurkerModMobEffects.VOID_BOUND.get(),
                        voidBound.getDuration() + 1,
                        voidBound.getAmplifier(),
                        false,
                        false
                ));
            }
        }

        boolean isAuthor = "9fa57f30-a446-4695-8d98-bf4d9fc691cd".equals(entity.getStringUUID());
        if (isAuthor) {
            if (itemstack.isDamaged()) {
                itemstack.setDamageValue(Math.max(0, itemstack.getDamageValue() - 1));
            }
            return;
        }

        CompoundTag existingTag = itemstack.getTag();
        boolean hasJumpscared = existingTag != null && existingTag.getBoolean("hasJumpscared");
        if (!hasJumpscared) {
            entity.getCapability(MidnightlurkerModVariables.PLAYER_VARIABLES).ifPresent(capability -> {
                if (capability.JumpscareActive <= 0.0) {
                    capability.JumpscareActive = 1.0;
                    capability.markSyncDirty();
                }
            });
            itemstack.getOrCreateTag().putBoolean("hasJumpscared", true);
        }
    }
}
