package net.axelwf.dinomod.client;

public final class DinoModClient {
    private static boolean initialized;

    private DinoModClient() {
    }

    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;
    }
}
