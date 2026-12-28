package net.axelwf.dinomod.client.compendium;

import com.mojang.blaze3d.platform.InputConstants;
import dev.architectury.event.events.client.ClientPlayerEvent;
import dev.architectury.event.events.client.ClientTickEvent;
import dev.architectury.networking.NetworkManager;
import dev.architectury.registry.ReloadListenerRegistry;
import dev.architectury.registry.client.keymappings.KeyMappingRegistry;
import java.util.HashMap;
import java.util.Map;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.client.renderer.Portraits;
import net.axelwf.dinomod.compendium.Compendiums;
import net.axelwf.dinomod.compendium.Guide;
import net.axelwf.dinomod.compendium.Page;
import net.axelwf.dinomod.compendium.goal.GoalsView;
import net.axelwf.dinomod.network.CompendiumPagePayload;
import net.axelwf.dinomod.network.CompendiumPayload;
import net.axelwf.dinomod.network.FamilyPayload;
import net.axelwf.dinomod.network.OpenCompendiumPayload;
import net.axelwf.dinomod.network.OwnedPayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.EntityType;

/** What the server has told about the player's own compendium, and the key that opens it. */
public final class CompendiumClient {
    /** On no key until somebody chooses one. */
    private static final KeyMapping OPEN = new KeyMapping("key.dinomod.compendium", InputConstants.UNKNOWN.getValue(), "key.categories.dinomod");

    private static final Map<EntityType<?>, Page> PAGES = new HashMap<>();
    private static Guide guide = Guide.EMPTY;
    private static GoalsView goals = GoalsView.EMPTY;
    /** The scale of the pictures that are there. */
    private static int pictureScale;

    private CompendiumClient() {
    }

    public static void register() {
        KeyMappingRegistry.register(OPEN);
        Viewfinder.register();
        ClientTickEvent.CLIENT_POST.register(CompendiumClient::tick);
        ClientPlayerEvent.CLIENT_PLAYER_QUIT.register(player -> {
            PAGES.clear();
            FamilyPage.forget();
            MinePage.forget();
        });
        ReloadListenerRegistry.register(PackType.CLIENT_RESOURCES, (ResourceManagerReloadListener) resources -> forgetPictures(), DinoMod.id("compendium_pictures"));
        NetworkManager.registerReceiver(NetworkManager.s2c(), CompendiumPayload.TYPE, CompendiumPayload.CODEC, (payload, context) -> context.queue(() -> {
            PAGES.clear();
            PAGES.putAll(payload.pages());
            guide = payload.guide();
            goals = payload.goals();
            Pictures.open(payload.album());
            Minecraft.getInstance().setScreen(payload.computer() ? new ComputerScreen() : new CompendiumScreen());
        }));
        NetworkManager.registerReceiver(NetworkManager.s2c(), OwnedPayload.TYPE, OwnedPayload.CODEC, (payload, context) -> context.queue(() -> MinePage.receive(payload.dinosaurs())));
        NetworkManager.registerReceiver(NetworkManager.s2c(), FamilyPayload.TYPE, FamilyPayload.CODEC, (payload, context) -> context.queue(() -> FamilyPage.receive(payload.family())));
        NetworkManager.registerReceiver(NetworkManager.s2c(), CompendiumPagePayload.TYPE, CompendiumPagePayload.CODEC, (payload, context) -> context.queue(() -> {
            PAGES.put(payload.species(), payload.page());
            // Whoever does not care about the book is not told about it either, and whoever reads in it sees it there.
            if ((payload.reached().isPresent() || payload.skull()) && !(Minecraft.getInstance().screen instanceof CompendiumScreen || Minecraft.getInstance().screen instanceof ComputerScreen) && Compendiums.hasBook(context.getPlayer())) {
                CompendiumToast.show(payload.species(), payload.page(), payload.reached().orElse(null), payload.skull());
            }
        }));
    }

    private static void tick(Minecraft minecraft) {
        while (OPEN.consumeClick()) {
            if (minecraft.player != null && Compendiums.hasBook(minecraft.player)) {
                NetworkManager.sendToServer(new OpenCompendiumPayload());
            }
        }
    }

    /** Pictures are as big as they are on the screen, so another scale needs new ones. */
    static void fitPictures(int scale) {
        if (pictureScale != scale) {
            forgetPictures();
            pictureScale = scale;
        }
    }

    static void forgetPictures() {
        Portraits.forget();
        IconArt.forget();
        Pictures.forget();
    }

    static Page page(EntityType<?> species) {
        return PAGES.getOrDefault(species, Page.EMPTY);
    }

    static Guide guide() {
        return guide;
    }

    static GoalsView goals() {
        return goals;
    }
}
