package com.oculifelis.saxum.block;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.oculifelis.saxum.Saxum;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BrushableBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jspecify.annotations.Nullable;

/**
 * A fossil set in rock. Brushed like suspicious gravel, it never falls, and gives a fossil piece from
 * {@code saxum:archaeology/<block id>}.
 */
public class FossilBlock extends BrushableBlock {
    public static final MapCodec<FossilBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            BuiltInRegistries.BLOCK.byNameCodec().fieldOf("turns_into").forGetter(FossilBlock::getTurnsInto),
            propertiesCodec()).apply(i, (b, p) -> new FossilBlock(b, SoundEvents.BRUSH_GRAVEL, SoundEvents.BRUSH_GRAVEL_COMPLETED, p)));

    public FossilBlock(Block turnsInto, SoundEvent brush, SoundEvent done, Properties properties) {
        super(turnsInto, brush, done, properties);
    }

    @Override
    @SuppressWarnings("unchecked")
    public MapCodec<BrushableBlock> codec() {
        return (MapCodec<BrushableBlock>) (MapCodec<?>) CODEC;
    }

    public ResourceKey<LootTable> lootTable() {
        Identifier id = BuiltInRegistries.BLOCK.getKey(this);
        return ResourceKey.create(Registries.LOOT_TABLE, Saxum.id("archaeology/" + id.getPath()));
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof BrushableBlockEntity be) {
            be.checkReset(level);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        BrushableBlockEntity be = new BrushableBlockEntity(pos, state);
        be.setLootTable(lootTable(), pos.asLong());
        return be;
    }
}
