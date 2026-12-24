package net.axelwf.dinomod.entity;

import dev.architectury.extensions.network.EntitySpawnExtension;
import dev.architectury.networking.NetworkManager;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.axelwf.dinomod.registry.ModEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a giant tree looks like while it tips over. Only something to look at: the server takes the real blocks away behind it, and puts
 * them on the ground later. It stands on the edge that the tree turns around.
 */
public class FallingTreeEntity extends Entity implements EntitySpawnExtension {
    /** How long it creaks before it moves, in ticks. Until then it looks exactly like the real one. */
    public static final int CREAK = 50;
    /** The higher this is, the slower it starts and the faster it lands. */
    private static final double GATHERING = 3.5;

    /** By their places in the world while it still stood. */
    private final Long2ObjectMap<BlockState> blocks = new Long2ObjectOpenHashMap<>();
    private Direction direction = Direction.NORTH;
    private int duration = 1;
    /** How far it turns, in degrees. More than 90 if the ground goes down. */
    private float angle;
    /** How much lower than the cut the ground is. */
    private float drop;
    /** How far it slides away from its stump. */
    private float slide;

    public FallingTreeEntity(EntityType<? extends FallingTreeEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
    }

    public FallingTreeEntity(Level level, Long2ObjectMap<BlockState> blocks, Direction direction, int duration, float angle, float drop, float slide) {
        this(ModEntityTypes.FALLING_TREE.get(), level);
        this.blocks.putAll(blocks);
        this.direction = direction;
        this.duration = duration;
        this.angle = angle;
        this.drop = drop;
        this.slide = slide;
    }

    public Long2ObjectMap<BlockState> blocks() {
        return blocks;
    }

    public Direction direction() {
        return direction;
    }

    public boolean hasLanded() {
        return tickCount >= CREAK + duration;
    }

    /** In degrees. */
    public float angle(float partialTick) {
        return angle * progress(partialTick);
    }

    /** It gets off its stump while it falls. */
    public float drop(float partialTick) {
        return drop * progress(partialTick);
    }

    public float slide(float partialTick) {
        return slide * progress(partialTick);
    }

    private float progress(float partialTick) {
        double time = Math.clamp((tickCount + partialTick - CREAK) / duration, 0.0, 1.0);
        return (float) ((Math.cosh(GATHERING * time) - 1.0) / (Math.cosh(GATHERING) - 1.0));
    }

    @Override
    public void tick() {
        // It neither moves nor touches anything.
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return true;
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity entity) {
        return NetworkManager.createAddEntityPacket(this, entity);
    }

    @Override
    public void saveAdditionalSpawnData(FriendlyByteBuf buffer) {
        buffer.writeVarInt(tickCount);
        buffer.writeEnum(direction);
        buffer.writeVarInt(duration);
        buffer.writeFloat(angle);
        buffer.writeFloat(drop);
        buffer.writeFloat(slide);
        BlockPos middle = blockPosition();
        buffer.writeVarInt(blocks.size());
        blocks.forEach((place, state) -> {
            buffer.writeByte(BlockPos.getX(place) - middle.getX());
            buffer.writeByte(BlockPos.getY(place) - middle.getY());
            buffer.writeByte(BlockPos.getZ(place) - middle.getZ());
            buffer.writeVarInt(Block.getId(state));
        });
    }

    @Override
    public void loadAdditionalSpawnData(FriendlyByteBuf buffer) {
        tickCount = buffer.readVarInt();
        direction = buffer.readEnum(Direction.class);
        duration = buffer.readVarInt();
        angle = buffer.readFloat();
        drop = buffer.readFloat();
        slide = buffer.readFloat();
        BlockPos middle = blockPosition();
        for (int left = buffer.readVarInt(); left > 0; left--) {
            long place = middle.offset(buffer.readByte(), buffer.readByte(), buffer.readByte()).asLong();
            blocks.put(place, Block.stateById(buffer.readVarInt()));
        }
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
