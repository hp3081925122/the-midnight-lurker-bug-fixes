package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import net.mcreator.midnightlurker.entity.MidnightPhantomHeadEntity;
import net.mcreator.midnightlurker.entity.MidnightPhantomLurkerEntity;
import net.mcreator.midnightlurker.entity.MidnightPhantomLurkerRendererEntity;
import net.mcreator.midnightlurker.init.MidnightlurkerModSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复三个幻影实体受击与死亡音效引用未注册键 midnightlurker:lurkerhurt / lurkerdeath 导致返回 null 静音的问题，
 * 当原查找返回 null 时平滑回退到已注册的潜伏者受击/死亡音效事件。
 */
@Mixin({
        MidnightPhantomHeadEntity.class,
        MidnightPhantomLurkerEntity.class,
        MidnightPhantomLurkerRendererEntity.class
})
public abstract class PhantomMissingSoundMixin {
    @Inject(method = "getHurtSound", at = @At("RETURN"), cancellable = true)
    private void midnightlurkerbugfix$fallbackHurtSound(DamageSource ds, CallbackInfoReturnable<SoundEvent> cir) {
        if (cir.getReturnValue() == null
                && MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            cir.setReturnValue(MidnightlurkerModSounds.ENTITY_MIDNIGHT_LURKER_HURT.get());
        }
    }

    @Inject(method = "getDeathSound", at = @At("RETURN"), cancellable = true)
    private void midnightlurkerbugfix$fallbackDeathSound(CallbackInfoReturnable<SoundEvent> cir) {
        if (cir.getReturnValue() == null
                && MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            cir.setReturnValue(MidnightlurkerModSounds.ENTITY_MIDNIGHT_LURKER_DEATH.get());
        }
    }
}
