package com.example.quickhud.mixin;

import com.example.quickhud.QuickHud;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.ItemEntityRenderer;
import net.minecraft.client.render.entity.state.ItemEntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.ItemEntity;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntityRenderer.class)
public class ItemEntityRendererMixin {
    @Unique
    private final Set<ItemEntityRenderState> quickhud$chosen = Collections.newSetFromMap(new WeakHashMap<>());

    @Inject(method = "updateRenderState(Lnet/minecraft/entity/ItemEntity;Lnet/minecraft/client/render/entity/state/ItemEntityRenderState;F)V",
            at = @At("TAIL"))
    private void quickhud$remember(ItemEntity entity, ItemEntityRenderState state, float tickProgress, CallbackInfo ci) {
        if (QuickHud.CHOSEN.contains(Registries.ITEM.getId(entity.getStack().getItem()).toString())) {
            quickhud$chosen.add(state);
        } else {
            quickhud$chosen.remove(state);
        }
    }

    @Inject(method = "render(Lnet/minecraft/client/render/entity/state/ItemEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/render/state/CameraRenderState;)V",
            at = @At("HEAD"), cancellable = true)
    private void quickhud$layFlat(ItemEntityRenderState state, MatrixStack matrices,
                                  OrderedRenderCommandQueue queue, CameraRenderState camera, CallbackInfo ci) {
        if (!QuickHud.ENABLED[6] || state.itemRenderState.isEmpty()) return;
        Box box = state.itemRenderState.getModelBoundingBox();
        // Flat items are thin; blocks are deep and stay upright
        boolean flat = box.getLengthZ() <= 0.0625;
        int copies = Math.max(1, Math.min(3, state.renderedAmount));
        for (int i = 0; i < copies; i++) {
            matrices.push();
            float size = !QuickHud.onlyChosen || quickhud$chosen.contains(state) ? QuickHud.itemSize / 100.0F : 1.0F;
            matrices.scale(size, size, size);
            matrices.translate(i * 0.06, 0.0, i * 0.04);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(Math.floorMod(state.seed * 37 + i * 25, 360)));
            if (flat) {
                matrices.translate(0.0, -box.minZ + 0.01 + i * 0.02, 0.0);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-90.0F));
            } else {
                matrices.translate(0.0, -box.minY + i * 0.02, 0.0);
            }
            state.itemRenderState.render(matrices, queue, state.light, OverlayTexture.DEFAULT_UV, state.outlineColor);
            matrices.pop();
        }
        ci.cancel();
    }
}
