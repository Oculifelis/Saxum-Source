package com.oculifelis.saxum.item;

import com.fundamentum.port.FId;
import com.fundamentum.unlock.Unlocks;
import com.oculifelis.saxum.Saxum;
import com.oculifelis.saxum.data.ProvinceDef;
import com.oculifelis.saxum.data.RockDef;
import com.oculifelis.saxum.data.SaxumData;
import com.oculifelis.saxum.world.SaxumWorld;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import com.oculifelis.saxum.data.ProvinceOresDef;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Names the rock, its province and the province's ore bias. Better hammers also look ahead. */
public class ProspectingHammerItem extends Item {
    public static final int RANGE = 1200;
    /** Biomes the hammer names when struck inside them, such as the underground biomes. */
    public static final TagKey<Biome> HAMMER_NAMED = TagKey.create(Registries.BIOME, Saxum.id("hammer_named"));
    private final int readout;

    public ProspectingHammerItem(int readout, Properties properties) {
        super(properties);
        this.readout = readout;
    }

    public int readout() {
        return readout;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (!(ctx.getLevel() instanceof ServerLevel level) || !(ctx.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.SUCCESS;
        }
        BlockPos pos = ctx.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (player.isShiftKeyDown() && tryChisel(level, pos, state, player)) {
            if (level.getBlockState(pos) != state) ctx.getItemInHand().hurtAndBreak(1, player, ctx.getHand());
            return InteractionResult.SUCCESS_SERVER;
        }
        if (player.getCooldowns().isOnCooldown(ctx.getItemInHand())) return InteractionResult.PASS;
        player.getCooldowns().addCooldown(ctx.getItemInHand(), 20);
        player.sendOverlayMessage(readout(level, pos, state, player.getDirection(), player));
        level.playSound(null, pos, SoundEvents.STONE_HIT, SoundSource.PLAYERS, 0.6F, 1.4F);
        return InteractionResult.SUCCESS_SERVER;
    }

    /** Turns a polished rock into its chiseled form once that rock's journal page is full. The caller takes the durability. */
    public static boolean tryChisel(ServerLevel level, BlockPos pos, BlockState state, Player player) {
        Identifier id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (!id.getNamespace().equals(Saxum.MODID) || !id.getPath().startsWith("polished_")) return false;
        String rock = id.getPath().substring("polished_".length());
        Optional<Block> chiseled = BuiltInRegistries.BLOCK.getOptional(Saxum.id("chiseled_" + rock));
        if (chiseled.isEmpty()) return false;
        if (!player.isCreative() && !(player instanceof ServerPlayer sp && Unlocks.has(sp, filledUnlock(rock)))) {
            player.sendOverlayMessage(Component.translatable("saxum.hammer.chisel_locked"));
            return true;
        }
        level.setBlockAndUpdate(pos, chiseled.get().defaultBlockState());
        level.playSound(null, pos, SoundEvents.STONE_PLACE, SoundSource.BLOCKS, 1.0F, 1.2F);
        return true;
    }

    public static FId rockUnlock(String rock) {
        return FId.of(Saxum.MODID, "rock/" + rock);
    }

    public static FId filledUnlock(String rock) {
        return FId.of(Saxum.MODID, "rock/" + rock + "_filled");
    }

    public Component readout(ServerLevel level, BlockPos pos, BlockState state, Direction facing, ServerPlayer player) {
        MutableComponent out = Component.empty();
        int here = SaxumWorld.provinceAt(level, pos.getX(), pos.getZ());
        SaxumData.Derived d = SaxumData.derived();
        if (here < 0) {
            out.append(Component.translatable("saxum.hammer.no_province"));
        } else {
            ProvinceDef p = d.provinceList().get(here);
            out.append(Component.translatable(p.name())).append(". ");
            Unlocks.grant(player, FId.of(Saxum.MODID, "province/" + d.provinceIds().get(here).getPath()), 1);
        }
        Optional<Identifier> rockId = SaxumData.rockOf(state.getBlock());
        if (rockId.isPresent()) {
            RockDef rock = SaxumData.rocks().get(rockId.get());
            out.append(state.getBlock().getName()).append(" (").append(Component.translatable(rock.kind())).append("). ");
            int home = homeOf(d, rockId.get());
            if (here >= 0 && home >= 0 && !native_(d.provinceList().get(here), rockId.get())) {
                out.append(Component.translatable("saxum.hammer.carried",
                        Component.translatable(d.provinceList().get(home).name()))).append(" ");
            }
        } else {
            out.append(state.getBlock().getName()).append(". ");
        }
        Holder<Biome> biome = level.getBiome(pos);
        if (biome.is(HAMMER_NAMED)) {
            biome.unwrapKey().ifPresent(k -> out.append(Component.translatable("saxum.hammer.biome",
                    Component.translatable(k.identifier().toLanguageKey("biome")))).append(" "));
        }
        if (here >= 0) {
            String note = d.provinceList().get(here).oreNote();
            if (!note.isEmpty()) out.append(Component.translatable(note));
            List<Component> metals = new ArrayList<>();
            for (ProvinceOresDef o : SaxumData.oresFor(d.provinceIds().get(here))) {
                for (String m : o.metals()) metals.add(Component.translatable(m));
            }
            if (!metals.isEmpty()) {
                out.append(" ").append(Component.translatable("saxum.hammer.metals", ComponentUtils.formatList(metals, Component.literal(", "))));
            }
            if (readout >= 2) {
                int[] next = nextProvince(level, pos, facing, here);
                if (next != null) {
                    Component name = Component.translatable(d.provinceList().get(next[0]).name());
                    out.append(" ").append(readout >= 3
                            ? Component.translatable("saxum.hammer.ahead_distance", name, next[1])
                            : Component.translatable("saxum.hammer.ahead", name));
                }
            }
        }
        return out;
    }

    /** Whether the rock belongs in the province: its main rock or one of its bands. */
    private static boolean native_(ProvinceDef p, Identifier rock) {
        if (p.mainRock().equals(rock)) return true;
        for (var b : p.bands()) if (b.block().equals(rock)) return true;
        return false;
    }

    /** The province a rock comes from: the one with it as main rock, else the first with it in a band; -1 if none. */
    private static int homeOf(SaxumData.Derived d, Identifier rock) {
        List<ProvinceDef> l = d.provinceList();
        for (int i = 0; i < l.size(); i++) if (l.get(i).mainRock().equals(rock)) return i;
        for (int i = 0; i < l.size(); i++) if (native_(l.get(i), rock)) return i;
        return -1;
    }

    /** The first other province along the facing direction within range, as {index, distance}, or null. */
    public static int[] nextProvince(ServerLevel level, BlockPos pos, Direction facing, int here) {
        for (int dist = 16; dist <= RANGE; dist += 16) {
            int p = SaxumWorld.provinceAt(level, pos.getX() + facing.getStepX() * dist, pos.getZ() + facing.getStepZ() * dist);
            if (p >= 0 && p != here) return new int[] {p, dist};
        }
        return null;
    }
}
