package com.candela.minecraft.loader;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.service.MixinService;

/**
 * Points the mod's mixins at the one of their classes this version of the game has, so none is reported missing in the
 * log. Since 26.1 the game's fullscreen is borderless by itself, and the window's mixin stays out of it.
 */
public final class MixinPlugin implements IMixinConfigPlugin {
    @Override
    public boolean shouldApplyMixin(String target, String mixin) {
        return find(target.replace('/', '.')) != null && !(mixin.endsWith(".WindowMixin") && ownBorderless());
    }

    private static boolean ownBorderless() {
        ClassNode options = find("net.minecraft.client.Options");
        if (options != null) {
            for (FieldNode field : options.fields) {
                if (field.name.equals("exclusiveFullscreen")) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Reads a class without loading it. */
    private static ClassNode find(String type) {
        try {
            return MixinService.getService().getBytecodeProvider().getClassNode(type);
        } catch (ClassNotFoundException | IOException | RuntimeException | LinkageError e) {
            return null;
        }
    }

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public void acceptTargets(Set<String> mine, Set<String> others) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {
    }

    @Override
    public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {
    }
}
