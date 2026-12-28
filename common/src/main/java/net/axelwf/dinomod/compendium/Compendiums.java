package net.axelwf.dinomod.compendium;

import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import dev.architectury.networking.NetworkManager;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.axelwf.dinomod.compendium.goal.Goals;
import net.axelwf.dinomod.egg.DinosaurEgg;
import net.axelwf.dinomod.entity.DinosaurColor;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.axelwf.dinomod.fossil.FossilItem;
import net.axelwf.dinomod.herd.Herds;
import net.axelwf.dinomod.item.AnimalBucketItem;
import net.axelwf.dinomod.network.CompendiumPagePayload;
import net.axelwf.dinomod.network.CompendiumPayload;
import net.axelwf.dinomod.registry.ModEntityTypes;
import net.axelwf.dinomod.registry.ModItems;
import net.axelwf.dinomod.remains.Remains;
import net.axelwf.dinomod.roster.OwnedDinosaurs;
import net.axelwf.dinomod.zoo.MetalSkull;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.saveddata.SavedData;

/** The {@link Compendium} of every player, and everything that writes something into one. Saved with the overworld, like the herds. */
public final class Compendiums extends SavedData {
    private static final String FILE = "dinomod_compendiums";
    private static final String TAG = "Compendiums";
    private static final String ID_TAG = "Id";
    private static final int ALBUM_LETTERS = 16;

    private final Map<UUID, Compendium> compendiums = new HashMap<>();
    /** No other world has the same, so that nobody finds his pictures of another one in his album. */
    private UUID id = UUID.randomUUID();
    private MinecraftServer server;
    /** While he gets everything at once, nobody has to be told about each of it. */
    private boolean quiet;

    public static void register() {
        TickEvent.SERVER_POST.register(Observer::tick);
        PlayerEvent.PLAYER_JOIN.register(Compendiums::welcome);
        Goals.register();
    }

    /** Whoever comes into the world for the first time gets a book. */
    private static void welcome(ServerPlayer player) {
        // Nobody has played any time before his first join, and after that everybody has.
        if (player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) == 0 && !hasBook(player) && !player.getEnderChestInventory().hasAnyMatching(stack -> stack.is(ModItems.COMPENDIUM.get()))) {
            player.getInventory().add(new ItemStack(ModItems.COMPENDIUM.get()));
        }
    }

    public static Compendiums of(MinecraftServer server) {
        Compendiums compendiums = server.overworld().getDataStorage().computeIfAbsent(new Factory<>(Compendiums::new, Compendiums::load, null), FILE);
        compendiums.server = server;
        return compendiums;
    }

    public static Compendium of(ServerPlayer player) {
        return of(player.server).compendium(player.getUUID());
    }

    /** Everyone has one, but it may be empty. */
    public Compendium compendium(UUID owner) {
        return compendiums.computeIfAbsent(owner, id -> new Compendium(this, id));
    }

    /** Under which name the computer of a player keeps his pictures of this world. */
    String album(UUID player) {
        return UUID.nameUUIDFromBytes((id + ":" + player).getBytes(StandardCharsets.UTF_8)).toString().replace("-", "").substring(0, ALBUM_LETTERS);
    }

    void changed(Compendium compendium, EntityType<?> species, Page before, Page after) {
        setDirty();
        ServerPlayer player = quiet ? null : server.getPlayerList().getPlayer(compendium.owner());
        if (player != null) {
            NetworkManager.sendToPlayer(player, CompendiumPagePayload.of(species, before, after));
        }
    }

    // ---- opening it

    /** Whether he carries a book. */
    public static boolean hasBook(Player player) {
        return player.getInventory().hasAnyMatching(stack -> stack.is(ModItems.COMPENDIUM.get()));
    }

    /** Shows a player his own, in the book. */
    public static void open(ServerPlayer player) {
        open(player, false);
    }

    /** @param computer whether he uses a computer, which can do more */
    static void open(ServerPlayer player, boolean computer) {
        Compendium compendium = of(player);
        if (!compendium.isCaughtUp()) {
            of(player.server).catchUp(player, compendium);
        }
        NetworkManager.sendToPlayer(player, new CompendiumPayload(compendium.pages(), Guide.of(player.server), Goals.view(player, compendium), of(player.server).album(player.getUUID()), computer));
    }

    /** Whoever has played before there was a compendium gets what the game can still know: what he carries, and his dinosaurs in his herd or close enough to be loaded. */
    private void catchUp(ServerPlayer player, Compendium compendium) {
        quiet = true;
        try {
            look(compendium, player.getInventory());
            look(compendium, player.getEnderChestInventory());
            Herds.of(server).herd(player.getUUID()).members().forEach(member -> keeps(compendium, member.species(), member.female(), member.colors(), member.grown() >= 1.0F));
            for (ServerLevel level : server.getAllLevels()) {
                for (DinosaurEntity dinosaur : ((DinosaurTracker) level).dinomod$dinosaurs()) {
                    if (!dinosaur.isRemoved() && dinosaur.isOwnedBy(player)) {
                        keeps(compendium, dinosaur.getType(), dinosaur.isFemale(), dinosaur.colors(), false);
                        compendium.change(dinosaur.getType(), page -> owns(page, dinosaur));
                    }
                }
            }
            compendium.setCaughtUp();
        } finally {
            quiet = false;
        }
    }

    /** What a player must have done if this one is his. */
    static Page owns(Page page, DinosaurEntity dinosaur) {
        Page after = page.with(Step.EGG);
        if (dinosaur.growth().isAdult() && !dinosaur.taming().wasGrown()) {
            after = after.with(Step.RAISED);
        }
        // Only breeding gives it one of those.
        return dinosaur.levels().talents().mutations() > 0 ? after.with(Step.BRED) : after;
    }

    private static void look(Compendium compendium, Container container) {
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            holds(compendium, container.getItem(slot));
        }
    }

    private static void keeps(Compendium compendium, EntityType<?> species, boolean female, Map<Integer, DinosaurColor> colors, boolean grown) {
        DinosaurSpecies known = DinosaurSpecies.of(species);
        if (known != null) {
            compendium.change(species, page -> {
                Page mine = page.with(Step.SEEN).with(Step.EGG).met(female).with(Coat.of(known, colors, false));
                return grown ? mine.with(Step.RAISED) : mine;
            });
        }
    }

    // ---- what a player does

    /** Something else is in a slot of his inventory now. */
    public static void received(ServerPlayer player, ItemStack stack) {
        if (stack.is(ModItems.EGG.get()) || stack.getItem() instanceof FossilItem || stack.getItem() instanceof AnimalBucketItem || stack.is(Trophies.ALL)) {
            holds(of(player), stack);
        }
        Remains remains = Remains.from(stack);
        if (remains != null) {
            // It is dead for sure, even if it was not loaded when that happened.
            remains.id().ifPresent(id -> OwnedDinosaurs.forget(player.server, id));
        }
    }

    private static void holds(Compendium compendium, ItemStack stack) {
        DinosaurEgg egg = DinosaurEgg.from(stack);
        if (egg != null) {
            if (DinosaurSpecies.of(egg.species()) != null) {
                compendium.change(egg.species(), page -> page.with(Step.EGG));
            }
            return;
        }
        if (stack.getItem() instanceof AnimalBucketItem bucket) {
            CustomData data = stack.getOrDefault(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY);
            compendium.change(bucket.species(), page -> data.isEmpty() ? page.with(Step.SEEN) : page.with(Step.SEEN).met(data.copyTag().getBoolean("Female")));
            return;
        }
        boolean fossil = stack.getItem() instanceof FossilItem;
        EntityType<?> species = stack.getItem() instanceof FossilItem bones ? bones.species() : Trophies.species(stack);
        if (species != null) {
            compendium.change(species, page -> page.found(fossil, !fossil, Trophies.of(species) != null));
        }
    }

    /** Gives him a skull he has earned. There is only one of each. */
    public static void takeSkull(ServerPlayer player, EntityType<?> species, int metal) {
        Compendium compendium = of(player);
        DinosaurSpecies known = DinosaurSpecies.of(species);
        if (known != null && compendium.page(species).offers(known, metal)) {
            compendium.change(species, page -> page.take(metal));
            player.getInventory().placeItemBackInInventory(new MetalSkull(species, metal, player.getGameProfile().getName()).toStack());
            player.level().playSound(null, player, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.5F, 0.8F);
        }
    }

    /** It took food out of his hand, or has just begun to belong to him. */
    public static void wonOver(MinecraftServer server, UUID player, DinosaurEntity dinosaur) {
        of(server).compendium(player).change(dinosaur.getType(), page -> page.with(Step.EGG));
    }

    /** It is an adult from now on. */
    public static void grownUp(DinosaurEntity dinosaur) {
        reach(dinosaur, Step.RAISED);
    }

    /** She has laid an egg or had a young one, with a mate. */
    public static void bred(DinosaurEntity mother) {
        reach(mother, Step.BRED);
    }

    private static void reach(DinosaurEntity dinosaur, Step step) {
        UUID owner = dinosaur.getOwnerUUID();
        if (owner != null && dinosaur.getServer() != null) {
            of(dinosaur.getServer()).compendium(owner).change(dinosaur.getType(), page -> page.with(step));
        }
    }

    /** Animals whose page is golden, with their looks. In creative mode those are all of them, for whoever builds a museum. */
    public static Map<EntityType<?>, List<Coat>> golden(ServerPlayer player) {
        Map<EntityType<?>, List<Coat>> golden = new HashMap<>();
        Compendium compendium = of(player);
        ModEntityTypes.dinosaurs().forEach(type -> {
            Page page = compendium.page(type.get());
            DinosaurSpecies species = DinosaurSpecies.of(type.get());
            if (page.isComplete(species) || player.isCreative()) {
                golden.put(type.get(), Coat.fill(species, page.coats()));
            }
        });
        return golden;
    }

    // ---- saving

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putUUID(ID_TAG, id);
        tag.put(TAG, Compendium.Saved.CODEC.listOf().encodeStart(NbtOps.INSTANCE, compendiums.values().stream().map(Compendium::save).toList()).getOrThrow());
        return tag;
    }

    private static Compendiums load(CompoundTag tag, HolderLookup.Provider registries) {
        Compendiums all = new Compendiums();
        if (tag.hasUUID(ID_TAG)) {
            all.id = tag.getUUID(ID_TAG);
        } else {
            all.setDirty();
        }
        // One by one, so that a mistake in one of them does not cost everybody theirs.
        for (Tag saved : tag.getList(TAG, Tag.TAG_COMPOUND)) {
            Compendium.Saved.CODEC.parse(NbtOps.INSTANCE, saved).result().ifPresent(one -> all.compendiums.put(one.owner(), Compendium.load(all, one)));
        }
        return all;
    }
}
