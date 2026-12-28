package net.axelwf.dinomod.entity;

import java.util.Comparator;
import java.util.List;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.config.DinoModConfig;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.axelwf.dinomod.registry.ModTags;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.AbstractFish;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/**
 * How full its stomach is, in whole meals. Meat eaters eat seldom, but a lot at once. Plant eaters have to graze all the time.
 * Only changes while it is loaded, so nothing starves far away from everyone.
 */
public final class Food {
    private static final int TICKS_PER_SECOND = 20;
    /** Seconds from full to empty. */
    private static final float MEAT_TIME = 2.0F * 60.0F * 60.0F;
    private static final float PLANT_TIME = 60.0F * 60.0F;
    /** How much faster a newborn gets hungry. */
    private static final float NEWBORN_APPETITE = 2.0F;
    /** Below this share it looks for food, and then eats until this other one. */
    private static final float HUNGRY = 0.75F;
    private static final float FULL = 0.95F;
    /** Below this share a wild hunter goes hunting, until it is full. */
    private static final float HUNTS = 0.6F;
    /** Wild ones always find this much by themselves. */
    private static final float WILD_LEAST = 0.25F;
    /** Below this share a hunter is so hungry that nothing is too small for it. */
    private static final float RAVENOUS = 0.35F;
    /** Prey with less health than this share of the hunter's is hardly a bite. That is up to 6 for a Megalodon and 7 for a Tyrannosaurus. */
    private static final float CRUMB = 1.0F / 45.0F;
    /** Below this share it gets weaker, down to what the other two leave of its speed and damage. */
    private static final float WEAK = 0.25F;
    private static final float SPEED_LOSS = 0.3F;
    private static final float DAMAGE_LOSS = 0.5F;
    /** With an empty stomach it loses its whole health in this many bouts, one every minute. */
    private static final int STARVING_BOUTS = 60;
    private static final int STARVING_INTERVAL = 60 * TICKS_PER_SECOND;
    /** Ticks between two bites, and between two looks for food after finding none. */
    private static final int BITE_INTERVAL = 100;
    private static final int LOOK_INTERVAL = 20;
    private static final float HEALTH_PER_MEAL = 10.0F;
    private static final float HEALTH_PER_FISH = 5.0F;
    /** Whole meals that anything it has stolen is worth. */
    private static final float LEAST_VALUE = 0.5F;
    /** What a kill is worth, for each point of its health. That is 2.5 for a cow. */
    private static final float MEALS_PER_HEALTH = 0.25F;
    /** Mates this close get their part of a kill, in blocks. */
    private static final double SHARE_DISTANCE = 24.0;
    /** From how far a wild one smells a body, and from how far a tame one notices it, in blocks from the end of its own. */
    private static final double SMELL_DISTANCE = 40.0;
    private static final double TAME_SMELL_DISTANCE = 16.0;
    /** How long it leaves a body alone that it could not get to. */
    private static final int OUT_OF_REACH_TICKS = 5 * 60 * TICKS_PER_SECOND;
    /** Share of its stomach that a mouthful of grass fills. */
    private static final float MOUTHFUL = 0.01F;
    private static final ResourceLocation WEAKNESS = DinoMod.id("hunger");
    private static final String TAG = "Food";

    private final DinosaurEntity dinosaur;
    private final float base;
    private final Diet diet;
    private float amount;
    private int nextBite;
    private boolean eating;
    private boolean hunting;
    private @Nullable DinosaurEntity outOfReach;
    private int outOfReachUntil;

    /** @param base the whole meals that fill an adult of its species */
    Food(DinosaurEntity dinosaur, float base, Diet diet) {
        this.dinosaur = dinosaur;
        this.base = base;
        this.diet = diet;
        this.amount = base;
    }

    public float amount() {
        return amount;
    }

    public float max() {
        return base * dinosaur.strength() * dinosaur.levels().factor(Stat.FOOD);
    }

    /** From 0 for starving to 1. Known on every side. */
    public float share() {
        return dinosaur.foodShare();
    }

    /** Whether it looks for something to eat. */
    public boolean isHungry() {
        return share() < (eating ? FULL : HUNGRY);
    }

    /** Whether a wild one hunts for food. After that it is peaceful for about 40 minutes. */
    public boolean isHunting() {
        return hunting;
    }

    public boolean isRavenous() {
        return share() < RAVENOUS;
    }

    /** Whether this prey is not worth the trouble: really small for its own size, while it is not starving. Not one who bleeds or started it. */
    public boolean spurns(LivingEntity prey) {
        return !isRavenous() && prey.getMaxHealth() < dinosaur.might().naturalHealth() * CRUMB && prey.getHealth() >= prey.getMaxHealth() && dinosaur.getLastHurtByMob() != prey;
    }

    /** Whether it eats grass. */
    public boolean grazes() {
        return diet.grazes();
    }

    /** Whether it likes nothing better than this. */
    public boolean isFavorite(ItemStack stack) {
        return diet.value(stack) >= 1.0F;
    }

    /** Whether it would eat this item from the ground. */
    public boolean wants(ItemEntity item) {
        return item.isAlive() && !item.hasPickUpDelay() && diet.value(item.getItem()) > 0.0F;
    }

    /** Whether it would eat from this body. Nobody eats its own kind. */
    public boolean wants(DinosaurEntity body) {
        return body.isCarcass() && !body.isRemoved() && body.getType() != dinosaur.getType() && body.carcass().feeds(diet)
            && (body != outOfReach || dinosaur.tickCount >= outOfReachUntil);
    }

    /** The closest body around that it would eat from, or null. */
    public @Nullable DinosaurEntity findBody() {
        double distance = dinosaur.bodyRadius() + (dinosaur.isTame() ? TAME_SMELL_DISTANCE : SMELL_DISTANCE);
        return ((DinosaurTracker) dinosaur.level()).dinomod$dinosaurs().stream().filter(body -> wants(body) && body.closerThan(dinosaur, distance))
            .min(Comparator.comparingDouble(dinosaur::distanceToSqr)).orElse(null);
    }

    /** It cannot get to this body, so it does not want it for a while. */
    public void giveUpOn(DinosaurEntity body) {
        outOfReach = body;
        outOfReachUntil = dinosaur.tickCount + OUT_OF_REACH_TICKS;
    }

    /** What hunger leaves of its speed. */
    float vigor() {
        return 1.0F - SPEED_LOSS * weakness();
    }

    /** Whether its stomach is empty. Only known on the server. */
    public boolean isStarving() {
        return amount == 0.0F;
    }

    /** Whether hunger makes it slower and weaker. */
    public boolean isWeak() {
        return share() < WEAK;
    }

    private float weakness() {
        return 1.0F - Math.min(share() / WEAK, 1.0F);
    }

    /** Runs on the server. */
    void tick() {
        if (!dinosaur.isAlive()) {
            return;
        }
        DinoModConfig.Hunger config = DinoModConfig.get().hunger();
        float appetite = Mth.lerp(dinosaur.growth().share(), NEWBORN_APPETITE, 1.0F) * dinosaur.breeding().appetite() * config.speed();
        // A bigger stomach takes longer to get empty.
        float time = (diet.grazes() ? PLANT_TIME : MEAT_TIME) * TICKS_PER_SECOND * dinosaur.levels().factor(Stat.FOOD);
        float least = dinosaur.isTame() ? 0.0F : Math.min(amount, max() * WILD_LEAST);
        set(Math.max(amount - max() * appetite / time, least));
        if (config.starving() && isStarving() && dinosaur.isTame() && dinosaur.tickCount % STARVING_INTERVAL == 0 && dinosaur.level().getDifficulty() != Difficulty.PEACEFUL) {
            dinosaur.hurt(dinosaur.damageSources().starve(), dinosaur.getMaxHealth() / STARVING_BOUTS);
        }
        eating = eating && isHungry();
        hunting = share() < (hunting ? FULL : HUNTS);
        if (dinosaur.isTame() && --nextBite <= 0) {
            // Eating also heals. What a wild one carries is up to whoever tames it, see Taming.
            boolean needsFood = isHungry() || dinosaur.getHealth() < dinosaur.getMaxHealth();
            nextBite = needsFood && eatFromInventory() > 0.0F ? BITE_INTERVAL : LOOK_INTERVAL;
        }
    }

    /** Eats one item, the best there is, and returns its worth in whole meals. */
    float eatFromInventory() {
        Container inventory = dinosaur.inventory();
        int bestSlot = -1;
        float best = 0.0F;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            float value = diet.value(inventory.getItem(slot));
            if (value > best) {
                best = value;
                bestSlot = slot;
            }
        }
        if (bestSlot >= 0) {
            eat(inventory.removeItem(bestSlot, 1), best);
            return best;
        }
        // Whoever works lives on what it finds.
        for (ItemStack stack : dinosaur.work().bag()) {
            float value = diet.value(stack);
            if (value > 0.0F) {
                eat(stack.split(1), value);
                dinosaur.work().bag().removeIf(ItemStack::isEmpty);
                return value;
            }
        }
        return 0.0F;
    }

    /** Eats as many of these as it has room for, in one bite. */
    public void eat(ItemEntity item) {
        ItemStack left = item.getItem().copy();
        eatFrom(left);
        item.setItem(left);
    }

    /** Whether anything in there is food for it. */
    public boolean likesAnyOf(Container container) {
        return container.hasAnyMatching(stack -> diet.value(stack) > 0.0F);
    }

    /** Eats as much of the best food in there as it has room for, in one bite. */
    public void eatFrom(Container container) {
        ItemStack best = ItemStack.EMPTY;
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack stack = container.getItem(slot);
            best = diet.value(stack) > diet.value(best) ? stack : best;
        }
        if (!best.isEmpty()) {
            eatFrom(best);
            container.setChanged();
        }
    }

    private void eatFrom(ItemStack stack) {
        float value = diet.value(stack);
        ItemStack food = stack.split(Math.max(Mth.ceil((FULL * max() - amount) / value), 1));
        eat(food, food.getCount() * value);
    }

    /** Whatever it is, even if it would not look for that by itself. */
    void eat(ItemStack food) {
        eat(food, Math.max(diet.value(food), LEAST_VALUE));
    }

    /** Tears a few pieces of meat off a body. */
    public void eat(DinosaurEntity body) {
        ItemStack food = body.carcass().bite(diet, FULL * max() - amount);
        eat(food, food.getCount() * diet.value(food));
    }

    private void eat(ItemStack food, float meals) {
        dinosaur.chew(food);
        add(meals);
        eating = true;
        if (dinosaur.isTame()) {
            dinosaur.heal(meals * HEALTH_PER_MEAL);
        }
    }

    /** Fills up on what it killed, together with its pack. Monsters and golems have no meat worth eating. */
    void feastOn(LivingEntity victim) {
        if (!diet.grazes() && !(victim instanceof Enemy) && !(victim instanceof AbstractGolem)) {
            List<DinosaurEntity> mates = dinosaur.pack().mates(SHARE_DISTANCE);
            float health = victim instanceof DinosaurEntity prey ? prey.might().naturalHealth() : victim.getMaxHealth();
            float part = health * MEALS_PER_HEALTH / (mates.size() + 1);
            add(part);
            mates.forEach(mate -> mate.food().add(part));
        }
    }

    public static boolean isFish(LivingEntity prey) {
        return prey instanceof AbstractFish || prey.getType().is(ModTags.FISH);
    }

    /** Whether a wild one gulps down a fish that it has killed, so that nothing of it is left. */
    boolean swallows(LivingEntity victim) {
        if (dinosaur.isTame() || !isFish(victim)) {
            return false;
        }
        dinosaur.chew(new ItemStack(Items.COD));
        dinosaur.heal(HEALTH_PER_FISH);
        return true;
    }

    /** Swallows some grass. Once it has started it goes on until it is full. */
    public void graze() {
        graze(1);
    }

    public void graze(int mouthfuls) {
        add(max() * MOUTHFUL * mouthfuls);
        eating = true;
    }

    private void add(float meals) {
        set(amount + meals);
    }

    /** @param share of a full stomach */
    public void fill(float share) {
        set(share * max());
    }

    private void set(float amount) {
        float before = share();
        this.amount = Mth.clamp(amount, 0.0F, max());
        dinosaur.syncFood(this.amount / max());
        if (share() != before) {
            weaken();
            if (share() < before) {
                warn(before);
            }
        }
    }

    private void weaken() {
        AttributeInstance damage = dinosaur.getAttribute(Attributes.ATTACK_DAMAGE);
        if (damage == null) {
            return;
        }
        if (weakness() > 0.0F) {
            damage.addOrUpdateTransientModifier(new AttributeModifier(WEAKNESS, -DAMAGE_LOSS * weakness(), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        } else {
            damage.removeModifier(WEAKNESS);
        }
    }

    /** Tells its owner when it gets weak, and again when its stomach is empty. */
    private void warn(float before) {
        String news = share() <= 0.0F ? "starving" : before >= WEAK && share() < WEAK ? "hungry" : null;
        if (news != null && dinosaur.tickCount > 0 && dinosaur.isTame() && dinosaur.getOwner() instanceof ServerPlayer owner) {
            owner.sendSystemMessage(Component.translatable("food.dinomod." + news, dinosaur.getName()));
        }
    }

    void save(CompoundTag tag) {
        tag.putFloat(TAG, amount);
    }

    void load(CompoundTag tag) {
        // Dinosaurs from before they could get hungry have just eaten.
        set(tag.contains(TAG) ? tag.getFloat(TAG) : max());
    }
}
