package net.axelwf.dinomod;

import dev.architectury.event.events.common.CommandRegistrationEvent;
import dev.architectury.networking.NetworkManager;
import dev.architectury.utils.Env;
import dev.architectury.utils.EnvExecutor;
import net.axelwf.dinomod.command.DinoModCommand;
import net.axelwf.dinomod.compendium.Compendiums;
import net.axelwf.dinomod.config.DinoModConfig;
import net.axelwf.dinomod.entity.Riding;
import net.axelwf.dinomod.herd.Herds;
import net.axelwf.dinomod.network.CameraPayload;
import net.axelwf.dinomod.network.CompendiumPagePayload;
import net.axelwf.dinomod.network.CompendiumPayload;
import net.axelwf.dinomod.network.HerdOrderPayload;
import net.axelwf.dinomod.network.HerdPayload;
import net.axelwf.dinomod.network.OpenCompendiumPayload;
import net.axelwf.dinomod.network.PerchPayload;
import net.axelwf.dinomod.network.RiderActionPayload;
import net.axelwf.dinomod.network.RosterMovePayload;
import net.axelwf.dinomod.network.RosterViewPayload;
import net.axelwf.dinomod.network.StationPayload;
import net.axelwf.dinomod.network.SubjectPayload;
import net.axelwf.dinomod.network.TakeSkullPayload;
import net.axelwf.dinomod.registry.ModBlocks;
import net.axelwf.dinomod.registry.ModComponents;
import net.axelwf.dinomod.registry.ModCreativeTabs;
import net.axelwf.dinomod.registry.ModEffects;
import net.axelwf.dinomod.registry.ModEntityTypes;
import net.axelwf.dinomod.registry.ModFeatures;
import net.axelwf.dinomod.registry.ModGameRules;
import net.axelwf.dinomod.registry.ModItems;
import net.axelwf.dinomod.registry.ModMenus;
import net.axelwf.dinomod.registry.ModRecipes;
import net.axelwf.dinomod.registry.ModStructures;
import net.axelwf.dinomod.remains.Remains;
import net.axelwf.dinomod.nest.BeachNights;
import net.axelwf.dinomod.network.AskFamilyPayload;
import net.axelwf.dinomod.network.AskOwnedPayload;
import net.axelwf.dinomod.network.ChooseHologramPayload;
import net.axelwf.dinomod.network.FamilyPayload;
import net.axelwf.dinomod.network.HologramPayload;
import net.axelwf.dinomod.network.OwnedPayload;
import net.axelwf.dinomod.spawning.DinosaurSpawner;
import net.axelwf.dinomod.spawning.ReplacedAnimals;
import net.axelwf.dinomod.world.AmberOre;
import net.axelwf.dinomod.world.FallingTrees;
import net.axelwf.dinomod.zoo.Tank;
import net.minecraft.resources.ResourceLocation;

public final class DinoMod {
    public static final String MOD_ID = "dinomod";

    private static boolean initialized;

    private DinoMod() {
    }

    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        DinoModConfig.load();
        ModEffects.register();
        ModEntityTypes.register();
        ModCreativeTabs.register();
        ModComponents.register();
        ModBlocks.register();
        ModItems.register();
        ModRecipes.register();
        ModMenus.register();
        ModGameRules.register();
        ModFeatures.register();
        ModStructures.register();
        Remains.register();
        Herds.register();
        Riding.register();
        RiderActionPayload.register();
        RosterMovePayload.register();
        HerdOrderPayload.register();
        PerchPayload.register();
        StationPayload.register();
        OpenCompendiumPayload.register();
        CameraPayload.register();
        TakeSkullPayload.register();
        ChooseHologramPayload.register();
        AskFamilyPayload.register();
        AskOwnedPayload.register();
        EnvExecutor.runInEnv(Env.SERVER, () -> () -> {
            NetworkManager.registerS2CPayloadType(RosterViewPayload.TYPE, RosterViewPayload.CODEC);
            NetworkManager.registerS2CPayloadType(HerdPayload.TYPE, HerdPayload.CODEC);
            NetworkManager.registerS2CPayloadType(CompendiumPayload.TYPE, CompendiumPayload.CODEC);
            NetworkManager.registerS2CPayloadType(CompendiumPagePayload.TYPE, CompendiumPagePayload.CODEC);
            NetworkManager.registerS2CPayloadType(HologramPayload.TYPE, HologramPayload.CODEC);
            NetworkManager.registerS2CPayloadType(FamilyPayload.TYPE, FamilyPayload.CODEC);
            NetworkManager.registerS2CPayloadType(OwnedPayload.TYPE, OwnedPayload.CODEC);
            NetworkManager.registerS2CPayloadType(SubjectPayload.TYPE, SubjectPayload.CODEC);
        });
        DinosaurSpawner.register();
        Tank.register();
        ReplacedAnimals.register();
        FallingTrees.register();
        AmberOre.register();
        BeachNights.register();
        Compendiums.register();
        CommandRegistrationEvent.EVENT.register((dispatcher, registry, selection) -> DinoModCommand.register(dispatcher));
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
