package net.axelwf.dinomod.entity.hitbox;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** One hitbox of a dinosaur. Never added to the level: it only gives hit tests something to find. */
public final class DinosaurPart extends Entity {
    private final DinosaurEntity dinosaur;
    private final HitRegion region;
    private final int bone;
    private final EntityDimensions standing;
    private final EntityDimensions lying;
    private final EntityDimensions free;

    /** @param bone the one it covers
     *  @param free its size in the air or under water */
    public DinosaurPart(DinosaurEntity dinosaur, HitRegion region, int bone, EntityDimensions standing, EntityDimensions lying, EntityDimensions free) {
        super(dinosaur.getType(), dinosaur.level());
        this.dinosaur = dinosaur;
        this.region = region;
        this.bone = bone;
        this.standing = standing;
        this.lying = lying;
        this.free = free;
        this.noPhysics = true;
        refreshDimensions();
    }

    public DinosaurEntity dinosaur() {
        return dinosaur;
    }

    public HitRegion region() {
        return dinosaur.sheltering().isClosed() ? HitRegion.SHELL : region;
    }

    /** Its position in the skeleton. */
    public int bone() {
        return bone;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return (dinosaur.isLyingDown() ? lying : dinosaur.isFree() ? free : standing).scale(dinosaur.getScale() * dinosaur.boneSize(bone));
    }

    /** Plates send arrows back, also those of whoever wants to put it to sleep. */
    public boolean deflects(Projectile projectile) {
        return region().isShield() && projectile instanceof AbstractArrow && dinosaur.isAlive();
    }

    @Override
    public ProjectileDeflection deflection(Projectile projectile) {
        if (!deflects(projectile)) {
            return ProjectileDeflection.NONE;
        }
        dinosaur.playDeflection();
        return ProjectileDeflection.REVERSE;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return dinosaur.strike(this, () -> dinosaur.hurt(source, amount));
    }

    @Override
    public boolean isPickable() {
        return (dinosaur.isAlive() || dinosaur.isCarcass()) && !dinosaur.hiding().covers(this) && !dinosaur.perching().isActive();
    }

    @Override
    public @Nullable ItemStack getPickResult() {
        return dinosaur.getPickResult();
    }

    /** Riders share this vehicle, so they cannot target or shoot their own mount. */
    @Override
    public Entity getRootVehicle() {
        return dinosaur.getRootVehicle();
    }

    @Override
    public boolean is(Entity entity) {
        return this == entity || dinosaur == entity;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity entity) {
        throw new UnsupportedOperationException();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
