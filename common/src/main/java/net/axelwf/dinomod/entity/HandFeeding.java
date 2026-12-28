package net.axelwf.dinomod.entity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import net.axelwf.dinomod.compendium.Compendiums;
import net.axelwf.dinomod.config.DinoModConfig;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Winning over wild ones by hand. For most species that only works with the young, and while no grown one of its kind is awake nearby. After
 * enough meals it belongs to whoever gave it the most. {@link HandTaming} has the numbers of a species, and how a young one without its parents
 * behaves is up to {@link net.axelwf.dinomod.entity.ai.LostGoal}. All of this is only known on the server, apart from who takes which food.
 */
public final class HandFeeding {
    /** Grown ones this close keep it from eating, in blocks. */
    private static final double GUARDED = 24.0;
    /** How long nobody has to feed it until it forgets a meal, and how long until the next one. */
    private static final int MEMORY = Visit.DAY;
    private static final int FORGETTING = Visit.DAY / 4;
    /** Meals that being hit costs. */
    private static final float HIT_COST = 1.0F;
    /** Allows for rounding. */
    private static final float ENOUGH = 0.999F;
    private static final byte SMOKE_EVENT = 6;
    /** So many kinds of food it names at most. */
    private static final int NAMED_FOODS = 3;
    /** How close the hand still has to be when the jaws close, in blocks. */
    private static final double TAKING_DISTANCE = 4.0;
    /** Ticks between two times that it shies away. */
    private static final int SHY_INTERVAL = 140;
    private static final float TICKS_PER_SECOND = 20.0F;
    private static final String TAG = "HandFeeding";
    private static final String TRUST_TAG = "Trust";
    private static final String PLAYER_TAG = "Player";
    private static final String MEALS_TAG = "Meals";
    private static final String READY_TAG = "Ready";
    private static final String FORGETS_TAG = "Forgets";

    private final DinosaurEntity dinosaur;
    /** Null for species that nobody wins over like this. */
    private final @Nullable HandTaming taming;
    /** What each player has given it, in whole meals. */
    private final Map<UUID, Float> trust = new HashMap<>();
    /** When it takes the next meal, and when it forgets one, in game time. */
    private long readyAt;
    private long forgetsAt;
    /** Whose hand it takes something out of right now. */
    private @Nullable Player giver;
    private boolean joyful;
    /** Its mother, if she looks after it now and then. */
    private final @Nullable MotherVisits visits;
    /** The one it has come to look after, if it is such a mother. */
    private @Nullable DinosaurEntity young;
    private int nextShy;

    HandFeeding(DinosaurEntity dinosaur, @Nullable HandTaming taming) {
        this.dinosaur = dinosaur;
        this.taming = taming;
        Mammal mammal = dinosaur.species().mammal();
        this.visits = mammal != null && mammal.visited() ? new MotherVisits(dinosaur) : null;
    }

    /** Whether it can still be won over: its species trusts at any age, it is less than half grown, or it already trusts somebody a little. Such a wild one runs instead of fighting. */
    public boolean isPossible() {
        return taming != null && !dinosaur.isTame() && (taming.atAnyAge() || !trust.isEmpty() || !dinosaur.growth().hasReached(GrowthStage.ADOLESCENT));
    }

    /** Whether grown ones can be won over as well. */
    public boolean trustsAtAnyAge() {
        return taming != null && taming.atAnyAge();
    }

    /** Whole meals until it trusts whoever fed it, or 0 if nobody wins it over like this. */
    public int meals() {
        return taming == null ? 0 : taming.meals();
    }

    /** The same, and neither grown ones nearby nor the call of its mother keep it from eating. */
    public boolean isApproachable() {
        return isPossible() && !hearsMother() && !(taming.guarded() && isGuarded());
    }

    private boolean hearsMother() {
        return visits != null && visits.isExpected();
    }

    /** Whether it can still be won over, and there is no grown one of its kind around. A mother who only looks after it now and then does not change what it does. */
    public boolean isAlone() {
        return isPossible() && dinosaur.pack().mates(GUARDED).stream().noneMatch(mate -> mate.growth().hasReached(GrowthStage.ADOLESCENT) && mate.handFeeding().young == null);
    }

    private boolean isGuarded() {
        return dinosaur.pack().mates(GUARDED).stream().anyMatch(HandFeeding::keepsAway);
    }

    private static boolean keepsAway(DinosaurEntity mate) {
        return mate.growth().hasReached(GrowthStage.ADOLESCENT) && !mate.handFeeding().isPossible();
    }

    void lookAfter(DinosaurEntity young) {
        this.young = young;
    }

    /** The one it has come to look after, or null for everybody else. */
    public @Nullable DinosaurEntity young() {
        return young;
    }

    /** From 0 to 1. */
    public float progress() {
        return taming == null ? 0.0F : Math.min(total() / taming.meals(), 1.0F);
    }

    private float total() {
        float total = 0.0F;
        for (float meals : trust.values()) {
            total += meals;
        }
        return total;
    }

    /**
     * Somebody holds out something. Returns whether that is food for a wild one that is awake, or other food for one that can be won over, on both
     * sides. Whether it takes it is another question.
     */
    boolean offer(Player player, ItemStack stack) {
        if (taming == null || dinosaur.isTame() || !dinosaur.isAlive() || dinosaur.isKnockedOut()) {
            return false;
        }
        if (dinosaur.species().diet().value(stack) <= 0.0F) {
            return isPossible() && refuses(player, stack);
        }
        if (!dinosaur.level().isClientSide && dinosaur.action() != DinosaurAction.TAKE_FOOD) {
            Component refusal = refusal(stack);
            if (refusal != null) {
                player.displayClientMessage(refusal, true);
                dinosaur.level().broadcastEntityEvent(dinosaur, SMOKE_EVENT);
                shyAway();
            } else if (!dinosaur.species().animations().has(DinosaurAction.TAKE_FOOD.animation())) {
                eat(player, stack.consumeAndReturn(1, player));
            } else if (dinosaur.animate(DinosaurAction.TAKE_FOOD)) {
                giver = player;
            }
        }
        return true;
    }

    /** Shows that it does not eat this, and says what it does eat. Only for what is food to somebody, anything else is not an offer. */
    private boolean refuses(Player player, ItemStack stack) {
        if (!stack.has(DataComponents.FOOD) && !stack.is(ItemTags.COW_FOOD) && !stack.is(ItemTags.CHICKEN_FOOD)) {
            return false;
        }
        if (!dinosaur.level().isClientSide) {
            player.displayClientMessage(eats(), true);
            dinosaur.level().broadcastEntityEvent(dinosaur, SMOKE_EVENT);
            shyAway();
        }
        return true;
    }

    /** What it takes out of a hand, in a few words. */
    private Component eats() {
        List<Holder<Item>> favorites = new ArrayList<>();
        BuiltInRegistries.ITEM.getTagOrEmpty(dinosaur.species().diet().favorites()).forEach(favorites::add);
        if (favorites.stream().allMatch(item -> item.is(ItemTags.FISHES))) {
            return Component.translatable("feeding.dinomod.eats_fish");
        }
        if (favorites.stream().allMatch(item -> item.is(ItemTags.MEAT))) {
            return Component.translatable("feeding.dinomod.eats_meat");
        }
        List<Component> names = favorites.stream().limit(NAMED_FOODS).<Component>map(item -> Component.translatable(item.value().getDescriptionId())).toList();
        return Component.translatable("feeding.dinomod.eats", ComponentUtils.formatList(names, Component.literal(", "), Function.identity()));
    }

    /** Backs off if its species does that, but not all the time. */
    public void shyAway() {
        if (dinosaur.tickCount >= nextShy && dinosaur.animate(DinosaurAction.SHY)) {
            nextShy = dinosaur.tickCount + SHY_INTERVAL;
        }
    }

    /** Its jaws close. By now the food may be gone, or whoever held it. */
    private void take(Player player) {
        if (!player.isAlive() || !dinosaur.closestPoint(player.getEyePosition()).closerThan(player.getEyePosition(), TAKING_DISTANCE)) {
            return;
        }
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (dinosaur.food().isFavorite(stack)) {
                eat(player, stack.consumeAndReturn(1, player));
                joyful = dinosaur.isTame();
                return;
            }
        }
    }

    /** Why it does not eat, or null if it does. */
    private @Nullable Component refusal(ItemStack stack) {
        if (!isPossible()) {
            return message("too_old");
        }
        if (dinosaur.threat() != null) {
            return message("scared");
        }
        if (hearsMother()) {
            return message("listening");
        }
        if (taming.guarded() && isGuarded()) {
            return message("guarded");
        }
        if (dinosaur.species().diet().value(stack) < 1.0F) {
            return message("picky");
        }
        long left = readyAt - dinosaur.level().getGameTime();
        return left > 0 ? message("chewing", Mth.ceil(left / TICKS_PER_SECOND)) : null;
    }

    private Component message(String key, Object... details) {
        Object[] all = new Object[details.length + 1];
        all[0] = dinosaur.getName();
        System.arraycopy(details, 0, all, 1, details.length);
        return Component.translatable("feeding.dinomod." + key, all);
    }

    private void eat(Player player, ItemStack meal) {
        long now = dinosaur.level().getGameTime();
        dinosaur.visit().interrupt();
        dinosaur.food().eat(meal);
        Compendiums.wonOver(dinosaur.getServer(), player.getUUID(), dinosaur);
        trust.merge(player.getUUID(), DinoModConfig.get().taming().speed(), Float::sum);
        readyAt = now + taming.pause();
        forgetsAt = now + MEMORY;
        if (total() < taming.meals() * ENOUGH) {
            showTrust();
            if (visits != null) {
                visits.fed();
            }
            player.displayClientMessage(message("ate", Mth.floor(progress() * 100.0F)), true);
            return;
        }
        UUID favorite = favorite(player.getUUID());
        trust.clear();
        dinosaur.taming().finish(favorite);
        if (!favorite.equals(player.getUUID())) {
            player.displayClientMessage(message("other"), true);
        }
    }

    /** Whoever gave it the most, or this one if others gave it just as much. */
    private UUID favorite(UUID last) {
        UUID favorite = last;
        for (Map.Entry<UUID, Float> player : trust.entrySet()) {
            if (player.getValue() > trust.get(favorite)) {
                favorite = player.getKey();
            }
        }
        return favorite;
    }

    /** One heart for each meal so far. */
    private void showTrust() {
        if (dinosaur.level() instanceof ServerLevel level) {
            double spread = dinosaur.getBbWidth() / 2.0;
            level.sendParticles(ParticleTypes.HEART, dinosaur.getX(), dinosaur.getY(1.0) + 0.4, dinosaur.getZ(), Math.max(Mth.floor(total()), 1), spread, 0.2, spread, 0.0);
        }
    }

    /** Runs on the server. */
    void tick() {
        if (visits != null && isPossible()) {
            visits.tick();
        }
        if (giver != null && dinosaur.action() != DinosaurAction.TAKE_FOOD) {
            giver = null;
        } else if (giver != null && dinosaur.actionTicks() == dinosaur.takingTick()) {
            take(giver);
        } else if (joyful && !dinosaur.isActing()) {
            joyful = false;
            dinosaur.animate(DinosaurAction.LEAP);
        }
        if (trust.isEmpty()) {
            return;
        }
        if (dinosaur.isTame()) {
            trust.clear();
            return;
        }
        // Also catches up on the time it was not loaded.
        while (!trust.isEmpty() && dinosaur.level().getGameTime() >= forgetsAt) {
            lose(1.0F);
            forgetsAt += FORGETTING;
        }
        if (trust.isEmpty()) {
            dinosaur.visit().resume();
        }
    }

    /** Whoever hits it may be any player, it trusts all of them less. */
    void hurt(DamageSource source) {
        if (!trust.isEmpty() && (source.getEntity() instanceof Player || source.getEntity() instanceof DinosaurEntity attacker && attacker.isTame())) {
            lose(HIT_COST);
        }
    }

    private void lose(float meals) {
        trust.replaceAll((player, amount) -> amount - meals);
        trust.values().removeIf(amount -> amount <= 1.0F - ENOUGH);
    }

    /** Calls for its parents. */
    public void whimper() {
        if (taming != null) {
            dinosaur.play(taming.whimper());
            dinosaur.animate(DinosaurAction.WHIMPER);
        }
    }

    void save(CompoundTag tag) {
        if (trust.isEmpty()) {
            return;
        }
        ListTag players = new ListTag();
        trust.forEach((player, meals) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID(PLAYER_TAG, player);
            entry.putFloat(MEALS_TAG, meals);
            players.add(entry);
        });
        CompoundTag feeding = new CompoundTag();
        feeding.put(TRUST_TAG, players);
        feeding.putLong(READY_TAG, readyAt);
        feeding.putLong(FORGETS_TAG, forgetsAt);
        tag.put(TAG, feeding);
    }

    void load(CompoundTag tag) {
        CompoundTag feeding = tag.getCompound(TAG);
        trust.clear();
        for (Tag entry : feeding.getList(TRUST_TAG, Tag.TAG_COMPOUND)) {
            CompoundTag player = (CompoundTag) entry;
            trust.put(player.getUUID(PLAYER_TAG), player.getFloat(MEALS_TAG));
        }
        readyAt = feeding.getLong(READY_TAG);
        forgetsAt = feeding.getLong(FORGETS_TAG);
    }
}
