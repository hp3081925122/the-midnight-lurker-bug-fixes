package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.entity.MidnightPhantomHeadEntity;
import net.mcreator.midnightlurker.procedures.PhantomheadattackplayerProcedure;
import net.mcreator.midnightlurker.procedures.PhantomheadwatchplayerProcedure;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.EnumSet;

/**
 * 修复 MidnightPhantomHeadEntity 两个匿名冲锋 Goal 缺失 getTarget() 判空导致的奇数 tick NPE 崩服。
 */
@Mixin(MidnightPhantomHeadEntity.class)
public abstract class MidnightPhantomHeadEntityMixin {
    @Inject(method = "registerGoals", at = @At("HEAD"), cancellable = true)
    private void midnightlurkerbugfix$registerSafeGoals(CallbackInfo ci) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            return;
        }
        ci.cancel();
        MidnightPhantomHeadEntity self = (MidnightPhantomHeadEntity) (Object) this;
        self.goalSelector.addGoal(1, new Goal() {
            {
                this.setFlags(EnumSet.of(Flag.MOVE));
            }

            @Override
            public boolean canUse() {
                return EntityFixHelper.hasAliveTarget(self)
                        && !self.getMoveControl().hasWanted()
                        && PhantomheadwatchplayerProcedure.execute(self);
            }

            @Override
            public boolean canContinueToUse() {
                return PhantomheadwatchplayerProcedure.execute(self)
                        && self.getMoveControl().hasWanted()
                        && EntityFixHelper.hasAliveTarget(self);
            }

            @Override
            public void start() {
                LivingEntity target = self.getTarget();
                if (target == null || !target.isAlive()) {
                    return;
                }
                Vec3 pos = target.getEyePosition(1.0F);
                self.getMoveControl().setWantedPosition(pos.x, pos.y, pos.z, 1.0);
            }

            @Override
            public void tick() {
                LivingEntity target = self.getTarget();
                if (target == null || !target.isAlive()) {
                    return;
                }
                if (self.getBoundingBox().intersects(target.getBoundingBox())) {
                    self.doHurtTarget(target);
                } else if (self.distanceToSqr(target) < 40.0) {
                    Vec3 pos = target.getEyePosition(1.0F);
                    self.getMoveControl().setWantedPosition(pos.x, pos.y, pos.z, 1.0);
                }
            }
        });
        self.goalSelector.addGoal(2, new Goal() {
            {
                this.setFlags(EnumSet.of(Flag.MOVE));
            }

            @Override
            public boolean canUse() {
                return EntityFixHelper.hasAliveTarget(self)
                        && !self.getMoveControl().hasWanted()
                        && PhantomheadattackplayerProcedure.execute(self);
            }

            @Override
            public boolean canContinueToUse() {
                return self.getMoveControl().hasWanted() && EntityFixHelper.hasAliveTarget(self);
            }

            @Override
            public void start() {
                LivingEntity target = self.getTarget();
                if (target == null || !target.isAlive()) {
                    return;
                }
                Vec3 pos = target.getEyePosition(1.0F);
                self.getMoveControl().setWantedPosition(pos.x, pos.y, pos.z, 1.2);
            }

            @Override
            public void tick() {
                LivingEntity target = self.getTarget();
                if (target == null || !target.isAlive()) {
                    return;
                }
                if (self.getBoundingBox().intersects(target.getBoundingBox())) {
                    self.doHurtTarget(target);
                } else if (self.distanceToSqr(target) < 40.0) {
                    Vec3 pos = target.getEyePosition(1.0F);
                    self.getMoveControl().setWantedPosition(pos.x, pos.y, pos.z, 1.2);
                }
            }
        });
        self.goalSelector.addGoal(3, new LookAtPlayerGoal(self, Player.class, 100.0F));
        self.goalSelector.addGoal(4, new FloatGoal(self));
    }
}
