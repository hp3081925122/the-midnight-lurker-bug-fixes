package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.procedures.MidnightPhantomLurkerOnEntityTickUpdateProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.function.Predicate;

/**
 * 修复 MidnightPhantomLurker 脚下空气误判导致首 tick 自毁、300 次重复射线、高频缓慢刷新与 MCR-03 客户端类引用。
 */
@Mixin(MidnightPhantomLurkerOnEntityTickUpdateProcedure.class)
public abstract class MidnightPhantomLurkerOnEntityTickUpdateProcedureMixin {
    @Inject(method = "getEntityGameType", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$safeGameType(Entity entity, CallbackInfoReturnable<GameType> cir) {
        cir.setReturnValue(EntityFixHelper.safeGetGameType(entity));
    }

    /**
     * 修正原版对自身脚部位置是否为 Blocks.AIR 的错误判定（正常站立时脚部必为空气，导致首 tick 自毁）。
     */
    @Redirect(
            method = "execute",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/state/BlockState;getBlock()Lnet/minecraft/world/level/block/Block;",
                    ordinal = 0
            )
    )
    private static Block midnightlurkerbugfix$fixFeetAirSelfDestruct(BlockState state) {
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            return Blocks.STONE;
        }
        return state.getBlock();
    }

    /**
     * 修正脚下一格为空气时的误触（刚生成、站在地面或下方二格有支撑时不应自毁，仅真正悬空坠落或入水才消失）。
     */
    @Redirect(
            method = "execute",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/state/BlockState;getBlock()Lnet/minecraft/world/level/block/Block;",
                    ordinal = 2
            )
    )
    private static Block midnightlurkerbugfix$fixBelowAirSelfDestruct(BlockState state, LevelAccessor world, double x, double y, double z, Entity entity) {
        Block block = state.getBlock();
        if (block == Blocks.AIR
                && MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            if (entity == null || entity.tickCount <= 5 || entity.onGround() || !world.isEmptyBlock(BlockPos.containing(x, y - 2.0, z))) {
                return Blocks.STONE;
            }
        }
        return block;
    }

    /**
     * 缓存同帧同起止点的射线结果，将每步 3 次重复 Level#clip 压缩为 1 次。
     */
    @Redirect(
            method = "execute",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;clip(Lnet/minecraft/world/level/ClipContext;)Lnet/minecraft/world/phys/BlockHitResult;"
            )
    )
    private static BlockHitResult midnightlurkerbugfix$cachedClip(Level level, ClipContext ctx, LevelAccessor world, double x, double y, double z, Entity entity) {
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true) && entity != null) {
            return EntityFixHelper.cachedClip(level, ctx, entity.getId());
        }
        return level.clip(ctx);
    }

    /**
     * 将仅用于查找玩家的 Entity.class 全量扫描改为直接遍历玩家列表。
     */
    @SuppressWarnings("unchecked")
    @Redirect(
            method = "execute",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/LevelAccessor;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"
            )
    )
    private static <T extends Entity> List<T> midnightlurkerbugfix$narrowPlayerScan(LevelAccessor world, Class<T> clazz, AABB box, Predicate<? super T> filter) {
        if (clazz == Entity.class
                && MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            return (List<T>) EntityFixHelper.getPlayersInBounds(world, box);
        }
        return world.getEntitiesOfClass(clazz, box, filter);
    }

    /**
     * 避免每 tick 反复施加 60t 缓慢 200 导致的状态同步包风暴（MCR-27）。
     */
    @Redirect(
            method = "execute",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/LivingEntity;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;)Z"
            )
    )
    private static boolean midnightlurkerbugfix$throttleSlownessEffect(LivingEntity living, MobEffectInstance effect) {
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)
                && effect.getEffect() == MobEffects.MOVEMENT_SLOWDOWN
                && effect.getAmplifier() >= 100) {
            MobEffectInstance current = living.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
            if (current != null && current.getAmplifier() >= effect.getAmplifier() && current.getDuration() > 20) {
                return true;
            }
        }
        return living.addEffect(effect);
    }
}
