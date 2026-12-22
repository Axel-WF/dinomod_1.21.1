package net.axelwf.dinomod.fabric.client;

import net.axelwf.dinomod.client.DinoModClient;
import net.fabricmc.api.ClientModInitializer;

public final class DinoModFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        DinoModClient.init();
    }
}
