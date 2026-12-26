package net.axelwf.dinomod.registry;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.fossil.DigSitePiece;
import net.axelwf.dinomod.fossil.DigSiteStructure;
import net.axelwf.dinomod.nest.NestPiece;
import net.axelwf.dinomod.nest.NestStructure;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

public final class ModStructures {
    private static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(DinoMod.MOD_ID, Registries.STRUCTURE_TYPE);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(DinoMod.MOD_ID, Registries.STRUCTURE_PIECE);

    public static final RegistrySupplier<StructureType<NestStructure>> NEST = TYPES.register("nest", () -> () -> NestStructure.CODEC);
    public static final RegistrySupplier<StructurePieceType> NEST_PIECE = PIECES.register("nest", () -> (StructurePieceType.ContextlessType) NestPiece::new);

    public static final RegistrySupplier<StructureType<DigSiteStructure>> DIG_SITE = TYPES.register("dig_site", () -> () -> DigSiteStructure.CODEC);
    public static final RegistrySupplier<StructurePieceType> DIG_SITE_PIECE = PIECES.register("dig_site", () -> (StructurePieceType.ContextlessType) DigSitePiece::new);

    private ModStructures() {
    }

    public static void register() {
        TYPES.register();
        PIECES.register();
    }
}
