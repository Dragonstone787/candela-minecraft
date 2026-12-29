package com.candela.minecraft.mixin;

import com.candela.minecraft.Candela;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The end of a client tick with Fabric, which leaves such events to a mod of its own (Fabric API). */
@Pseudo
@Mixin(targets = {"net.minecraft.client.Minecraft", "net.minecraft.class_310"}, remap = false)
public abstract class FabricTickMixin {
    @Inject(method = {"tick()V", "method_1574()V"}, at = @At("RETURN"), remap = false, require = 0)
    private void candela$tick(CallbackInfo ci) {
        Candela.tick();
    }
}
