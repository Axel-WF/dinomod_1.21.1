package net.axelwf.dinomod.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Steams all the time, and now and then shoots up water with everybody who stands on it. */
public class GeyserBlock extends Block {
    public static final MapCodec<GeyserBlock> CODEC = simpleCodec(GeyserBlock::new);
    public static final BooleanProperty ERUPTING = BlockStateProperties.TRIGGERED;
    private static final int HEIGHT = 12;
    private static final int INTERVAL = 2;
    /** The chance to stop at every interval. */
    private static final float END_CHANCE = 0.025F;
    private static final double SPEED = 0.95;

    public GeyserBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(ERUPTING, false));
    }

    @Override
    protected MapCodec<GeyserBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ERUPTING);
    }

    /** New land has no ticks of its own, so this is how the first one starts. */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.getBlockState(pos.above()).blocksMotion()) {
            level.setBlock(pos, state.setValue(ERUPTING, true), UPDATE_CLIENTS);
            level.playSound(null, pos, SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.BLOCKS, 1.5F, 0.5F);
            level.scheduleTick(pos, this, INTERVAL);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextFloat() < END_CHANCE) {
            level.setBlock(pos, state.setValue(ERUPTING, false), UPDATE_CLIENTS);
            return;
        }
        Vec3 vent = Vec3.atBottomCenterOf(pos.above());
        for (Entity entity : level.getEntities((Entity) null, new AABB(pos.above()).inflate(0.3, 0.0, 0.3).expandTowards(0.0, HEIGHT - 4, 0.0), Entity::isPushable)) {
            entity.setDeltaMovement(entity.getDeltaMovement().multiply(1.0, 0.0, 1.0).add(0.0, SPEED, 0.0));
            entity.hurtMarked = true;
            entity.resetFallDistance();
        }
        for (int y = 0; y < HEIGHT; y++) {
            level.sendParticles(y % 2 == 0 ? ParticleTypes.SPLASH : ParticleTypes.CLOUD, vent.x, vent.y + y, vent.z, 3, 0.15 + y * 0.03, 0.4, 0.15 + y * 0.03, 0.03);
        }
        level.scheduleTick(pos, this, INTERVAL);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, pos.getX() + 0.3 + 0.4 * random.nextDouble(), pos.getY() + 1.0, pos.getZ() + 0.3 + 0.4 * random.nextDouble(), 0.0, 0.05, 0.0);
    }
}
