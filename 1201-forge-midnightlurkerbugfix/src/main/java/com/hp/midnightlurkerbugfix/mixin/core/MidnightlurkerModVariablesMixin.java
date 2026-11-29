package com.hp.midnightlurkerbugfix.mixin.core;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixMod;
import com.hp.midnightlurkerbugfix.helper.CoreFixHelper;
import net.mcreator.midnightlurker.network.MidnightlurkerModVariables;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MidnightlurkerModVariables 静态雾效与计时字段跨存档残留问题（MCR-04）。
 */
@Mixin(MidnightlurkerModVariables.class)
public abstract class MidnightlurkerModVariablesMixin {
    /**
     * 在类初始化后向停服钩子登记静态变量重置任务。
     */
    @Inject(method = "<clinit>", at = @At("TAIL"), remap = false)
    private static void midnightlurkerbugfix$registerStaticVarResetHook(CallbackInfo ci) {
        MidnightLurkerBugFixMod.registerServerStopHook(CoreFixHelper::resetStaticVariables);
    }
}
