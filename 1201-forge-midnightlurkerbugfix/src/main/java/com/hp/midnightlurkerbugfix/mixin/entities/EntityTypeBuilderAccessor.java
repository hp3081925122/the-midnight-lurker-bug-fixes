package com.hp.midnightlurkerbugfix.mixin.entities;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 访问并修正 EntityType.Builder 中的实体分类与远距刷怪标记。
 */
@Mixin(EntityType.Builder.class)
public interface EntityTypeBuilderAccessor {
    @Mutable
    @Accessor("category")
    void midnightlurkerbugfix$setCategory(MobCategory category);

    @Accessor("canSpawnFarFromPlayer")
    void midnightlurkerbugfix$setCanSpawnFarFromPlayer(boolean canSpawnFarFromPlayer);
}
