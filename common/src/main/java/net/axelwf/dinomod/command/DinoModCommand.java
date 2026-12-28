package net.axelwf.dinomod.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.datafixers.util.Pair;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.config.DinoModConfig;
import net.axelwf.dinomod.egg.DinosaurEgg;
import net.axelwf.dinomod.egg.EggTraits;
import net.axelwf.dinomod.entity.ColorPalette;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurColor;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.axelwf.dinomod.entity.Levels;
import net.axelwf.dinomod.entity.Nature;
import net.axelwf.dinomod.entity.Stat;
import net.axelwf.dinomod.entity.Talents;
import net.axelwf.dinomod.entity.TorporLog;
import net.axelwf.dinomod.nest.BeachNights;
import net.axelwf.dinomod.nest.NestBlock;
import net.axelwf.dinomod.nest.NestBlockEntity;
import net.axelwf.dinomod.nest.NestPiece;
import net.axelwf.dinomod.nest.NestScenery;
import net.axelwf.dinomod.nest.NestStructure;
import net.axelwf.dinomod.nest.TurtleNestBlock;
import net.axelwf.dinomod.nest.TurtleNestBlockEntity;
import net.axelwf.dinomod.registry.ModBlocks;
import net.axelwf.dinomod.registry.ModEntityTypes;
import net.axelwf.dinomod.spawning.Census;
import net.axelwf.dinomod.zoo.MetalSkull;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.commands.arguments.coordinates.Coordinates;
import net.minecraft.commands.arguments.selector.EntitySelector;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * Tools for testing.
 * <ul>
 * <li>{@code /dinomod animate <targets> <action>} plays an action, to look at animations without a fight.
 * <li>{@code /dinomod torpor set <targets> <amount>} knocks dinosaurs out, wakes them up, or anything in between.
 * <li>{@code /dinomod torpor log <enabled>} turns the torpor and taming messages in the chat on or off.
 * <li>{@code /dinomod tame <targets>} makes dinosaurs yours right away.
 * <li>{@code /dinomod growth set <targets> <percent>} makes dinosaurs younger or older. 0 is a newborn, 100 an adult.
 * <li>{@code /dinomod level set <targets> <level>} trains tame dinosaurs that far, and gives wild ones new points for that level, up to 100.
 * <li>{@code /dinomod points set <targets> <stat> <born> [<mutated>] [<trained>]} changes their points in one stat.
 * <li>{@code /dinomod nature set <targets> <nature>} moves the points they were born with around until they have it.
 * <li>{@code /dinomod egg <species>} gives you an egg with colors from the wild.
 * <li>{@code /dinomod pregnancy set <targets> <percent>} makes females of species without eggs carry young ones, and sets how far they are. 100 is birth.
 * <li>{@code /dinomod food set <targets> <percent>} makes dinosaurs hungry or full. 0 is starving, 100 is full.
 * <li>{@code /dinomod sex <targets> male|female} makes dinosaurs male or female.
 * <li>{@code /dinomod color <targets> random} gives dinosaurs a new coat like one from the wild.
 * <li>{@code /dinomod color <targets> <region> <color>} changes one color region.
 * <li>{@code /dinomod skull <species> copper|silver|gold} gives you a skull of metal, which otherwise only comes out of a compendium.
 * <li>{@code /dinomod nest <place> <species> <eggs>} builds a nest.
 * <li>{@code /dinomod nest night} lets a turtle come out of the sea to the beach around here, at any time of the day.
 * <li>{@code /dinomod nest find <species>} says where the next wild nest is. Vanilla's {@code /locate} only knows the chunk it starts from.
 * <li>{@code /dinomod wildlife} says how many wild ones are around, and how much room that leaves.
 * <li>{@code /dinomod reload} reads the config again.
 * </ul>
 */
public final class DinoModCommand {
    private static final String TARGETS = "targets";
    private static final String AMOUNT = "amount";
    private static final String PERCENT = "percent";
    private static final String ENABLED = "enabled";
    private static final String REGION = "region";
    private static final String PLACE = "place";
    private static final String BORN = "born";
    private static final String MUTATED = "mutated";
    private static final String TRAINED = "trained";
    private static final List<String> SKULLS = List.of("copper", "silver", "gold");
    /** How far it looks for nests, in cells of their grid. */
    private static final int FIND_REACH = 24;
    private static final int BESIDE_NEST = 6;

    private DinoModCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        RequiredArgumentBuilder<CommandSourceStack, EntitySelector> targets = Commands.argument(TARGETS, EntityArgument.entities());
        for (DinosaurAction action : DinosaurAction.values()) {
            if (action != DinosaurAction.NONE && !action.isInvoluntary()) {
                targets.then(Commands.literal(nameOf(action)).executes(context -> animate(context, action)));
            }
        }
        RequiredArgumentBuilder<CommandSourceStack, Integer> region = Commands.argument(REGION, IntegerArgumentType.integer(1, ColorPalette.REGIONS));
        for (DinosaurColor color : DinosaurColor.values()) {
            region.then(Commands.literal(color.getSerializedName()).executes(context -> {
                int number = IntegerArgumentType.getInteger(context, REGION);
                return change(context, "color", dinosaur -> {
                    if (dinosaur.palette().uses(number)) {
                        dinosaur.setColor(number, color);
                    }
                });
            }));
        }
        RequiredArgumentBuilder<CommandSourceStack, EntitySelector> natures = Commands.argument(TARGETS, EntityArgument.entities());
        for (Nature nature : Nature.values()) {
            natures.then(Commands.literal(nature.getSerializedName()).executes(context -> setNature(context, nature)));
        }
        RequiredArgumentBuilder<CommandSourceStack, EntitySelector> stats = Commands.argument(TARGETS, EntityArgument.entities());
        for (Stat stat : Stat.values()) {
            stats.then(Commands.literal(stat.getSerializedName()).then(Commands.argument(BORN, IntegerArgumentType.integer(0, Talents.MOST_BORN))
                .executes(context -> setPoints(context, stat, 0, 0))
                .then(Commands.argument(MUTATED, IntegerArgumentType.integer(0, Talents.MOST_MUTATED))
                    .executes(context -> setPoints(context, stat, IntegerArgumentType.getInteger(context, MUTATED), 0))
                    .then(Commands.argument(TRAINED, IntegerArgumentType.integer(0, Levels.MOST_TRAINED))
                        .executes(context -> setPoints(context, stat, IntegerArgumentType.getInteger(context, MUTATED), IntegerArgumentType.getInteger(context, TRAINED)))))));
        }
        LiteralArgumentBuilder<CommandSourceStack> egg = Commands.literal("egg");
        RequiredArgumentBuilder<CommandSourceStack, Coordinates> nest = Commands.argument(PLACE, BlockPosArgument.blockPos());
        LiteralArgumentBuilder<CommandSourceStack> skull = Commands.literal("skull");
        LiteralArgumentBuilder<CommandSourceStack> find = Commands.literal("find");
        for (Supplier<? extends EntityType<? extends DinosaurEntity>> type : ModEntityTypes.dinosaurs()) {
            DinosaurSpecies species = DinosaurSpecies.of(type.get());
            LiteralArgumentBuilder<CommandSourceStack> metals = Commands.literal(species.name());
            for (int i = 0; i < SKULLS.size(); i++) {
                int metal = i + 1;
                metals.then(Commands.literal(SKULLS.get(i)).executes(context -> giveSkull(context, type.get(), metal)));
            }
            skull.then(metals);
            if (species.eggs() != null) {
                egg.then(Commands.literal(species.name()).executes(context -> giveEgg(context, type.get())));
                find.then(Commands.literal(species.name()).executes(context -> findNest(context, type.get())));
                nest.then(Commands.literal(species.name()).then(Commands.argument(AMOUNT, IntegerArgumentType.integer(0, NestBlockEntity.MOST_EGGS))
                    .executes(context -> placeNest(context, type.get(), species.eggs()))));
            }
        }
        dispatcher.register(Commands.literal(DinoMod.MOD_ID)
            .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(Commands.literal("reload").executes(DinoModCommand::reload))
            .then(Commands.literal("wildlife").executes(DinoModCommand::countWildlife))
            .then(Commands.literal("animate").then(targets))
            .then(egg)
            .then(skull)
            .then(Commands.literal("nest").then(Commands.literal("night").executes(DinoModCommand::startBeachNight)).then(find).then(nest))
            .then(Commands.literal("tame").then(Commands.argument(TARGETS, EntityArgument.entities()).executes(DinoModCommand::tame)))
            .then(Commands.literal("growth").then(Commands.literal("set").then(Commands.argument(TARGETS, EntityArgument.entities())
                .then(Commands.argument(PERCENT, FloatArgumentType.floatArg(0.0F, 100.0F)).executes(DinoModCommand::setGrowth)))))
            .then(Commands.literal("level").then(Commands.literal("set").then(Commands.argument(TARGETS, EntityArgument.entities())
                .then(Commands.argument(AMOUNT, IntegerArgumentType.integer(1, Levels.HIGHEST)).executes(DinoModCommand::setLevel)))))
            .then(Commands.literal("points").then(Commands.literal("set").then(stats)))
            .then(Commands.literal("nature").then(Commands.literal("set").then(natures)))
            .then(Commands.literal("pregnancy").then(Commands.literal("set").then(Commands.argument(TARGETS, EntityArgument.entities())
                .then(Commands.argument(PERCENT, FloatArgumentType.floatArg(0.0F, 100.0F)).executes(DinoModCommand::setPregnancy)))))
            .then(Commands.literal("food").then(Commands.literal("set").then(Commands.argument(TARGETS, EntityArgument.entities())
                .then(Commands.argument(PERCENT, FloatArgumentType.floatArg(0.0F, 100.0F)).executes(DinoModCommand::setFood)))))
            .then(Commands.literal("sex").then(Commands.argument(TARGETS, EntityArgument.entities())
                .then(Commands.literal("male").executes(context -> change(context, "sex", dinosaur -> dinosaur.setFemale(false))))
                .then(Commands.literal("female").executes(context -> change(context, "sex", dinosaur -> dinosaur.setFemale(true))))))
            .then(Commands.literal("color").then(Commands.argument(TARGETS, EntityArgument.entities())
                .then(Commands.literal("random").executes(context -> change(context, "color", DinosaurEntity::randomizeColors)))
                .then(region)))
            .then(Commands.literal("torpor")
                .then(Commands.literal("set").then(Commands.argument(TARGETS, EntityArgument.entities())
                    .then(Commands.argument(AMOUNT, FloatArgumentType.floatArg(0.0F)).executes(DinoModCommand::setTorpor))))
                .then(Commands.literal("log").then(Commands.argument(ENABLED, BoolArgumentType.bool()).executes(DinoModCommand::logTorpor)))));
    }

    private static int reload(CommandContext<CommandSourceStack> context) {
        List<String> problems = DinoModConfig.load();
        problems.forEach(problem -> context.getSource().sendFailure(Component.translatable("commands.dinomod.reload.problem", DinoModConfig.FILE, problem)));
        if (!problems.isEmpty()) {
            return 0;
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.dinomod.reload.success", DinoModConfig.FILE), true);
        return 1;
    }

    private static int giveEgg(CommandContext<CommandSourceStack> context, EntityType<?> type) throws CommandSyntaxException {
        return give(context, DinosaurEgg.natural(type, context.getSource().getPlayerOrException().getRandom()).toStack());
    }

    private static int giveSkull(CommandContext<CommandSourceStack> context, EntityType<?> type, int metal) throws CommandSyntaxException {
        return give(context, new MetalSkull(type, metal, context.getSource().getPlayerOrException().getGameProfile().getName()).toStack());
    }

    private static int give(CommandContext<CommandSourceStack> context, ItemStack stack) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        context.getSource().sendSuccess(() -> Component.translatable("commands.dinomod.give.success", stack.getHoverName()), true);
        if (!player.addItem(stack)) {
            player.drop(stack, false);
        }
        return 1;
    }

    private static int placeNest(CommandContext<CommandSourceStack> context, EntityType<?> type, EggTraits eggs) throws CommandSyntaxException {
        ServerLevel level = context.getSource().getLevel();
        BlockPos place = BlockPosArgument.getLoadedBlockPos(context, PLACE);
        NestBlock block = ModBlocks.nest(eggs, NestScenery.of(level.getBiome(place)));
        if (eggs.isBuried() ? !TurtleNestBlock.fits(level, place) : !block.fits(level, place)) {
            context.getSource().sendFailure(Component.translatable(eggs.isBuried() ? "nest.dinomod.no_sand" : eggs.isAquatic() ? "nest.dinomod.no_room.sea" : "nest.dinomod.no_room"));
            return 0;
        }
        if (eggs.isBuried()) {
            TurtleNestBlockEntity nest = TurtleNestBlock.build(level, place, 0);
            nest.dig(BeachNights.night(level.getDayTime()), null, null);
            nest.fill();
        } else {
            block.build(level, place);
        }
        if (level.getBlockEntity(place) instanceof NestBlockEntity nest) {
            nest.setSpecies(type);
            for (int egg = IntegerArgumentType.getInteger(context, AMOUNT); egg > 0; egg--) {
                nest.lay(DinosaurEgg.natural(type, level.random));
            }
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.dinomod.nest.success", type.getDescription()), true);
        return 1;
    }

    private static int startBeachNight(CommandContext<CommandSourceStack> context) {
        ServerLevel level = context.getSource().getLevel();
        BlockPos nest = BeachNights.of(level).call(level, BlockPos.containing(context.getSource().getPosition()));
        if (nest == null) {
            context.getSource().sendFailure(Component.translatable("commands.dinomod.nest.no_beach"));
            return 0;
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.dinomod.nest.night", nest.toShortString()), true);
        return 1;
    }

    private static int findNest(CommandContext<CommandSourceStack> context, EntityType<?> type) {
        ServerLevel level = context.getSource().getLevel();
        BlockPos here = BlockPos.containing(context.getSource().getPosition());
        List<Holder.Reference<Structure>> nests = level.registryAccess().registryOrThrow(Registries.STRUCTURE).holders()
            .filter(holder -> holder.value() instanceof NestStructure nest && nest.species() == type).toList();
        Pair<BlockPos, Holder<Structure>> found = nests.isEmpty() ? null : level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(nests), here, FIND_REACH, false);
        StructureStart start = found == null ? null : level.getChunk(SectionPos.blockToSectionCoord(found.getFirst().getX()), SectionPos.blockToSectionCoord(found.getFirst().getZ()), ChunkStatus.STRUCTURE_STARTS)
            .getStartForStructure(found.getSecond().value());
        if (start == null || start.getPieces().isEmpty() || !(start.getPieces().getFirst() instanceof NestPiece piece)) {
            context.getSource().sendFailure(Component.translatable("commands.dinomod.nest.none", type.getDescription()));
            return 0;
        }
        BlockPos nest = piece.nest();
        // Next to it, not on top of the eggs.
        String teleport = "/tp @s " + (nest.getX() + BESIDE_NEST) + " " + (nest.getY() + 1) + " " + nest.getZ();
        Component place = ComponentUtils.wrapInSquareBrackets(Component.translatable("chat.coordinates", nest.getX(), nest.getY(), nest.getZ()))
            .withStyle(style -> style.withColor(ChatFormatting.GREEN).withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, teleport)));
        int away = (int) Math.sqrt(nest.atY(0).distSqr(here.atY(0)));
        context.getSource().sendSuccess(() -> Component.translatable("commands.dinomod.nest.found", type.getDescription(), place, away), false);
        return 1;
    }

    private static int countWildlife(CommandContext<CommandSourceStack> context) {
        Census census = Census.around(context.getSource().getLevel(), context.getSource().getPosition());
        context.getSource().sendSuccess(() -> Component.translatable("commands.dinomod.wildlife.success", census.toString()), false);
        return 1;
    }

    private static int setTorpor(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        float amount = FloatArgumentType.getFloat(context, AMOUNT);
        return change(context, "torpor", dinosaur -> dinosaur.torpor().set(amount), amount);
    }

    private static int setGrowth(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        float percent = FloatArgumentType.getFloat(context, PERCENT);
        return change(context, "growth", dinosaur -> dinosaur.growth().set(percent / 100.0F), percent);
    }

    private static int setLevel(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        int level = IntegerArgumentType.getInteger(context, AMOUNT);
        return change(context, "level", dinosaur -> dinosaur.levels().setLevel(level), level);
    }

    private static int setPoints(CommandContext<CommandSourceStack> context, Stat stat, int mutated, int trained) throws CommandSyntaxException {
        int born = IntegerArgumentType.getInteger(context, BORN);
        return change(context, "points", dinosaur -> dinosaur.levels().setPoints(stat, born, mutated, trained), stat.getSerializedName(), born, mutated, trained);
    }

    private static int setNature(CommandContext<CommandSourceStack> context, Nature nature) throws CommandSyntaxException {
        return change(context, "nature", dinosaur -> dinosaur.levels().setNature(nature), nature.title());
    }

    private static int setPregnancy(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        float percent = FloatArgumentType.getFloat(context, PERCENT);
        int pregnant = 0;
        for (Entity entity : EntityArgument.getEntities(context, TARGETS)) {
            if (entity instanceof DinosaurEntity dinosaur && dinosaur.breeding().expect(percent / 100.0F)) {
                pregnant++;
            }
        }
        if (pregnant == 0) {
            context.getSource().sendFailure(Component.translatable("commands.dinomod.pregnancy.none"));
            return 0;
        }
        int count = pregnant;
        context.getSource().sendSuccess(() -> Component.translatable("commands.dinomod.pregnancy.success", percent, count), true);
        return count;
    }

    private static int setFood(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        float percent = FloatArgumentType.getFloat(context, PERCENT);
        return change(context, "food", dinosaur -> dinosaur.food().fill(percent / 100.0F), percent);
    }

    private static int tame(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        UUID owner = context.getSource().getPlayerOrException().getUUID();
        int tamed = 0;
        for (Entity entity : EntityArgument.getEntities(context, TARGETS)) {
            if (entity instanceof DinosaurEntity dinosaur && !dinosaur.isTame()) {
                dinosaur.taming().finish(owner);
                tamed++;
            }
        }
        if (tamed == 0) {
            context.getSource().sendFailure(Component.translatable("commands.dinomod.tame.none"));
            return 0;
        }
        int count = tamed;
        context.getSource().sendSuccess(() -> Component.translatable("commands.dinomod.tame.success", count), true);
        return count;
    }

    /** @param details what its message says before the number of dinosaurs */
    private static int change(CommandContext<CommandSourceStack> context, String name, Consumer<DinosaurEntity> change, Object... details) throws CommandSyntaxException {
        int changed = 0;
        for (Entity entity : EntityArgument.getEntities(context, TARGETS)) {
            if (entity instanceof DinosaurEntity dinosaur) {
                change.accept(dinosaur);
                changed++;
            }
        }
        if (changed == 0) {
            context.getSource().sendFailure(Component.translatable("commands.dinomod.none"));
            return 0;
        }
        int count = changed;
        Object[] message = Arrays.copyOf(details, details.length + 1);
        message[details.length] = count;
        context.getSource().sendSuccess(() -> Component.translatable("commands.dinomod." + name + ".success", message), true);
        return count;
    }

    private static int logTorpor(CommandContext<CommandSourceStack> context) {
        boolean enabled = BoolArgumentType.getBool(context, ENABLED);
        TorporLog.setEnabled(enabled);
        context.getSource().sendSuccess(() -> Component.translatable("commands.dinomod.torpor.log." + (enabled ? "on" : "off")), true);
        return 1;
    }

    /** Not that of its animation, because some share one. */
    private static String nameOf(DinosaurAction action) {
        return action.name().toLowerCase(Locale.ROOT);
    }

    private static int animate(CommandContext<CommandSourceStack> context, DinosaurAction action) throws CommandSyntaxException {
        int started = 0;
        for (Entity entity : EntityArgument.getEntities(context, TARGETS)) {
            if (entity instanceof DinosaurEntity dinosaur && dinosaur.animate(action)) {
                started++;
            }
        }
        if (started == 0) {
            context.getSource().sendFailure(Component.translatable("commands.dinomod.animate.none"));
            return 0;
        }
        int count = started;
        context.getSource().sendSuccess(() -> Component.translatable("commands.dinomod.animate.success", nameOf(action), count), true);
        return count;
    }
}
