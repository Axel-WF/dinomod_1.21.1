package net.axelwf.dinomod.entity;

import java.util.ArrayList;
import java.util.List;
import net.axelwf.dinomod.remains.Remains;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What a dinosaur leaves when it dies. Small ones drop it like any mob. The body of a big one stays on the ground with everything still in it:
 * players cut it off piece by piece, and hungry meat eaters come for the meat. Only the server knows what is inside.
 */
public final class Carcass {
    /** Species whose grown ones have at least this much health leave a body. */
    private static final double BIG = 80.0;
    /** The same for one that is still growing, by its own health. */
    private static final double BIG_YOUNG = 100.0;
    private static final int ROT_TICKS = 10 * 60 * 20;
    private static final int CUT_INTERVAL = 10;
    private static final int PIECES_BY_HAND = 1;
    private static final int PIECES_WITH_BLADE = 2;
    /** Pieces of meat a dinosaur tears off at once. */
    private static final int PIECES_PER_BITE = 4;
    /** How fast a piece flies towards whoever cut it off, in blocks per tick. */
    private static final double TOSS = 0.2;
    private static final int CLOUDS = 60;
    private static final String TAG = "Carcass";
    private static final String LOOT_TAG = "Loot";
    private static final String AGE_TAG = "Age";

    private final DinosaurEntity dinosaur;
    private final List<ItemStack> loot = new ArrayList<>();
    private boolean filling;
    private int age;
    private int nextCut;

    Carcass(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    /** Goes by its species, so that males and females do the same, whatever their points or the config add. */
    boolean isBig() {
        double health = dinosaur.getAttributeBaseValue(Attributes.MAX_HEALTH);
        return dinosaur.growth().isAdult() ? health >= BIG : health * dinosaur.growth().strength() >= BIG_YOUNG;
    }

    /** Whether there is anything left in it. */
    boolean isFilled() {
        return !loot.isEmpty();
    }

    /**
     * Collects what it would drop. The younger it is the less that is.
     *
     * @param drop drops its loot
     * @param source what killed it. Commands and the void leave no body
     */
    void fill(Runnable drop, DamageSource source) {
        filling = true;
        drop.run();
        filling = false;
        float grown = dinosaur.growth().share();
        if (grown < 1.0F) {
            loot.forEach(stack -> stack.setCount((int) (stack.getCount() * grown + dinosaur.getRandom().nextFloat())));
            loot.removeIf(ItemStack::isEmpty);
        }
        if (!isBig() || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            loot.forEach(dinosaur::spawnAtLocation);
            loot.clear();
        }
    }

    /** Keeps an item that is about to drop. Returns false if it may. */
    boolean keep(ItemStack stack) {
        if (filling && !stack.isEmpty()) {
            loot.add(stack);
        }
        return filling;
    }

    /** Runs on the server while the body lies there. */
    void tick() {
        if (++age >= ROT_TICKS || !isFilled()) {
            vanish();
        }
    }

    /** Players cut something off. Everything else leaves it alone. */
    boolean hurt(DamageSource source) {
        if (!(dinosaur.level() instanceof ServerLevel level)) {
            return false;
        }
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            vanish();
            return true;
        }
        if (!(source.getDirectEntity() instanceof Player player) || age < nextCut) {
            return false;
        }
        nextCut = age + CUT_INTERVAL;
        ItemStack tool = player.getMainHandItem();
        int pieces = tool.is(ItemTags.SWORDS) || tool.is(ItemTags.AXES) ? PIECES_WITH_BLADE : PIECES_BY_HAND;
        Vec3 eyes = player.getEyePosition();
        Vec3 cut = dinosaur.closestPoint(eyes);
        Vec3 toss = eyes.subtract(cut).normalize().scale(TOSS);
        for (int i = 0; i < pieces && isFilled(); i++) {
            ItemStack piece = takeAny();
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, piece), cut.x, cut.y, cut.z, 12, 0.2, 0.2, 0.2, 0.08);
            ItemEntity item = new ItemEntity(level, cut.x, cut.y, cut.z, piece, toss.x, toss.y + TOSS, toss.z);
            item.setDefaultPickUpDelay();
            level.addFreshEntity(item);
        }
        level.playSound(null, cut.x, cut.y, cut.z, SoundEvents.SLIME_BLOCK_BREAK, SoundSource.PLAYERS, 1.0F, 0.8F + dinosaur.getRandom().nextFloat() * 0.2F);
        return true;
    }

    /** One item. The more there are of a kind, the more likely it is one of those. */
    private ItemStack takeAny() {
        int number = dinosaur.getRandom().nextInt(loot.stream().mapToInt(ItemStack::getCount).sum());
        int slot = 0;
        while (number >= loot.get(slot).getCount()) {
            number -= loot.get(slot++).getCount();
        }
        return take(slot, 1);
    }

    private ItemStack take(int slot, int count) {
        ItemStack taken = loot.get(slot).split(count);
        if (loot.get(slot).isEmpty()) {
            loot.remove(slot);
        }
        return taken;
    }

    /** Whether somebody with this diet finds something in it. */
    boolean feeds(Diet diet) {
        return loot.stream().anyMatch(stack -> diet.value(stack) > 0.0F);
    }

    /** Tears off some of what somebody with this diet likes best. Only if it {@link #feeds} them. */
    ItemStack bite(Diet diet, float meals) {
        int best = 0;
        for (int slot = 1; slot < loot.size(); slot++) {
            if (diet.value(loot.get(slot)) > diet.value(loot.get(best))) {
                best = slot;
            }
        }
        return take(best, Math.clamp((int) Math.ceil(meals / diet.value(loot.get(best))), 1, PIECES_PER_BITE));
    }

    private void vanish() {
        if (dinosaur.level() instanceof ServerLevel level) {
            AABB body = dinosaur.partBounds();
            Vec3 center = body.getCenter();
            level.sendParticles(ParticleTypes.POOF, center.x, center.y, center.z, CLOUDS, body.getXsize() / 4.0, body.getYsize() / 4.0, body.getZsize() / 4.0, 0.02);
        }
        Remains.leave(dinosaur);
        dinosaur.discard();
    }

    void save(CompoundTag tag) {
        if (!dinosaur.isCarcass()) {
            return;
        }
        ListTag items = new ListTag();
        loot.forEach(stack -> items.add(stack.save(dinosaur.registryAccess())));
        CompoundTag carcass = new CompoundTag();
        carcass.put(LOOT_TAG, items);
        carcass.putInt(AGE_TAG, age);
        tag.put(TAG, carcass);
    }

    void load(CompoundTag tag) {
        if (!tag.contains(TAG)) {
            return;
        }
        CompoundTag carcass = tag.getCompound(TAG);
        loot.clear();
        carcass.getList(LOOT_TAG, Tag.TAG_COMPOUND).forEach(item -> ItemStack.parse(dinosaur.registryAccess(), item).ifPresent(loot::add));
        age = carcass.getInt(AGE_TAG);
        nextCut = age;
        dinosaur.becomeCarcass();
    }
}
