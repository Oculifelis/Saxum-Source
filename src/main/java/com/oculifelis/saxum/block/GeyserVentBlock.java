package com.oculifelis.saxum.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The mouth of an Ash Fields geyser. It erupts for three seconds of every thirty, throwing anything in the column above
 * it high into the air, and steams lightly in between. A solid block over the mouth stops it. Each vent keeps its own
 * timing from its position, so neighbouring geysers go off at different times.
 */
public class GeyserVentBlock extends Block {
    public static final int CYCLE = 600;
    public static final int ERUPTION = 60;
    /** How high above the vent the column reaches, and how high it throws something resting on the mouth. */
    public static final double COLUMN = 12.0;
    public static final double PEAK = 18.0;
    private static final int STEP = 2;

    public GeyserVentBlock(Properties properties) {
        super(properties);
    }

    /** Ticks into the cycle for the vent at {@code pos}. */
    public static int phase(long gameTime, BlockPos pos) {
        return (int) Math.floorMod(gameTime + Mth.getSeed(pos), (long) CYCLE);
    }

    public static boolean erupting(Level level, BlockPos pos) {
        return phase(level.getGameTime(), pos) < ERUPTION && open(level, pos);
    }

    /** False when a full solid block sits on the mouth. */
    public static boolean open(BlockGetter level, BlockPos pos) {
        BlockPos up = pos.above();
        return !level.getBlockState(up).isCollisionShapeFullBlock(level, up);
    }

    /** Upward speed that carries something at {@code height} above the mouth to about {@link #PEAK}. */
    public static double lift(double height) {
        return Math.sqrt(2 * 0.08 * Math.max(1.0, PEAK - height)) * 1.12;
    }

    public static void launch(Entity e, double height) {
        Vec3 v = e.getDeltaMovement();
        double up = lift(height);
        if (v.y >= up) return;
        e.setDeltaMovement(v.x * 0.5, up, v.z * 0.5);
        e.hurtMarked = true;
        e.resetFallDistance();
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!oldState.is(this)) level.scheduleTick(pos, this, 1);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.getBlockTicks().hasScheduledTick(pos, this)) level.scheduleTick(pos, this, 1);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int phase = phase(level.getGameTime(), pos);
        if (phase >= ERUPTION) {
            level.scheduleTick(pos, this, CYCLE - phase);
            return;
        }
        if (open(level, pos)) erupt(level, pos, random);
        level.scheduleTick(pos, this, STEP);
    }

    private static void erupt(ServerLevel level, BlockPos pos, RandomSource random) {
        double base = pos.getY() + 1.0;
        AABB column = new AABB(pos.getX() - 0.15, base, pos.getZ() - 0.15, pos.getX() + 1.15, base + COLUMN, pos.getZ() + 1.15);
        for (Entity e : level.getEntities((Entity) null, column, e -> !e.isSpectator() && !e.noPhysics)) {
            launch(e, e.getY() - base);
        }
        double x = pos.getX() + 0.5;
        double z = pos.getZ() + 0.5;
        level.sendParticles(ParticleTypes.SPLASH, x, base + 0.2, z, 12, 0.2, 0.1, 0.2, 0.4);
        for (int i = 0; i < 4; i++) {
            double y = base + random.nextDouble() * COLUMN;
            level.sendParticles(ParticleTypes.CLOUD, x, y, z, 2, 0.18, 0.4, 0.18, 0.04);
            level.sendParticles(ParticleTypes.FALLING_WATER, x, y, z, 2, 0.45, 0.4, 0.45, 0.0);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!open(level, pos)) return;
        double x = pos.getX() + 0.5;
        double z = pos.getZ() + 0.5;
        if (phase(level.getGameTime(), pos) < ERUPTION) {
            for (int i = 0; i < 6; i++) {
                level.addAlwaysVisibleParticle(ParticleTypes.CLOUD, true, x + random.nextGaussian() * 0.12, pos.getY() + 1.1,
                        z + random.nextGaussian() * 0.12, random.nextGaussian() * 0.03, 0.9 + random.nextDouble() * 0.6,
                        random.nextGaussian() * 0.03);
            }
        } else if (random.nextInt(3) == 0) {
            level.addAlwaysVisibleParticle(ParticleTypes.WHITE_SMOKE, true, x + random.nextGaussian() * 0.15, pos.getY() + 1.05,
                    z + random.nextGaussian() * 0.15, 0.0, 0.06 + random.nextDouble() * 0.04, 0.0);
        }
    }
}
