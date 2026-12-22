package net.axelwf.dinomod.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.selector.EntitySelector;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

/** {@code /dinomod animate <targets> <action>} plays an action, to look at animations without a fight. */
public final class DinoModCommand {
    private static final String TARGETS = "targets";

    private DinoModCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        RequiredArgumentBuilder<CommandSourceStack, EntitySelector> targets = Commands.argument(TARGETS, EntityArgument.entities());
        for (DinosaurAction action : DinosaurAction.values()) {
            if (action != DinosaurAction.NONE) {
                targets.then(Commands.literal(action.animation()).executes(context -> animate(context, action)));
            }
        }
        dispatcher.register(Commands.literal(DinoMod.MOD_ID)
            .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(Commands.literal("animate").then(targets)));
    }

    private static int animate(CommandContext<CommandSourceStack> context, DinosaurAction action) throws CommandSyntaxException {
        int started = 0;
        for (Entity entity : EntityArgument.getEntities(context, TARGETS)) {
            if (entity instanceof DinosaurEntity dinosaur && dinosaur.perform(action)) {
                started++;
            }
        }
        if (started == 0) {
            context.getSource().sendFailure(Component.translatable("commands.dinomod.animate.none"));
            return 0;
        }
        int count = started;
        context.getSource().sendSuccess(() -> Component.translatable("commands.dinomod.animate.success", action.animation(), count), true);
        return count;
    }
}
