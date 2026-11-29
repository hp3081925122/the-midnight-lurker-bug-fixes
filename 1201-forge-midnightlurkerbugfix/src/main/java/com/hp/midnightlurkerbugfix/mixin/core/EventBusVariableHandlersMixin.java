package com.hp.midnightlurkerbugfix.mixin.core;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.CoreFixHelper;
import net.mcreator.midnightlurker.network.MidnightlurkerModVariables;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MidnightlurkerModVariables.EventBusVariableHandlers 的多重缺陷（MCR-04）：
 * 1. clonePlayer 将误调的 revive() 替换为 reviveCaps() 并在返回前 invalidateCaps()；
 * 2. 登录、切维、重生、PlayerTick 同步事件拦截 FakePlayer 与连接未就绪玩家，避免发包 NPE。
 */
@Mixin(MidnightlurkerModVariables.EventBusVariableHandlers.class)
public abstract class EventBusVariableHandlersMixin {
    /**
     * 将 clonePlayer 中清空死亡玩家 RemovalReason 的 revive() 替换为仅恢复能力读取的 reviveCaps()。
     */
    @Redirect(
            method = "clonePlayer",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;revive()V"),
            remap = false
    )
    private static void midnightlurkerbugfix$useReviveCapsInsteadOfRevive(Player original) {
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_CORE_AND_NETWORK, true)) {
            original.reviveCaps();
        } else {
            original.revive();
        }
    }

    /**
     * 在 clonePlayer 克隆完成后及时释放原实体的能力句柄。
     */
    @Inject(method = "clonePlayer", at = @At("RETURN"), remap = false)
    private static void midnightlurkerbugfix$invalidateOriginalCapsAfterClone(PlayerEvent.Clone event, CallbackInfo ci) {
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_CORE_AND_NETWORK, true)
                && event != null
                && event.getOriginal() != null) {
            event.getOriginal().invalidateCaps();
        }
    }

    /**
     * 登录同步玩家变量与世界/地图变量前过滤 FakePlayer 及未就绪连接。
     */
    @Inject(
            method = {"onPlayerLoggedIn", "onPlayerLoggedInSyncPlayerVariables"},
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void midnightlurkerbugfix$guardLoggedInSync(PlayerEvent.PlayerLoggedInEvent event, CallbackInfo ci) {
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_CORE_AND_NETWORK, true)
                && (event == null || CoreFixHelper.shouldSkipPlayerSync(event.getEntity()))) {
            ci.cancel();
        }
    }

    /**
     * 切换维度同步玩家变量与世界变量前过滤 FakePlayer 及未就绪连接。
     */
    @Inject(
            method = {"onPlayerChangedDimension", "onPlayerChangedDimensionSyncPlayerVariables"},
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void midnightlurkerbugfix$guardChangedDimSync(PlayerEvent.PlayerChangedDimensionEvent event, CallbackInfo ci) {
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_CORE_AND_NETWORK, true)
                && (event == null || CoreFixHelper.shouldSkipPlayerSync(event.getEntity()))) {
            ci.cancel();
        }
    }

    /**
     * 玩家重生同步变量前过滤 FakePlayer 及未就绪连接。
     */
    @Inject(method = "onPlayerRespawnedSyncPlayerVariables", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$guardRespawnSync(PlayerEvent.PlayerRespawnEvent event, CallbackInfo ci) {
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_CORE_AND_NETWORK, true)
                && (event == null || CoreFixHelper.shouldSkipPlayerSync(event.getEntity()))) {
            ci.cancel();
        }
    }

    /**
     * PlayerTick 脏标记同步前过滤 FakePlayer 及未就绪连接。
     */
    @Inject(method = "onPlayerTickUpdateSyncPlayerVariables", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$guardPlayerTickSync(TickEvent.PlayerTickEvent event, CallbackInfo ci) {
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_CORE_AND_NETWORK, true)
                && (event == null || CoreFixHelper.shouldSkipPlayerSync(event.player))) {
            ci.cancel();
        }
    }
}
