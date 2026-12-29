package com.example.quickhud.mixin;

import com.example.quickhud.QuickHud;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
public class EntityRendererMixin {
    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
    private void quickhud$addPing(Entity entity, CallbackInfoReturnable<Text> cir) {
        if (!QuickHud.ENABLED[4] || !(entity instanceof PlayerEntity)) return;
        var handler = MinecraftClient.getInstance().getNetworkHandler();
        if (handler == null || cir.getReturnValue() == null) return;
        PlayerListEntry entry = handler.getPlayerListEntry(entity.getUuid());
        if (entry == null) return;
        cir.setReturnValue(cir.getReturnValue().copy()
                .append(Text.literal(" " + (QuickHud.measuredPing >= 0 && MinecraftClient.getInstance().player != null
                && MinecraftClient.getInstance().player.getUuid().equals(entity.getUuid())
                ? QuickHud.measuredPing : entry.getLatency()) + "ms").formatted(Formatting.GRAY)));
    }
}
