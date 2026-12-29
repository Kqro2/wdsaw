package com.example.quickhud.mixin;

import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(GameRenderer.class)
public interface GameRendererAccessor {
    @Accessor("overlayTexture")
    OverlayTexture quickhud$getOverlay();

    @Invoker("setPostProcessor")
    void quickhud$setPostProcessor(Identifier id);
}
