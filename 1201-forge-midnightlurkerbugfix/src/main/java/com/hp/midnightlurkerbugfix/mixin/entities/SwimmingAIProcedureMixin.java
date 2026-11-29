package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.entity.MidnightLurkerEntity;
import net.mcreator.midnightlurker.procedures.SwimmingAIProcedure;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.entity.vehicle.ChestBoat;
import net.minecraft.world.entity.vehicle.Minecart;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 SwimmingAIProcedure：先判断实体处于水中再执行逻辑，直接复用 mob.getTarget()，
 * 彻底消除陆地上每 tick 白做 50 格 Entity.class 排序扫描。
 */
@Mixin(SwimmingAIProcedure.class)
public abstract class SwimmingAIProcedureMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$optimizeSwimmingAI(
            LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            return;
        }
        ci.cancel();
        if (world == null || entity == null) {
            return;
        }
        boolean inWaterAtFeet = entity.isInWater()
                || world.getBlockState(BlockPos.containing(x, y, z)).getBlock() == Blocks.WATER;
        boolean waterBelow = inWaterAtFeet || world.getBlockState(BlockPos.containing(x, y - 1.0, z)).getBlock() == Blocks.WATER;
        if (!waterBelow) {
            return;
        }

        boolean aggressive = false;
        int ai = 0;
        if (entity instanceof MidnightLurkerEntity lurker) {
            aggressive = lurker.getEntityData().get(MidnightLurkerEntity.DATA_IsAggressive);
            ai = lurker.getEntityData().get(MidnightLurkerEntity.DATA_AI);
        }

        if (aggressive || ai == 5 || ai == 6 || ai == 10 || ai == 15) {
            if (!inWaterAtFeet || !(entity instanceof Mob mob)) {
                return;
            }
            LivingEntity target = mob.getTarget();
            if (target == null || !target.isAlive() || target.distanceToSqr(x, y, z) > 2500.0) {
                return;
            }
            if (!world.isClientSide()) {
                entity.lookAt(
                        EntityAnchorArgument.Anchor.EYES,
                        new Vec3(target.getX(), target.getY() + target.getBbHeight() * 0.8, target.getZ())
                );
            }
            Entity vehicle = target.getVehicle();
            boolean targetInVehicle = target.isPassenger()
                    && (vehicle instanceof Boat || vehicle instanceof ChestBoat || vehicle instanceof Minecart);
            boolean closePlayer = EntityFixHelper.findNearestPlayer(world, x, y, z, targetInVehicle ? 3.5 : 4.0, false) != null;
            double divisor = targetInVehicle ? (closePlayer ? 4.0 : 3.0) : (closePlayer ? 7.0 : 5.0);
            Vec3 look = entity.getLookAngle();
            double dy = entity.getDeltaMovement().y;
            boolean waterAboveHalf = world.getBlockState(BlockPos.containing(x, y + 0.5, z)).getBlock() == Blocks.WATER;
            boolean waterBelowHalf = world.getBlockState(BlockPos.containing(x, y - 0.5, z)).getBlock() == Blocks.WATER;

            if (!waterAboveHalf && target.getY() > entity.getY()) {
                entity.setDeltaMovement(new Vec3(look.x / divisor, dy, look.z / divisor));
            } else if (waterAboveHalf && target.getY() > entity.getY()) {
                entity.setDeltaMovement(new Vec3(look.x / divisor, dy + 0.1, look.z / divisor));
            } else if (waterBelowHalf && target.getY() < entity.getY()) {
                entity.setDeltaMovement(new Vec3(look.x / divisor, dy - 0.1, look.z / divisor));
            } else if (target.getY() == entity.getY()) {
                entity.setDeltaMovement(new Vec3(look.x / divisor, dy, look.z / divisor));
            }
        } else {
            Vec3 vel = entity.getDeltaMovement();
            if (vel.x != 0.0 || vel.z != 0.0) {
                double factor = (ai == 9 || ai == 7) ? 1.13 : 1.05;
                entity.setDeltaMovement(new Vec3(vel.x * factor, vel.y, vel.z * factor));
            }
        }
    }
}
