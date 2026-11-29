package com.hp.midnightlurkerbugfix.mixin.procedures;

import com.hp.midnightlurkerbugfix.helper.ProcFixHelper;
import javax.annotation.Nullable;
import net.mcreator.midnightlurker.procedures.GetDoorRecipeCraftProcedure;
import net.mcreator.midnightlurker.procedures.GetDoorRecipePickupProcedure;
import net.mcreator.midnightlurker.procedures.GetDoorRecipeSmeltProcedure;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 GetDoorRecipeCraft/Pickup/SmeltProcedure（MCR-03）：
 * 仅服务端 ServerPlayer 执行，并彻底绕过对客户端 LocalPlayer 类的直接引用，防止专用服抛出 NoClassDefFoundError。
 */
@Mixin(value = {
        GetDoorRecipeCraftProcedure.class,
        GetDoorRecipePickupProcedure.class,
        GetDoorRecipeSmeltProcedure.class
}, remap = false)
public abstract class GetDoorRecipeProceduresMixin {
    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void mlbf$serverOnlyDoorRecipe(@Nullable Event event, Entity entity, ItemStack itemstack, CallbackInfo ci) {
        if (!(entity instanceof ServerPlayer)) {
            ci.cancel();
        }
    }

    @Inject(method = "hasEntityRecipe", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$safeHasDoorRecipe(Entity entity, ResourceLocation recipe, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(ProcFixHelper.hasServerRecipeSafe(entity, recipe));
    }
}
