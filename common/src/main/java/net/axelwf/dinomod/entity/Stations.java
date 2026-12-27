package net.axelwf.dinomod.entity;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.axelwf.dinomod.mixin.PlayerAccessor;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * What a saddle has on board for those who sit on it: a chest, a crafting table, a furnace that goes on burning on the way, and a bed. Each is
 * a box on the saddle that they look at. Free seats work the same way, so they can change places. All of it goes with the saddle.
 */
public final class Stations {
    private static final int CHEST_SIZE = 54;
    /** How far away one of them may be, in pixels at scale 1. */
    private static final float REACH = 6.0F * 16.0F;
    /** The box of a free seat, and how far above the seat its middle is. */
    private static final Vector3f SEAT_SIZE = new Vector3f(14.0F, 14.0F, 12.0F);
    private static final float SEAT_MIDDLE = 3.0F;
    /** Nobody lies down while it still moves, in blocks per tick. */
    private static final double STANDING_SPEED = 0.02;
    /** Monsters this close keep people awake, like in vanilla. */
    private static final double DANGER = 8.0;
    private static final double DANGER_HEIGHT = 5.0;
    private static final int SMOKE_CHANCE = 3;
    /** Share of the way that the lid of the chest moves per tick, and how loud it is. The same as for a real one. */
    private static final float LID_SPEED = 0.1F;
    private static final float LID_LOUDNESS = 0.5F;
    private static final int CRACKLE_CHANCE = 30;
    private static final String TAG = "Stations";
    private static final String CHEST_TAG = "Chest";
    private static final String FURNACE_TAG = "Furnace";

    private final DinosaurEntity dinosaur;
    private final List<Station> stations;
    /** Only on the server, and only if there is one. */
    private final @Nullable SimpleContainer chest;
    private @Nullable PortableFurnace furnace;
    /** Who looks into the chest right now. On the server only. */
    private final Set<Player> visitors = new HashSet<>();
    /** How far its lid is open, from 0 to 1. On clients only. */
    private float lid;
    private float lidO;

    Stations(DinosaurEntity dinosaur, List<Station> stations) {
        this.dinosaur = dinosaur;
        this.stations = stations;
        boolean server = !dinosaur.level().isClientSide;
        this.chest = server && has(Station.Kind.CHEST) ? new SimpleContainer(CHEST_SIZE) {
            @Override
            public boolean stillValid(Player player) {
                return mayUse(player);
            }

            @Override
            public void startOpen(Player player) {
                if (!player.isSpectator() && visitors.add(player) && visitors.size() == 1) {
                    moveLid(true);
                }
            }

            @Override
            public void stopOpen(Player player) {
                if (visitors.remove(player) && visitors.isEmpty()) {
                    moveLid(false);
                }
            }
        } : null;
        this.furnace = newFurnace();
    }

    private @Nullable PortableFurnace newFurnace() {
        return !dinosaur.level().isClientSide && has(Station.Kind.FURNACE) ? new PortableFurnace(dinosaur.level(), this::mayUse) : null;
    }

    private void moveLid(boolean open) {
        dinosaur.setChestOpen(open);
        dinosaur.playSound(open ? SoundEvents.CHEST_OPEN : SoundEvents.CHEST_CLOSE, LID_LOUDNESS, 1.0F);
    }

    /** How far the lid of its chest is open, from 0 to 1, for {@link DinosaurEntity#saddleLid}. It slows down at the end like a real one. */
    public float lid(float partialTick) {
        float shut = 1.0F - Mth.lerp(partialTick, lidO, lid);
        return 1.0F - shut * shut * shut;
    }

    private boolean has(Station.Kind kind) {
        return find(kind) != null;
    }

    private @Nullable Station find(Station.Kind kind) {
        for (Station station : stations) {
            if (station.kind() == kind) {
                return station;
            }
        }
        return null;
    }

    /** Whether there is anything on its saddle, and it wears that. */
    public boolean areThere() {
        return !stations.isEmpty() && dinosaur.isSaddled() && dinosaur.isAlive() && !dinosaur.isKnockedOut();
    }

    /** Whoever is up there may use everything. */
    private boolean mayUse(Player player) {
        return areThere() && player.isAlive() && player.getVehicle() == dinosaur && !dinosaur.grasping().holds(player);
    }

    // ---- looking at them

    /** What this passenger looks at: the position of a station in the list, or that of a free seat after all of those, or -1. */
    public int aimedAt(Player player, Vec3 look) {
        if (!mayUse(player) || player.isSleeping()) {
            return -1;
        }
        Vector3f eye = dinosaur.toSaddle(player.getEyePosition());
        Vector3f way = dinosaur.toSaddle(player.getEyePosition().add(look)).sub(eye).normalize();
        int best = -1;
        // In a row, one behind the other, the one whose middle he looks at counts, and not the first one.
        float straightest = -1.0F;
        for (int i = 0; i < stations.size() + dinosaur.riding().mount().seats().size(); i++) {
            boolean seat = i >= stations.size();
            if (seat && !dinosaur.riding().canMove(player, i - stations.size())) {
                continue;
            }
            Vector3f middle = seat ? dinosaur.seatOnSaddle(i - stations.size()).add(0.0F, SEAT_MIDDLE, 0.0F) : stations.get(i).middle();
            float straight = way.dot(new Vector3f(middle).sub(eye).normalize());
            if (straight > straightest && distance(eye, way, middle, seat ? SEAT_SIZE : stations.get(i).size()) < REACH) {
                straightest = straight;
                best = i;
            }
        }
        return best;
    }

    /** What to call that. */
    public Component label(int index) {
        return index < stations.size() ? stations.get(index).label() : Component.translatable("station.dinomod.seat");
    }

    /** How far along the way a ray enters a box, or infinity if it does not. From inside of one it sees nothing of it. */
    private static float distance(Vector3f eye, Vector3f way, Vector3f middle, Vector3f size) {
        float near = Float.NEGATIVE_INFINITY;
        float far = Float.POSITIVE_INFINITY;
        for (int axis = 0; axis < 3; axis++) {
            float from = (middle.get(axis) - size.get(axis) / 2.0F - eye.get(axis)) / way.get(axis);
            float to = (middle.get(axis) + size.get(axis) / 2.0F - eye.get(axis)) / way.get(axis);
            near = Math.max(near, Math.min(from, to));
            far = Math.min(far, Math.max(from, to));
        }
        return near > 0.0F && near <= far ? near : Float.POSITIVE_INFINITY;
    }

    // ---- using them, on the server

    /** @param index like in {@link #aimedAt} */
    public void use(ServerPlayer player, int index) {
        if (index < 0 || !mayUse(player) || player.isSleeping()) {
            return;
        }
        if (index >= stations.size()) {
            dinosaur.riding().move(player, index - stations.size());
            return;
        }
        Station station = stations.get(index);
        switch (station.kind()) {
            case CHEST -> open(player, new SimpleMenuProvider((id, inventory, user) -> ChestMenu.sixRows(id, inventory, chest), station.label()));
            case CRAFTING -> open(player, new SimpleMenuProvider((id, inventory, user) -> new Workbench(id, inventory), station.label()));
            case FURNACE -> open(player, new SimpleMenuProvider((id, inventory, user) -> furnace.createMenu(id, inventory, user), station.label()));
            case BED -> sleep(player);
        }
    }

    private static void open(ServerPlayer player, MenuProvider menu) {
        player.openMenu(menu);
    }

    /** Nobody would find a crafting table where it is. */
    private final class Workbench extends CraftingMenu {
        private Workbench(int id, Inventory inventory) {
            super(id, inventory, ContainerLevelAccess.create(dinosaur.level(), dinosaur.blockPosition()));
        }

        @Override
        public boolean stillValid(Player player) {
            return mayUse(player);
        }
    }

    // ---- the bed

    /** With the rules of a real one, but nobody wakes up here after dying. */
    private void sleep(ServerPlayer player) {
        Component problem = problem(player);
        if (problem != null) {
            player.displayClientMessage(problem, true);
            return;
        }
        player.awardStat(Stats.SLEEP_IN_BED);
        player.resetStat(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
        CriteriaTriggers.SLEPT_IN_BED.trigger(player);
        player.setPose(Pose.SLEEPING);
        player.setSleepingPos(BlockPos.containing(bed()));
        ((PlayerAccessor) player).dinomod$setSleepCounter(0);
        dinosaur.halt();
        ((ServerLevel) dinosaur.level()).updateSleepingPlayerList();
    }

    private @Nullable Component problem(ServerPlayer player) {
        if (!dinosaur.level().dimensionType().natural()) {
            return Player.BedSleepingProblem.NOT_POSSIBLE_HERE.getMessage();
        }
        if (isAnyoneAsleep()) {
            return Component.translatable("block.minecraft.bed.occupied");
        }
        if (dinosaur.moved().horizontalDistance() > STANDING_SPEED || dinosaur.getTarget() != null || dinosaur.action().isAttack()) {
            return Component.translatable("station.dinomod.bed.moving", dinosaur.getName());
        }
        if (dinosaur.level().isDay()) {
            return Player.BedSleepingProblem.NOT_POSSIBLE_NOW.getMessage();
        }
        AABB around = AABB.ofSize(bed(), 2.0 * DANGER, 2.0 * DANGER_HEIGHT, 2.0 * DANGER);
        boolean danger = !player.isCreative() && !dinosaur.level().getEntitiesOfClass(Monster.class, around, monster -> monster.isPreventingPlayerRest(player)).isEmpty();
        return danger ? Player.BedSleepingProblem.NOT_SAFE.getMessage() : null;
    }

    /** Where the feet of somebody in the bed are. */
    public Vec3 bed() {
        Station bed = find(Station.Kind.BED);
        return bed == null ? dinosaur.position() : dinosaur.pointOnSaddle(bed.spot());
    }

    /** Whether this one lies in it. Vanilla looks for a block there. */
    public boolean isInBed(Entity passenger) {
        return passenger instanceof LivingEntity sleeper && sleeper.isSleeping() && passenger.getVehicle() == dinosaur && areThere();
    }

    /** Then it stands still. */
    public boolean isAnyoneAsleep() {
        return has(Station.Kind.BED) && dinosaur.getPassengers().stream().anyMatch(this::isInBed);
    }

    /** Nobody sleeps through a fight. */
    void wakeAll() {
        if (has(Station.Kind.BED)) {
            dinosaur.getPassengers().forEach(this::wake);
        }
    }

    void wake(Entity passenger) {
        if (passenger instanceof ServerPlayer player && player.isSleeping()) {
            player.stopSleepInBed(true, true);
        }
    }

    /** Whether its furnace burns. Known on every side. */
    public boolean isBurning() {
        return dinosaur.isSmelting();
    }

    // ----

    /** Runs on every side. */
    void tick() {
        lidO = lid;
        lid = Mth.approach(lid, dinosaur.isChestOpen() ? 1.0F : 0.0F, LID_SPEED);
        if (furnace != null) {
            furnace.tick();
            dinosaur.setSmelting(furnace.isBurning());
        } else if (dinosaur.isSmelting() && dinosaur.level().isClientSide) {
            smoke();
        }
    }

    private void smoke() {
        Station station = find(Station.Kind.FURNACE);
        if (station == null || !areThere()) {
            return;
        }
        if (dinosaur.getRandom().nextInt(SMOKE_CHANCE) == 0) {
            Vec3 chimney = dinosaur.pointOnSaddle(station.spot());
            dinosaur.level().addParticle(ParticleTypes.SMOKE, chimney.x, chimney.y, chimney.z, 0.0, 0.03, 0.0);
        }
        if (dinosaur.getRandom().nextInt(CRACKLE_CHANCE) == 0) {
            // In front of its opening, which is on the side of the aisle.
            Vec3 fire = dinosaur.pointOnSaddle(new Vector3f(station.middle()).sub(Math.signum(station.middle().x) * (station.size().x / 2.0F + 1.0F), 3.0F, 0.0F));
            dinosaur.level().addParticle(ParticleTypes.FLAME, fire.x, fire.y, fire.z, 0.0, 0.0, 0.0);
            dinosaur.level().playLocalSound(fire.x, fire.y, fire.z, SoundEvents.FURNACE_FIRE_CRACKLE, dinosaur.getSoundSource(), 1.0F, 1.0F, false);
        }
    }

    /** Everything in the chest and in the furnace falls down, also the experience in there. */
    void drop() {
        if (chest != null) {
            chest.removeAllItems().forEach(dinosaur::spawnAtLocation);
        }
        if (furnace != null) {
            for (int slot = 0; slot < furnace.getContainerSize(); slot++) {
                dinosaur.spawnAtLocation(furnace.removeItemNoUpdate(slot));
            }
            furnace.getRecipesToAwardAndPopExperience((ServerLevel) dinosaur.level(), dinosaur.position());
            // With the fuel that is still burning.
            furnace = newFurnace();
        }
    }

    void save(CompoundTag tag) {
        CompoundTag stations = new CompoundTag();
        if (chest != null && !chest.isEmpty()) {
            stations.put(CHEST_TAG, ContainerHelper.saveAllItems(new CompoundTag(), chest.getItems(), dinosaur.registryAccess()));
        }
        if (furnace != null && (furnace.isBurning() || !furnace.isEmpty())) {
            stations.put(FURNACE_TAG, furnace.saveCustomOnly(dinosaur.registryAccess()));
        }
        if (!stations.isEmpty()) {
            tag.put(TAG, stations);
        }
    }

    void load(CompoundTag tag) {
        CompoundTag stations = tag.getCompound(TAG);
        if (chest != null) {
            chest.clearContent();
            ContainerHelper.loadAllItems(stations.getCompound(CHEST_TAG), chest.getItems(), dinosaur.registryAccess());
        }
        if (furnace != null) {
            // The same one, because somebody may have it open while a command changes its data.
            furnace.loadCustomOnly(stations.getCompound(FURNACE_TAG), dinosaur.registryAccess());
        }
    }
}
