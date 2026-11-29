package com.hp.midnightlurkerbugfix.mixin.core;

import com.hp.midnightlurkerbugfix.helper.CoreFixHelper;
import com.mojang.brigadier.Command;
import net.mcreator.midnightlurker.command.MidnightLurkerCommandsCommand;
import net.minecraft.commands.CommandSourceStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * 修复 MidnightLurkerCommandsCommand 全部 26 个子命令分支执行成功却固定返回 0 的问题，
 * 包装全部 Brigadier executes 回调使成功分支返回 1，兼容条件命令方块与 /execute store result。
 */
@Mixin(MidnightLurkerCommandsCommand.class)
public abstract class MidnightLurkerCommandsCommandMixin {
    @ModifyArg(
            method = "registerCommand",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/brigadier/builder/LiteralArgumentBuilder;executes(Lcom/mojang/brigadier/Command;)Lcom/mojang/brigadier/builder/ArgumentBuilder;"
            ),
            index = 0,
            remap = false
    )
    private static Command<CommandSourceStack> midnightlurkerbugfix$wrapLiteralCommand(Command<CommandSourceStack> original) {
        return CoreFixHelper.wrapCommandReturnOne(original);
    }

    @ModifyArg(
            method = "registerCommand",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/brigadier/builder/RequiredArgumentBuilder;executes(Lcom/mojang/brigadier/Command;)Lcom/mojang/brigadier/builder/ArgumentBuilder;"
            ),
            index = 0,
            remap = false
    )
    private static Command<CommandSourceStack> midnightlurkerbugfix$wrapRequiredCommand(Command<CommandSourceStack> original) {
        return CoreFixHelper.wrapCommandReturnOne(original);
    }
}
