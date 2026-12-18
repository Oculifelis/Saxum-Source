package com.oculifelis.saxum.compat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import net.neoforged.fml.loading.FMLPaths;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * Skips the Metallurgy machine mixins when {@code [compat] metallurgy = false} in {@code config/saxum-common.toml}.
 * Mixins apply before NeoForge loads configs, so this reads the file itself; a missing or unreadable file means on.
 */
public final class CompatMixinPlugin implements IMixinConfigPlugin {
    private boolean enabled = true;

    /** True unless the given config text sets {@code metallurgy = false} in its {@code [compat]} section. */
    public static boolean metallurgyOn(List<String> lines) {
        String section = "";
        for (String raw : lines) {
            String line = raw.strip();
            int hash = line.indexOf('#');
            if (hash >= 0) line = line.substring(0, hash).strip();
            if (line.startsWith("[")) {
                section = line.replace("[", "").replace("]", "").strip();
            } else if (section.equals("compat") && line.startsWith("metallurgy")) {
                String[] kv = line.split("=", 2);
                if (kv.length == 2 && kv[0].strip().equals("metallurgy")) return !kv[1].strip().equals("false");
            }
        }
        return true;
    }

    @Override
    public void onLoad(String mixinPackage) {
        Path file;
        try {
            file = FMLPaths.CONFIGDIR.get().resolve("saxum-common.toml");
        } catch (Throwable t) {
            file = Path.of("config", "saxum-common.toml");
        }
        try {
            if (Files.isRegularFile(file)) enabled = metallurgyOn(Files.readAllLines(file, StandardCharsets.UTF_8));
        } catch (IOException e) {
            enabled = true;
        }
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return enabled;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
