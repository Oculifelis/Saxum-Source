package com.oculifelis.saxum.world;

import com.oculifelis.saxum.SaxumConfig.Group;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * The config groups each Saxum feature type serves. A type registers while any of its groups is on; a type missing
 * here always registers. Every configured feature of a listed type carries the {@code saxum:enabled} condition of one
 * of these groups (tools/gen_config_conditions.py keeps the same table), so data never names a type that is absent.
 */
public final class FeatureGroups {
    public static final Map<String, Set<Group>> BY_TYPE = Map.ofEntries(
            Map.entry("boulders", EnumSet.of(Group.BOULDERS)),
            Map.entry("spire", EnumSet.of(Group.OUTCROPS, Group.SIGNATURE_FORMATIONS)),
            Map.entry("hot_spring", EnumSet.of(Group.OUTCROPS)),
            Map.entry("steam_vents", EnumSet.of(Group.OUTCROPS)),
            Map.entry("rock_dripstone", EnumSet.of(Group.DRIPSTONE)),
            Map.entry("uranium_glass", EnumSet.of(Group.URANIUM)),
            Map.entry("coat", EnumSet.of(Group.SIGNATURE_FORMATIONS)),
            Map.entry("seam", EnumSet.of(Group.SIGNATURE_FORMATIONS)),
            Map.entry("pool", EnumSet.of(Group.SIGNATURE_FORMATIONS)),
            Map.entry("raft", EnumSet.of(Group.SIGNATURE_FORMATIONS)),
            Map.entry("curtain", EnumSet.of(Group.SIGNATURE_FORMATIONS)),
            Map.entry("column_field", EnumSet.of(Group.SIGNATURE_FORMATIONS)),
            Map.entry("geyser", EnumSet.of(Group.SIGNATURE_FORMATIONS)),
            Map.entry("landform", EnumSet.of(Group.LANDFORMS)),
            Map.entry("lava_tube", EnumSet.of(Group.LANDFORMS)),
            Map.entry("hoodoo_house", EnumSet.of(Group.SIGNATURE_FORMATIONS)),
            Map.entry("sea_stack", EnumSet.of(Group.LANDFORMS)),
            Map.entry("sablite_pinnacle", EnumSet.of(Group.LANDFORMS)),
            Map.entry("lode", EnumSet.of(Group.LODES)),
            Map.entry("crystal_spear", EnumSet.of(Group.CRYSTAL_SPEARS)));

    public static boolean wanted(String type) {
        Set<Group> g = BY_TYPE.get(type);
        return g == null || g.stream().anyMatch(com.oculifelis.saxum.SaxumConfig::on);
    }

    private FeatureGroups() {}
}
