package io.github.ve6om.ownloot.mixin;

import com.mojang.brigadier.CommandDispatcher;
import io.github.ve6om.ownloot.command.OwnLootCommand;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Registers /ownloot the same way on every loader, without needing Fabric API. */
@Mixin(Commands.class)
public abstract class CommandsMixin {
    @Shadow
    @Final
    private CommandDispatcher<CommandSourceStack> dispatcher;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void ownloot$register(Commands.CommandSelection selection, CommandBuildContext context, CallbackInfo ci) {
        OwnLootCommand.register(dispatcher);
    }
}
