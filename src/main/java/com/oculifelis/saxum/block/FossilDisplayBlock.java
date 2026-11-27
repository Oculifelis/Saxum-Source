package com.oculifelis.saxum.block;

import com.fundamentum.port.FId;
import com.fundamentum.unlock.Unlocks;
import com.mojang.serialization.MapCodec;
import com.oculifelis.saxum.Saxum;
import com.oculifelis.saxum.data.FossilSetDef;
import com.oculifelis.saxum.data.SaxumData;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** A fossil piece on display. A full set placed close together gives the set's reward once per player. */
public class FossilDisplayBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<FossilDisplayBlock> CODEC = simpleCodec(FossilDisplayBlock::new);
    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 12, 13);

    public FossilDisplayBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        super.setPlacedBy(level, pos, state, by, stack);
        if (level instanceof ServerLevel sl && by instanceof ServerPlayer sp) {
            checkSets(sl, pos, sp);
        }
    }

    /** Ids of the sets this placement completed for the player. */
    public static Set<Identifier> checkSets(ServerLevel level, BlockPos pos, ServerPlayer player) {
        Set<Identifier> done = new HashSet<>();
        Identifier placed = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock());
        for (Map.Entry<Identifier, FossilSetDef> e : SaxumData.fossilSets().entrySet()) {
            FossilSetDef set = e.getValue();
            if (!set.pieces().contains(placed) || !complete(level, pos, set)) continue;
            FId unlock = FId.of(Saxum.MODID, "fossil_set/" + e.getKey().getPath());
            if (Unlocks.has(player, unlock)) continue;
            Unlocks.grant(player, unlock, 1);
            done.add(e.getKey());
            player.sendSystemMessage(Component.translatable("saxum.fossil_set.complete", Component.translatable(set.name())));
            set.reward().ifPresent(r -> dropReward(level, pos, player, r));
        }
        return done;
    }

    static boolean complete(ServerLevel level, BlockPos pos, FossilSetDef set) {
        Set<Identifier> missing = new HashSet<>(set.pieces());
        int r = set.radius();
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-r, -r, -r), pos.offset(r, r, r))) {
            missing.remove(BuiltInRegistries.BLOCK.getKey(level.getBlockState(p).getBlock()));
            if (missing.isEmpty()) return true;
        }
        return false;
    }

    private static void dropReward(ServerLevel level, BlockPos pos, ServerPlayer player, Identifier table) {
        LootTable loot = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, table));
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                .withParameter(LootContextParams.THIS_ENTITY, player)
                .create(LootContextParamSets.CHEST);
        for (ItemStack s : loot.getRandomItems(params)) {
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, s);
        }
    }
}
