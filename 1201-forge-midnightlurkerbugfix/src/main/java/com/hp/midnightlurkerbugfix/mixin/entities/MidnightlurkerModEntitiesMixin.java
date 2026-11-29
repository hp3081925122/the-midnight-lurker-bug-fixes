package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.init.MidnightlurkerModEntities;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复全部 40 个实体的追踪半径（区块数）与错配的 MobCategory 分类。
 */
@Mixin(MidnightlurkerModEntities.class)
public abstract class MidnightlurkerModEntitiesMixin {
    @Inject(method = "register", at = @At("HEAD"), remap = false)
    private static <T extends Entity> void midnightlurkerbugfix$fixEntityBuilder(
            String registryname,
            EntityType.Builder<T> entityTypeBuilder,
            CallbackInfoReturnable<?> cir
    ) {
        EntityFixHelper.adjustEntityTypeBuilder(registryname, entityTypeBuilder);
    }
}
