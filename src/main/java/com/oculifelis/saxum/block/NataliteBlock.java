package com.oculifelis.saxum.block;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Lodestone rock that pulls loose iron items (tag saxum:magnetic) toward itself. It only works while a player is near:
 * a random tick or placing it starts the pull, and it stops once no player is within range. A compass used on it
 * points to it afterwards, like a lodestone compass that never loses its target.
 */
public class NataliteBlock extends Block {
    public static final double RANGE = 6.0;
    public static final double PLAYER_RANGE = 24.0;
    public static final double PULL = 0.06;

    public NataliteBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!oldState.is(this)) level.scheduleTick(pos, this, 10);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.getBlockTicks().hasScheduledTick(pos, this)) level.scheduleTick(pos, this, 10);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.hasNearbyAlivePlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, PLAYER_RANGE)) return;
        pull(level, pos);
        level.scheduleTick(pos, this, 10 + random.nextInt(10));
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(Items.COMPASS)) return super.useItemOn(stack, state, level, pos, player, hand, hit);
        level.playSound(null, pos, SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.PLAYERS, 1.0F, 1.0F);
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        bindCompass(stack, level, pos, player);
        return InteractionResult.SUCCESS;
    }

    /** Points a compass (or one split off a stack) at this block. */
    public static void bindCompass(ItemStack stack, Level level, BlockPos pos, Player player) {
        LodestoneTracker tracker = new LodestoneTracker(Optional.of(GlobalPos.of(level.dimension(), pos)), false);
        if (player.hasInfiniteMaterials() || stack.getCount() == 1) {
            stack.set(DataComponents.LODESTONE_TRACKER, tracker);
            return;
        }
        ItemStack one = stack.transmuteCopy(Items.COMPASS, 1);
        stack.consume(1, player);
        one.set(DataComponents.LODESTONE_TRACKER, tracker);
        if (!player.getInventory().add(one)) player.drop(one, false);
    }

    /** Pulls tagged items within range one step toward the block; returns how many were pulled. */
    public static int pull(Level level, BlockPos pos) {
        Vec3 c = Vec3.atCenterOf(pos);
        int n = 0;
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(RANGE),
                e -> e.getItem().is(SaxumTags.MAGNETIC))) {
            Vec3 to = c.subtract(item.position());
            double dist = to.length();
            if (dist < 0.8) continue;
            Vec3 push = to.scale(PULL / dist * 4.0);
            item.setDeltaMovement(item.getDeltaMovement().add(push));
            item.hurtMarked = true;
            n++;
        }
        return n;
    }
}
