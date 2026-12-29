package com.example.quickhud.mixin;

import com.example.quickhud.QuickHud;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerListHud.class)
public class PlayerListHudMixin {
    @Inject(method = "getPlayerName", at = @At("RETURN"), cancellable = true)
    private void quickhud$addPing(PlayerListEntry entry, CallbackInfoReturnable<Text> cir) {
        if (!QuickHud.ENABLED[5]) return;
        cir.setReturnValue(cir.getReturnValue().copy()
                .append(Text.literal(" " + (QuickHud.measuredPing >= 0 && MinecraftClient.getInstance().player != null
                && MinecraftClient.getInstance().player.getUuid().equals(entry.getProfile().id())
                ? QuickHud.measuredPing : entry.getLatency()) + "ms").formatted(Formatting.GRAY)));
    }
}
