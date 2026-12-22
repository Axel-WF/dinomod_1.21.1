package net.axelwf.dinomod;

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
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
