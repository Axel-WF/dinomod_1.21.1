package net.axelwf.dinomod.egg;

import java.util.UUID;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.registry.ModBlocks;
import net.axelwf.dinomod.registry.ModComponents;
import net.axelwf.dinomod.registry.ModGameRules;
import net.axelwf.dinomod.registry.ModTags;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** An egg that somebody looks after. Measures once per second what it is like around it, until it hatches or dies. */
public final class EggBlockEntity extends BlockEntity {
    private static final int INTERVAL = 20;
    private static final float MINUTES = INTERVAL / 1200.0F;
    /** What a biome is worth: at temperature 0, and for every point more. Plains have 0.8 and deserts 2. */
    private static final float FREEZING_BIOME = 10.0F;
    private static final float BIOME_WARMTH = 12.5F;
    private static final float NIGHT = -8.0F;
    private static final float RAIN = -4.0F;
    private static final float STRAW = 5.0F;
    /** For every block closer than out of reach, and the other way around for ice and water. */
    private static final float FIRE = 5.0F;
    private static final int REACH = 3;
    /** Only the closest ones count, or a lake of lava would cook it from far away. */
    private static final int FIRES = 2;
    /** From so many minutes before there are too many algae on it a hand notices them. */
    private static final float GREEN_MINUTES = 4.0F;
    private static final int STRAW_TICKS = 10 * 60 * 20;
    private static final int NIGHTFALL = 13000;
    private static final int DAYBREAK = 23000;
    /** Degrees and percent outside of the range at which its signs are as strong as they get. */
    private static final float WORST_CHILL = 8.0F;
    private static final float WORST_THIRST = 25.0F;
    /** The signs get stronger in this many steps, so players only hear about it now and then. */
    private static final int SIGN_STEPS = 8;
    /** Puffs per tick from the hottest eggs. */
    private static final float MOST_STEAM = 0.3F;
    /** From this share of its time on it moves. */
    private static final float RESTLESS = 0.95F;
    private static final String EGG_TAG = "Egg";
    private static final String CARE_TAG = "Care";
    private static final String STRAW_TAG = "Straw";
    private static final String KEEPER_TAG = "Keeper";

    private @Nullable DinosaurEgg egg;
    private EggCare care = EggCare.fresh(EggTraits.UNKNOWN);
    private int straw;
    private @Nullable UUID keeper;
    /** What players last heard about. */
    private int shown = -1;

    public EggBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.EGG_ENTITY.get(), pos, state);
    }

    /** Null for a moment while it is placed, or for good if a command placed it. */
    public @Nullable DinosaurEgg egg() {
        return egg;
    }

    private EggTraits traits() {
        return egg == null ? EggTraits.UNKNOWN : egg.traits();
    }

    /** A fresh one, from a dinosaur of this keeper. */
    void lay(DinosaurEgg egg, @Nullable UUID keeper) {
        this.egg = egg;
        this.care = EggCare.fresh(egg.traits());
        this.keeper = keeper;
        show();
    }

    /** Whoever placed it last gets the baby. */
    void setKeeper(Player player) {
        keeper = player.getUUID();
        setChanged();
    }

    public boolean hasStraw() {
        return straw > 0;
    }

    void cover() {
        straw = STRAW_TICKS;
        show();
    }

    void water() {
        care = care.watered();
        show();
    }

    void brush() {
        care = care.brushed(traits());
        show();
    }

    /** How far it is, from 0 to 1. */
    public float progress() {
        return Mth.clamp(care.age() / traits().hatchMinutes(), 0.0F, 1.0F);
    }

    /** Until it hatches if it is well, rounded up. Runs on the server. */
    public int minutesLeft() {
        return Mth.ceil((traits().hatchMinutes() - care.age()) * 100.0F / Math.max(level.getGameRules().getInt(ModGameRules.HATCHING_SPEED), 1));
    }

    /** Whether it has to lie in water. */
    public boolean isAquatic() {
        return traits().isAquatic();
    }

    /** Runs on the server. */
    void tick() {
        if (egg == null || !(level instanceof ServerLevel world)) {
            return;
        }
        if (straw > 0 && --straw == 0) {
            show();
        }
        // Not all of them in the same tick.
        if ((world.getGameTime() + worldPosition.hashCode()) % INTERVAL != 0) {
            return;
        }
        care = care.after(MINUTES, surroundings(world), traits(), world.getGameRules().getInt(ModGameRules.HATCHING_SPEED) / 100.0F);
        setChanged();
        if (care.isDead()) {
            die(world);
        } else if (care.isDone(traits())) {
            hatch(world);
        } else if (signs() != shown) {
            show();
        } else if (isRestless() && world.random.nextInt(5) == 0) {
            world.playSound(null, worldPosition, SoundEvents.TURTLE_EGG_CRACK, SoundSource.BLOCKS, 0.7F, 0.8F + world.random.nextFloat() * 0.2F);
        }
    }

    private EggCare.Surroundings surroundings(ServerLevel world) {
        float air = FREEZING_BIOME + BIOME_WARMTH * world.getBiome(worldPosition).value().getBaseTemperature();
        boolean aquatic = isAquatic();
        boolean raining = !aquatic && world.isRainingAt(worldPosition.above());
        float fire = 0.0F;
        float cooling = 0.0F;
        int fires = 0;
        // From the inside out, so the closest ones come first.
        for (int distance = 1; distance <= REACH; distance++) {
            float strength = FIRE * (REACH + 1 - distance);
            for (BlockPos pos : BlockPos.betweenClosed(worldPosition.offset(-distance, -distance, -distance), worldPosition.offset(distance, distance, distance))) {
                if (Math.max(Math.max(Math.abs(pos.getX() - worldPosition.getX()), Math.abs(pos.getZ() - worldPosition.getZ())), Math.abs(pos.getY() - worldPosition.getY())) != distance) {
                    continue;
                }
                BlockState state = world.getBlockState(pos);
                if (state.isAir()) {
                    continue;
                }
                if (fires < FIRES && state.is(ModTags.WARMS_EGGS) && state.getOptionalValue(BlockStateProperties.LIT).orElse(true)) {
                    fire += strength;
                    fires++;
                } else if (cooling == 0.0F && state.is(ModTags.COOLS_EGGS) && !(aquatic && state.is(Blocks.WATER))) {
                    cooling = strength / REACH;
                }
            }
        }
        float warmth = air + fire - cooling + (isNight(world) ? NIGHT : 0.0F) + (raining ? RAIN : 0.0F) + (hasStraw() ? STRAW : 0.0F);
        return new EggCare.Surroundings(warmth, fire, aquatic ? getBlockState().getFluidState().is(FluidTags.WATER) : raining);
    }

    private static boolean isNight(Level level) {
        long time = level.getDayTime() % Level.TICKS_PER_DAY;
        return !level.dimensionType().hasFixedTime() && time >= NIGHTFALL && time < DAYBREAK;
    }

    private void die(ServerLevel world) {
        Component reason = Component.translatable("egg.dinomod.died." + (care.suffersFromWarmth(traits()) ? care.chill() > 0.0F ? "cold" : "hot" : care.thirst(traits()) > 0.0F ? "dry" : isAquatic() ? "overgrown" : "wet"), egg.name());
        breakShell(world);
        world.playSound(null, worldPosition, SoundEvents.TURTLE_EGG_BREAK, SoundSource.BLOCKS, 1.0F, 0.6F);
        world.removeBlock(worldPosition, false);
        tellKeeper(world, reason);
    }

    private void hatch(ServerLevel world) {
        breakShell(world);
        world.playSound(null, worldPosition, SoundEvents.TURTLE_EGG_HATCH, SoundSource.BLOCKS, 1.0F, 0.8F);
        world.removeBlock(worldPosition, false);
        DinosaurEntity baby = egg.hatch(world, Vec3.atBottomCenterOf(worldPosition), world.random.nextFloat() < care.femaleChance(egg.females(), egg.warmFemales()), care.quality());
        if (baby != null && keeper != null) {
            baby.taming().finish(keeper);
        }
    }

    private void breakShell(ServerLevel world) {
        float size = traits().size().width() / 16.0F;
        world.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, getBlockState()), worldPosition.getX() + 0.5, worldPosition.getY() + size / 2.0, worldPosition.getZ() + 0.5,
            40, size / 3.0, size / 3.0, size / 3.0, 0.1);
    }

    private void tellKeeper(ServerLevel world, Component message) {
        Player player = keeper == null ? null : world.getServer().getPlayerList().getPlayer(keeper);
        if (player != null) {
            player.sendSystemMessage(message);
        }
    }

    // ---- what players notice

    /** From 0 to 1. */
    public float frost() {
        return sign(care.chill() / WORST_CHILL);
    }

    public float heat() {
        return sign(-care.chill() / WORST_CHILL);
    }

    public float cracks() {
        return sign(care.thirst(traits()) / WORST_THIRST);
    }

    public float moss() {
        return sign(-care.thirst(traits()) / WORST_THIRST);
    }

    /** Even a little shows, but in steps. */
    private static float sign(float strength) {
        return Mth.clamp((float) Mth.ceil(strength * SIGN_STEPS) / SIGN_STEPS, 0.0F, 1.0F);
    }

    /** Whether it is about to hatch. */
    public boolean isRestless() {
        return care.age() >= traits().hatchMinutes() * RESTLESS;
    }

    /** All of that in one number, to see when it changes. */
    private int signs() {
        return Math.round(frost() * SIGN_STEPS) | Math.round(heat() * SIGN_STEPS) << 4 | Math.round(cracks() * SIGN_STEPS) << 8 | Math.round(moss() * SIGN_STEPS) << 12
            | (isRestless() ? 1 << 16 : 0);
    }

    private void show() {
        shown = signs();
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** Rises from an egg that is too hot. Runs on clients. */
    void steam() {
        if (level != null && level.random.nextFloat() < heat() * MOST_STEAM) {
            float size = traits().size().width() / 16.0F;
            level.addParticle(getBlockState().getFluidState().isEmpty() ? ParticleTypes.CLOUD : ParticleTypes.BUBBLE_COLUMN_UP, worldPosition.getX() + 0.5 + (level.random.nextFloat() - 0.5F) * size, worldPosition.getY() + traits().size().height() / 16.0,
                worldPosition.getZ() + 0.5 + (level.random.nextFloat() - 0.5F) * size, 0.0, 0.03, 0.0);
        }
    }

    /** What a hand can tell, and where this spot leads. Warmth changes so slowly that a bad one seems fine at first. */
    Component feel(ServerLevel world) {
        float chill = care.chill();
        EggCare.Surroundings around = surroundings(world);
        float later = EggCare.chill(around.warmth());
        return Component.translatable("egg.dinomod.feels." + (Math.signum(chill) == Math.signum(later) ? "stays" : "gets"),
            warmthWord(chill), moistureWord(around), warmthWord(later));
    }

    /** Warns before it is too late, because it always changes. */
    private Component moistureWord(EggCare.Surroundings around) {
        float thirst = care.thirst(traits());
        if (isAquatic()) {
            if (thirst == 0.0F && !around.wet()) {
                return Component.translatable("egg.dinomod.feels.drying").withStyle(ChatFormatting.YELLOW);
            }
            if (thirst == 0.0F && care.minutesToBrush(traits()) < GREEN_MINUTES) {
                return Component.translatable("egg.dinomod.feels.green").withStyle(ChatFormatting.YELLOW);
            }
            return word(thirst, "dry", "overgrown", "clean");
        }
        if (thirst == 0.0F && around.wet()) {
            return Component.translatable("egg.dinomod.feels.wetter").withStyle(ChatFormatting.YELLOW);
        }
        if (thirst == 0.0F && care.minutesToWater(around, traits()) == 0.0F) {
            return Component.translatable("egg.dinomod.feels.drier").withStyle(ChatFormatting.YELLOW);
        }
        return word(thirst, "dry", "wet", "moist");
    }

    private Component waterHint(EggCare.Surroundings around) {
        if (isAquatic()) {
            if (!around.wet()) {
                return Component.translatable("egg.dinomod.measure.sink").withStyle(ChatFormatting.YELLOW);
            }
            int left = Mth.floor(care.minutesToBrush(traits()));
            return left == 0 ? Component.translatable("egg.dinomod.measure.brush_now").withStyle(ChatFormatting.YELLOW) : Component.translatable("egg.dinomod.measure.brush", left);
        }
        if (around.wet()) {
            return Component.translatable("egg.dinomod.measure.rain").withStyle(ChatFormatting.YELLOW);
        }
        int minutes = Mth.ceil(care.minutesToWater(around, traits()));
        return minutes == 0 ? Component.translatable("egg.dinomod.measure.water_now").withStyle(ChatFormatting.YELLOW) : Component.translatable("egg.dinomod.measure.water", minutes);
    }

    private static MutableComponent warmthWord(float chill) {
        return word(chill, "cold", "hot", "warm");
    }

    private static MutableComponent word(float outside, String under, String over, String right) {
        return Component.translatable("egg.dinomod.feels." + (outside > 0.0F ? under : outside < 0.0F ? over : right)).withStyle(color(outside));
    }

    private static ChatFormatting color(float outside) {
        return outside == 0.0F ? ChatFormatting.GREEN : ChatFormatting.RED;
    }

    /** What a thermometer can tell. */
    Component measure(ServerLevel world) {
        EggTraits traits = traits();
        int now = Math.round(care.warmth());
        EggCare.Surroundings around = surroundings(world);
        float later = around.warmth();
        MutableComponent warmth = degrees(now, care.chill());
        if (Math.round(later) != now) {
            warmth = Component.translatable("egg.dinomod.measure.change", warmth, degrees(Math.round(later), EggCare.chill(later)));
        }
        return Component.translatable("egg.dinomod.measure",
            Component.translatable("egg.dinomod.measure.warmth", warmth, Math.round(EggTraits.COLDEST), Math.round(EggTraits.HOTTEST)).withStyle(color(care.chill())),
            (traits.isAquatic() ? Component.translatable("egg.dinomod.measure.algae", Math.round(care.algae(traits)))
                : Component.translatable("egg.dinomod.measure.moisture", Math.round(care.moisture()), Math.round(traits.driest()), Math.round(traits.wettest()))).withStyle(color(care.thirst(traits))),
            waterHint(around), Mth.ceil(care.health()), Mth.ceil(traits.hatchMinutes() - care.age()));
    }

    private static MutableComponent degrees(int degrees, float chill) {
        return Component.translatable("egg.dinomod.measure.degrees", degrees).withStyle(color(chill));
    }

    // ---- saving

    ItemStack toStack() {
        ItemStack stack = egg == null ? ItemStack.EMPTY : egg.toStack();
        if (!stack.isEmpty() && care.age() > 0.0F) {
            stack.set(ModComponents.EGG_CARE.get(), care);
        }
        return stack;
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput components) {
        super.applyImplicitComponents(components);
        egg = components.get(ModComponents.EGG.get());
        care = components.getOrDefault(ModComponents.EGG_CARE.get(), EggCare.fresh(traits()));
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(ModComponents.EGG.get(), egg);
        components.set(ModComponents.EGG_CARE.get(), care);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        RegistryOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        if (egg != null) {
            tag.put(EGG_TAG, DinosaurEgg.CODEC.encodeStart(ops, egg).getOrThrow());
        }
        tag.put(CARE_TAG, EggCare.CODEC.encodeStart(ops, care).getOrThrow());
        tag.putInt(STRAW_TAG, straw);
        if (keeper != null) {
            tag.putUUID(KEEPER_TAG, keeper);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        RegistryOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        egg = DinosaurEgg.CODEC.parse(ops, tag.get(EGG_TAG)).result().orElse(null);
        care = EggCare.CODEC.parse(ops, tag.get(CARE_TAG)).result().orElseGet(() -> EggCare.fresh(traits()));
        straw = tag.getInt(STRAW_TAG);
        keeper = tag.hasUUID(KEEPER_TAG) ? tag.getUUID(KEEPER_TAG) : null;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = saveCustomOnly(registries);
        // Nobody sees its line, and that is the biggest part of it.
        tag.getCompound(EGG_TAG).remove("origin");
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
