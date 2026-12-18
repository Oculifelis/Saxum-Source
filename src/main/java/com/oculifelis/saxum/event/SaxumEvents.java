package com.oculifelis.saxum.event;

import com.fundamentum.unlock.Unlocks;
import com.oculifelis.saxum.block.SaxumTags;
import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import com.oculifelis.saxum.item.ProspectingHammerItem;
import com.oculifelis.saxum.registry.SaxumItems;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;

/** Rock samples fill the Field Journal (eight fill a page and unlock the chiseled form). Slick rock keeps slimes away. */
public final class SaxumEvents {
    public static final int PAGE_SIZE = 8;

    private SaxumEvents() {}

    public static void onPickup(ItemEntityPickupEvent.Post event) {
        if (!(event.getPlayer() instanceof ServerPlayer sp)) return;
        ItemStack stack = event.getOriginalStack();
        int count = picked(stack.getCount(), event.getCurrentStack().getCount());
        if (count <= 0) return;
        for (Map.Entry<String, ? extends net.neoforged.neoforge.registries.DeferredItem<Item>> e : SaxumItems.SAMPLES.entrySet()) {
            if (stack.is(e.getValue().get())) {
                addSamples(sp, e.getKey(), count);
                return;
            }
        }
    }

    /** How many items a pickup moved into the inventory: a full inventory may take only part of the stack. */
    public static int picked(int original, int leftOnGround) {
        return Math.max(0, original - leftOnGround);
    }

    /** Mobs tagged saxum:slick_rock_shy (slimes) never spawn on blocks tagged saxum:repels_slimes. */
    public static void onSpawnCheck(MobSpawnEvent.PositionCheck event) {
        if (!event.getEntity().getType().builtInRegistryHolder().is(SaxumTags.SLICK_ROCK_SHY)) return;
        BlockPos below = BlockPos.containing(event.getX(), event.getY() - 0.5, event.getZ());
        if (event.getLevel().getBlockState(below).is(SaxumTags.REPELS_SLIMES)) event.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
    }

    /** Raises the rock's journal level; returns true when this filled the page. */
    public static boolean addSamples(ServerPlayer sp, String rock, int count) {
        var unlock = ProspectingHammerItem.rockUnlock(rock);
        int before = Unlocks.level(sp, unlock);
        if (before >= PAGE_SIZE) return false;
        int after = Math.min(PAGE_SIZE, before + count);
        Unlocks.grant(sp, unlock, after);
        if (after >= PAGE_SIZE && Unlocks.grant(sp, ProspectingHammerItem.filledUnlock(rock), 1)) {
            sp.sendSystemMessage(Component.translatable("saxum.journal.page_filled", Component.translatable("block.saxum." + rock)));
            return true;
        }
        return false;
    }
}
