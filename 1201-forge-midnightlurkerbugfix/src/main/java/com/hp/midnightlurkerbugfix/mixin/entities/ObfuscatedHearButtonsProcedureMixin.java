package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.entity.LurklingEntity;
import net.mcreator.midnightlurker.entity.ObfuscatedEntity;
import net.mcreator.midnightlurker.procedures.ObfuscatedHearButtonsProcedure;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;
import java.util.Locale;

/**
 * 修复按钮/拉杆惊动监听中将 DATA_IsSleeping 误改到玩家 entity 的 Bug、注册名判空以及 MCR-03 客户端类引用。
 */
@Mixin(ObfuscatedHearButtonsProcedure.class)
public abstract class ObfuscatedHearButtonsProcedureMixin {
    @Inject(method = "getEntityGameType", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$safeGameType(Entity entity, CallbackInfoReturnable<GameType> cir) {
        cir.setReturnValue(EntityFixHelper.safeGetGameType(entity));
    }

    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void midnightlurkerbugfix$fixButtonHear(
            @Nullable Event event, LevelAccessor world, double x, double y, double z, BlockState blockstate, Entity entity, CallbackInfo ci
    ) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            return;
        }
        ci.cancel();
        if (world == null || world.isClientSide() || blockstate == null || !EntityFixHelper.isSurvivalOrAdventure(entity)) {
            return;
        }
        ResourceLocation key = ForgeRegistries.BLOCKS.getKey(blockstate.getBlock());
        if (key == null) {
            return;
        }
        String id = key.toString().toLowerCase(Locale.ROOT);
        if (!id.contains(":lever") && !id.contains(":button") && !id.contains("_lever") && !id.contains("_button")) {
            return;
        }
        AABB box = new AABB(new Vec3(x, y, z), new Vec3(x, y, z)).inflate(10.0);
        for (ObfuscatedEntity obfuscated : world.getEntitiesOfClass(ObfuscatedEntity.class, box, Entity::isAlive)) {
            if (obfuscated.isAggressive()) {
                continue;
            }
            int hearing = obfuscated.getEntityData().get(ObfuscatedEntity.DATA_HearingPlayerTime);
            if (hearing < 300) {
                obfuscated.getEntityData().set(ObfuscatedEntity.DATA_HearingPlayerTime, hearing + 70);
            }
        }
        if (Math.random() > 0.7) {
            for (LurklingEntity lurkling : world.getEntitiesOfClass(LurklingEntity.class, box, Entity::isAlive)) {
                if (Boolean.TRUE.equals(lurkling.getEntityData().get(LurklingEntity.DATA_IsSleeping))) {
                    lurkling.getEntityData().set(LurklingEntity.DATA_IsSleeping, false);
                }
            }
        }
    }
}
