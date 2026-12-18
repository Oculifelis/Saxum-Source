package com.oculifelis.saxum.registry;

import com.oculifelis.saxum.Saxum;
import com.oculifelis.saxum.item.FieldJournalItem;
import com.oculifelis.saxum.SaxumConfig;
import com.oculifelis.saxum.item.ProspectingHammerItem;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.level.block.Block;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class SaxumItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Saxum.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Saxum.MODID);

    public static final String METALLURGY = "metallurgy";

    /**
     * A prospecting hammer. {@code readout} is 1 (rock and province), 2 (adds the province ahead) or 3 (adds its
     * distance). {@code mod} names a mod the hammer needs, or null.
     */
    public record Hammer(String name, ToolMaterial material, int readout, String mod) {}

    private static TagKey<Item> itemTag(String ns, String path) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(ns, path));
    }

    public static final ToolMaterial FLINT = new ToolMaterial(BlockTags.INCORRECT_FOR_STONE_TOOL, 131, 4.0F, 1.0F, 5,
            itemTag(Saxum.MODID, "flint_tool_materials"));
    public static final ToolMaterial BRONZE = new ToolMaterial(BlockTags.INCORRECT_FOR_IRON_TOOL, 225, 6.0F, 2.0F, 12,
            itemTag("c", "ingots/bronze"));
    public static final ToolMaterial BRASS = new ToolMaterial(BlockTags.INCORRECT_FOR_IRON_TOOL, 200, 7.0F, 1.5F, 18,
            itemTag("c", "ingots/brass"));
    public static final ToolMaterial STEEL = new ToolMaterial(BlockTags.INCORRECT_FOR_IRON_TOOL, 750, 7.0F, 2.5F, 12,
            itemTag("c", "ingots/steel"));

    public static final List<Hammer> HAMMERS = List.of(
            new Hammer("flint", FLINT, 1, null),
            new Hammer("copper", ToolMaterial.COPPER, 1, null),
            new Hammer("iron", ToolMaterial.IRON, 2, null),
            new Hammer("gold", ToolMaterial.GOLD, 2, null),
            new Hammer("diamond", ToolMaterial.DIAMOND, 3, null),
            new Hammer("netherite", ToolMaterial.NETHERITE, 3, null),
            new Hammer("bronze", BRONZE, 2, METALLURGY),
            new Hammer("brass", BRASS, 2, METALLURGY),
            new Hammer("steel", STEEL, 2, METALLURGY));

    public static final Map<String, DeferredItem<ProspectingHammerItem>> HAMMER_ITEMS = new LinkedHashMap<>();
    public static final Map<String, DeferredItem<? extends Item>> BLOCK_ITEMS = new LinkedHashMap<>();
    public static final Map<String, DeferredItem<Item>> SAMPLES = new LinkedHashMap<>();
    public static final List<DeferredItem<Item>> FINDS = new ArrayList<>();

    static {
        for (Hammer h : HAMMERS) {
            if (!switchedOn(h)) continue;
            HAMMER_ITEMS.put(h.name(), ITEMS.registerItem(h.name() + "_prospecting_hammer",
                    p -> new ProspectingHammerItem(h.readout(), p), () -> {
                        Item.Properties p = new Item.Properties().pickaxe(h.material(), 1.0F, -2.8F);
                        return h.material() == ToolMaterial.NETHERITE ? p.fireResistant() : p;
                    }));
        }
        SaxumBlocks.ROCK_BLOCKS.forEach((id, b) -> BLOCK_ITEMS.put(id, ITEMS.registerSimpleBlockItem(id, b)));
        SaxumBlocks.DISPLAYS.forEach((id, b) -> BLOCK_ITEMS.put(id, ITEMS.registerSimpleBlockItem(id, b)));
        for (SaxumBlocks.Rock r : java.util.stream.Stream.concat(SaxumBlocks.ROCKS.stream(), SaxumBlocks.SPECIALS.stream()).toList()) {
            SAMPLES.put(r.name(), ITEMS.registerSimpleItem(r.name() + "_sample"));
        }
        for (String f : List.of("shell", "pyrite_cube", "calcite_crystal", "olivine")) {
            FINDS.add(ITEMS.registerSimpleItem(f));
        }
    }

    public static final DeferredItem<BlockItem> GUTTALITE_FOSSIL = ITEMS.registerSimpleBlockItem(SaxumBlocks.GUTTALITE_FOSSIL);
    public static final DeferredItem<Item> SCHIZOLITH_TILE = ITEMS.registerSimpleItem("schizolith_tile");
    public static final DeferredItem<FieldJournalItem> FIELD_JOURNAL = ITEMS.registerItem("field_journal",
            FieldJournalItem::new, () -> new Item.Properties().stacksTo(1));

    /** Compat hammers register only while their compat group is on. */
    private static boolean switchedOn(Hammer h) {
        return !METALLURGY.equals(h.mod()) || SaxumConfig.on(SaxumConfig.Group.METALLURGY);
    }

    public static boolean available(Hammer h) {
        return switchedOn(h) && (h.mod() == null || ModList.get().isLoaded(h.mod()));
    }

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.saxum"))
            .icon(() -> new ItemStack(HAMMER_ITEMS.get("iron").get()))
            .displayItems((params, out) -> {
                out.accept(FIELD_JOURNAL.get());
                for (Hammer h : HAMMERS) {
                    if (available(h)) out.accept(HAMMER_ITEMS.get(h.name()).get());
                }
                SAMPLES.values().forEach(s -> out.accept(s.get()));
                SaxumBlocks.ROCK_BLOCKS.keySet().forEach(id -> out.accept(BLOCK_ITEMS.get(id).get()));
                out.accept(GUTTALITE_FOSSIL.get());
                out.accept(SCHIZOLITH_TILE.get());
                FINDS.forEach(f -> out.accept(f.get()));
                SaxumBlocks.DISPLAYS.keySet().forEach(id -> out.accept(BLOCK_ITEMS.get(id).get()));
            }).build());

    public static Item item(Block block) {
        return block.asItem();
    }

    private SaxumItems() {}
}
