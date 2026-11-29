package com.hp.midnightlurkerbugfix.mixin.procedures;

import com.hp.midnightlurkerbugfix.helper.ProcFixHelper;
import net.mcreator.midnightlurker.procedures.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 统一修复全部 49 个非 Dist.CLIENT 过程类中的 getEntityGameType(Entity)（MCR-03）：
 * 彻底移除服务端或客户端路径对 Minecraft.getInstance().getConnection() 的不安全调用，
 * 杜绝物理专用服 NoClassDefFoundError 与断线/切维时 getConnection() == null 空指针崩溃。
 */
@Mixin(value = {
        AggroSpawnProcedure.class,
        AmnesiaMobsOnEntityTickUpdateProcedure.class,
        AmnesiaOnEffectActiveTickProcedure.class,
        BeholderOnBlockRightClickedProcedure.class,
        BlazingBladeRightclickedProcedure.class,
        ClimbingMyovecraOnBlockRightClickedProcedure.class,
        DecayOverlayDisplayOverlayIngameProcedure.class,
        DetectLurkerInPlayerViewProcedure.class,
        DetectPlayerInLurkerViewProcedure.class,
        DiscipleOnEntityTickUpdateProcedure.class,
        DoubleJumpResetProcedure.class,
        EchoingBeholderOnBlockRightClickedProcedure.class,
        EyerisActiveBlockDestroyedByPlayerProcedure.class,
        EyerisDetectionProcedure.class,
        GloomstoneAlterOnBlockRightClickedProcedure.class,
        HangingHowlingWillowLeavesOnBlockRightClickedProcedure.class,
        InsanityFoodReduceProcedure.class,
        InsanityStageTimerProcedure.class,
        InvisibleMobSoundsOnEntityTickUpdateProcedure.class,
        LoomingVinesOnBlockRightClickedProcedure.class,
        LurkerfaceparticleprocedureProcedure.class,
        LurklingEntityDiesProcedure.class,
        LurklingOnEntityTickUpdateProcedure.class,
        MidnightLurkerBossFinalFormOnEntityTickUpdateProcedure.class,
        MidnightLurkerBossOnEntityTickUpdateProcedure.class,
        MidnightPhantomHeadOnEntityTickUpdateProcedure.class,
        MidnightPhantomLurkerOnEntityTickUpdateProcedure.class,
        MyovecraEyeflowerBlockDestroyedByPlayerProcedure.class,
        MyovecraHedgeBlockDestroyedByPlayerProcedure.class,
        MyovecraVinesOnBlockRightClickedProcedure.class,
        ObfuscatedHearBlocksPlacedProcedure.class,
        ObfuscatedHearBlocksRemovedProcedure.class,
        ObfuscatedHearButtonsProcedure.class,
        ObfuscatedOnEntityTickUpdateProcedure.class,
        PlayerRightClicksBedInsomniaProcedure.class,
        RadiantWingsDashOnKeyPressedProcedure.class,
        RadiantWingsDoubleJumpOnKeyPressedProcedure.class,
        StalkerOnEntityTickUpdateProcedure.class,
        SurveyorOnEntityTickUpdateProcedure.class,
        UmbralOakSaplingPotRightClickProcedure.class,
        ViscousVoidPearlRightclickedProcedure.class,
        VoidEyeOnEntityTickUpdateProcedure.class,
        VoidGatewayOnEntityTickUpdateCallerProcedure.class,
        VoidMissileProjectileOnEntityTickUpdateProcedure.class,
        VoidOnyxOreDestroyProcProcedure.class,
        VoidOnyxPickaxeProjectileOnEntityTickUpdateProcedure.class,
        VoidScytheProjectileOnEntityTickUpdateProcedure.class,
        VoidSlashProjectileOnEntityTickUpdateProcedure.class,
        WarpAndSteelRightclickedOnBlockProcedure.class
}, remap = false)
public abstract class SafeGameTypeProceduresMixin {
    @Inject(method = "getEntityGameType", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$safeGetEntityGameType(Entity entity, CallbackInfoReturnable<GameType> cir) {
        cir.setReturnValue(ProcFixHelper.getEntityGameTypeSafe(entity));
    }
}
