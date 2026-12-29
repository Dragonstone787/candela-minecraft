package com.candela.minecraft.mixin;

import com.candela.minecraft.window.Borderless;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Borderless fullscreen (see {@link Borderless}). Minecraft switches between
 * windowed and fullscreen in {@code Window.setMode()}: when the window is made, on
 * F11, from Video Settings, and when the fullscreen resolution changes. This lets
 * the mod do it instead. The class and the method go by several names, see
 * {@link com.candela.minecraft.game.Read}.
 */
@Pseudo
@Mixin(targets = {"com.mojang.blaze3d.platform.Window", "net.minecraft.client.MainWindow", "net.minecraft.class_1041"},
        remap = false)
public abstract class WindowMixin {
    @Inject(method = {"setMode", "m_85453_", "func_198108_y", "method_4479"}, at = @At("HEAD"), cancellable = true,
            remap = false, require = 0)
    private void candela$setMode(CallbackInfo ci) {
        if (Borderless.takesOver(this)) {
            ci.cancel();
        }
    }
}
